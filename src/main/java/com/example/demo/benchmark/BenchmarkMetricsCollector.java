package com.example.demo.benchmark;

import java.io.BufferedWriter;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.ThreadMXBean;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.sql.DataSource;

import com.sun.management.GarbageCollectorMXBean;
import com.zaxxer.hikari.HikariDataSource;

public class BenchmarkMetricsCollector implements AutoCloseable {
	
	
	private final DataSource dataSource;
	private final HikariDataSource hikari;
	
	private final BenchmarkWorkerMetrics workers;
	
	private final ScheduledExecutorService sampler = 
			Executors.newSingleThreadScheduledExecutor();
	
	private final MemoryMXBean memoryBean = 
			ManagementFactory.getMemoryMXBean();
	private final ThreadMXBean threadBean =
			ManagementFactory.getThreadMXBean();
	
	private final com.sun.management.OperatingSystemMXBean osBean =
			(com.sun.management.OperatingSystemMXBean) 
					ManagementFactory.getOperatingSystemMXBean();
	
	private final AtomicBoolean started = 
			new AtomicBoolean();
	
	private BufferedWriter writer;
	private long startNanos;
	private long previousSampleNanos;
	private long previousClaimed;
	private long previousCompleted;
	private long previousGcCount;
	private long previousGcTime;
	
	public BenchmarkMetricsCollector(
			DataSource dataSource,
			HikariDataSource hikari,
			BenchmarkWorkerMetrics workers) {
		this.dataSource = dataSource;
		this.workers = workers;
		this.hikari = hikari;
	}
	
	public synchronized void start(
			Path outputFile) throws Exception {
		
		if (!started.compareAndSet(false, true)) {
			throw new IllegalStateException("Collector already started!");
		}
		
		Path parent =  outputFile.toAbsolutePath().getParent();
		
		if (parent != null) {
			Files.createDirectories(parent);
		}
		
		writer = Files.newBufferedWriter(
				outputFile, 
				StandardOpenOption.CREATE,
				StandardOpenOption.TRUNCATE_EXISTING,
				StandardOpenOption.WRITE);
		
		writer.write("""
				snapshot_type,captured_at,elapsed_seconds,\
				ready,running,success,failed, \
				claimed_total,completed_total,claim_rate_per_sec,\
				completion_rate_per_sec,active_workers,\
				active_connections,idle_connections,pending_connections,\
				heap_used_bytes,heap_committed_bytes,pending,thread_count,\
				gc_count_delta,gc_time_ms_delta,process_cpu_load,\
				pg_active_sessions,pg_waiting_sessions,wal_bytes,\
				""".replace("\n", ""));

		writer.newLine();
		writer.flush();
		
		startNanos = System.nanoTime();
		previousSampleNanos = startNanos;
		
		sample("START");
		
		sampler.scheduleAtFixedRate(
				() -> sampleSafety("PERIOD"),
				5,
				5, 
				TimeUnit.SECONDS);
	}
	
	public void snapshot(String label) {
		sampleSafety(label);
	}
	
	private void sampleSafety(String label) {
		
		try { 
			
			sample(label);
		} catch(Exception e) {
			
			System.out.println(
					"Benchmark metrics sampling failed" +
						e.getMessage());
			
			e.printStackTrace();
		}
	}
	
	
	private synchronized void sample(String label) throws Exception {
		
		if (writer == null) {
			return;
		}
		
		long now = System.nanoTime();
		
		double elapsed = (now - startNanos) / 1_000_000_000.00;
		
		double interval = (now - previousSampleNanos) / 1_000_000_000.00;
		
		long claimed = workers.claimedJobs();
		
		long completed = workers.completedJobs();
		
		double claimRate = interval > 0 ? 
				(claimed - previousClaimed) / interval: 0;
		
		double completionRate = interval > 0 ?
				(completed = previousCompleted) / interval : 0;
		
		long gcCount = 0;
		long gcTime= 0;
		
		for (java.lang.management.GarbageCollectorMXBean gc : 
					ManagementFactory.getGarbageCollectorMXBeans()) {
			
			if (gc.getCollectionCount() >= 0) {
				gcCount += gc.getCollectionCount();
			}
			
			if (gc.getCollectionCount() >= 0) {
				gcTime += gc.getCollectionTime();
			}
		}
		
		long gcCountDelta = gcCount - previousGcCount;
		
		long gcTimeDelta = gcTime - previousGcTime;
		
		var heap = memoryBean.getNonHeapMemoryUsage();
		
		var pool = hikari.getHikariPoolMXBean();
		
		DbSnapshot db = readDatabaseSnapshot();
		
		double cpuLoad = osBean.getProcessCpuLoad();
		
		String row = String.join(", ", 
				label,
				Instant.now().toString(),
				String.format("%.2f", elapsed),
				Long.toString(db.ready),
				Long.toString(db.running),
				Long.toString(db.success),
				Long.toString(db.failure),
				Long.toString(claimed),
				String.format("%.2f", claimRate),
				String.format("%.2f", completionRate),
				Long.toString(workers.activeWorkers()),
				Long.toString(pool.getActiveConnections()),
				Long.toString(pool.getIdleConnections()),
				Long.toString(pool.getThreadsAwaitingConnection()),
				Long.toString(heap.getUsed()),
				Long.toString(heap.getCommitted()),
				Integer.toString(threadBean.getThreadCount()),
				Long.toString(gcCountDelta),
				Long.toString(gcTimeDelta),
				String.format("%.4f", cpuLoad),
				Long.toString(db.activeSessions),
				Long.toString(db.waitingSessions),
				Long.toString(db.walBytes));
		
		
		writer.write(row);
		writer.newLine();
		writer.flush();
		
		previousSampleNanos = now;
		previousClaimed = claimed;
		previousCompleted = completed;
		
	}
	
	private DbSnapshot readDatabaseSnapshot() throws Exception {
		
		String sql = """
				SELECT
				(SELECT COUNT(*) FROM job_executions
						WHERE status = 'READY') AS ready,
				(SELECT COUNT(*) FROM job_executions
						WHERE status = 'RUNNING') AS running,
				(SELECT COUNT(*) FROM job_executions 
						WHERE status = 'SUCCESS') AS success,
				(SELECT COUNT(*) FROM job_executions
						WHERE status = 'FAILED') AS failed,
				(SELECT COUNT(*) FROM pg_stat_activity
						WHERE backend_type = 'client_backend'
						AND state = 'active') AS active_sessions,
				(SELECT COUNT(*) FROM  pg_stat_activity
				 		WHERE backend_type = 'client_backend'
				 		AND wait_event IS NOT NULL) AS waiting_sessions,
				 (SELECT wal_bytes FROM pg_stat_wal) AS wal_bytes
				""";
		
		try (Connection connection = dataSource.getConnection();
				Statement statement = connection.createStatement();
				ResultSet rs = statement.executeQuery(sql)) {
			
			rs.next();
			
			return new DbSnapshot(
					rs.getLong("ready"),
					rs.getLong("running"),
					rs.getLong("success"),
					rs.getLong("failed"),
					rs.getLong("active_sessions"),
					rs.getLong("waiting_sessions"),
					rs.getLong("wal_bytes") 
					);
		}
		
	}
	
	private record DbSnapshot(
			long ready,
			long running,
			long success,
			long failure,
			long activeSessions,
			long waitingSessions,
			long walBytes) {}
	

	@Override
	public void close() throws IOException {
		
		sampler.shutdown();
		
		if (writer != null) {
			writer.flush();
			writer.close();
			writer = null;
		}
	}
	
	
}
