package com.example.demo.scheduler.execution.executor;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.apache.kafka.common.Uuid;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.example.demo.execution.domain.ExecutionStatus;
import com.example.demo.execution.domain.JobExecution;
import com.example.demo.execution.repository.JobExectionRepository;
import com.example.demo.execution.service.ExecutionClaimService;
import com.example.demo.job.Job;
import com.example.demo.job.JobRepository;
import com.example.demo.job.JobType;
import com.example.demo.scheduling.scheduler.MisfirePolicy;

@SpringBootTest
public class ExecutionClaimServiceConcurrencyTest {

	@Autowired
	private ExecutionClaimService claimService;
	
	@Autowired
	private JobExectionRepository repository;
	
	@Autowired
	private JobRepository jobRepository;
	
	@Test
	void onlyOneWorkerCanClaimExecution() throws Exception {
		
		Job job =Job.create(
				"claim-test-job", 
				JobType.HTTP, 
				"*/5 * * * *", 
				"UTC", 
				"http://localhost:8800/load-test", 
				MisfirePolicy.SKIP_MISSED, 
				1, 
				0, 
				30);
		
		jobRepository.saveAndFlush(job);
		
		
		JobExecution execution = 
				
				JobExecution.create(job.getId(), 
						Instant.parse("2026-09-15T10:00:00Z"));
		
		execution = repository.saveAndFlush(execution);
		
		UUID executionId=  execution.getId();
		
		ExecutorService executor =  Executors.newFixedThreadPool(2);
		
		CyclicBarrier barrier = new CyclicBarrier(2);

		
		try {
			
			Future<JobExecution> worker1 =
					executor.submit(() -> { 
						
						barrier.await();
						
						return claimService.claim(
								executionId, 
								"worker-A");
						});
			
			Future<JobExecution> workerB = 
					executor.submit(() -> {
						
								barrier.await();
						
								return claimService.claim(
										executionId, 
										"worker-B");
			});
			
			JobExecution resultA = 
						worker1.get(5, TimeUnit.SECONDS);
			
			JobExecution resultB = 
					workerB.get(5, TimeUnit.SECONDS);
			
			assertThat(resultA == null || resultB == null)
					.isTrue();
			
			JobExecution winner = 
					resultA != null ? resultA : resultB; 
			
			assertThat(winner.getStatus())
					.isEqualTo(ExecutionStatus.RUNNING);
			
			assertThat(winner.getWorkerId())
					.isIn("worker-A","worker-B");
			
			
		} finally {
			executor.shutdownNow();
		}
					

	}
	
}
