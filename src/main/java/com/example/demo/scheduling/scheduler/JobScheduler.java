package com.example.demo.scheduling.scheduler;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.ExecutorService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.example.demo.benchmark.BenchmarkProperties;
import com.example.demo.execution.domain.JobExecution;
import com.example.demo.execution.service.ExecutionClaimService;
import com.example.demo.execution.worker.Worker;

import jakarta.annotation.PostConstruct;

@Component
public class JobScheduler {
	
	private final ConfigurableApplicationContext context;
	
	private final JobSchedulingService jobSchedulingService;
	private final ExecutionClaimService claimService;
	private final ExecutorService workerExecutor;
	private final Worker worker;
	
	private Instant deadline = Instant.now().plusSeconds(330);
	

	
	public JobScheduler(JobSchedulingService 
			jobSchedulingService,
			ExecutorService workerExecutor,
			Worker worker,
			ConfigurableApplicationContext context,
			 ExecutionClaimService claimService) {
		this.jobSchedulingService = jobSchedulingService;
		this.claimService = claimService;
		
		this.context = context;
		
		this.workerExecutor = workerExecutor;
		this.worker = worker;
		
		 
	}
	
	/*@Scheduled(fixedDelay = 1000)
	public void tick() {
		jobSchedulingService.processDueJobs();
	}*/
	
	@Scheduled(initialDelay = 330_000, fixedDelay = Long.MAX_VALUE)
	public void shutdownAfterTimeout() {
		int exitCode = SpringApplication.exit(context, () -> 0);
		System.exit(exitCode);
	}
	
	@Scheduled(fixedRate = 1000)
	public void execute() {
		worker.runOnce(100);
	}
}
