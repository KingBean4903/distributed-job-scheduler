package com.example.demo.scheduler.execution.lease;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import com.example.demo.execution.domain.ExecutionStatus;
import com.example.demo.execution.domain.JobExecution;
import com.example.demo.execution.executor.ExecutionResult;
import com.example.demo.execution.executor.FailureType;
import com.example.demo.execution.recovery.LeaseRecoveryService;
import com.example.demo.execution.repository.JobExectionRepository;
import com.example.demo.execution.retry.RetryService;
import com.example.demo.execution.service.ExecutionClaimService;
import com.example.demo.job.Job;
import com.example.demo.job.JobRepository;
import com.example.demo.job.JobType;
import com.example.demo.scheduler.execution.executor.config.MutableClock;
import com.example.demo.scheduler.execution.executor.config.TestClockConfig;
import com.example.demo.scheduling.scheduler.MisfirePolicy;

@SpringBootTest
@Import(TestClockConfig.class)
public class StaleWorkerTests {
	
	@Autowired
	ExecutionClaimService claimService;
	
	@Autowired
	MutableClock clock;
	
	@Autowired 
	LeaseRecoveryService recoveryService;
	
	@Autowired
	RetryService retryService;
	
	@Autowired
	JobExectionRepository executionRepository;
	
	@Autowired
	JobRepository jobRepository;
	
	@Test
	public void staleWorkerCannotScheduleRetry() {
	
	UUID executionId=  createReadyExecution(3);
	
	//  A owns it
	claimService.claim(executionId, "worker-a");
	
	// A lease expires
	clock.advance(Duration.ofSeconds(31));
	recoveryService.recoverExpiredLeases();
	
	// B takes ownership
	JobExecution workerB = 
			claimService.claim(executionId, "worker-b");
	
	assertThat(workerB.getWorkerId())
			.isEqualTo("worker-b");
	
	// A finally receives a failure
	ExecutionResult failure = 
			ExecutionResult.failure(
					FailureType.SERVER_ERROR, 
					500, 
					"provider failed");
	
	Job job = jobRepository.findById(workerB.getJobId())
					.orElseThrow();
	
	boolean handled = 
				retryService.handleFailure(
						job, 
						executionId, 
						"worker-a", 
						failure);
	
	assertThat(handled).isFalse();
	
	JobExecution current =
			executionRepository
					.findById(executionId)
					.orElseThrow();
	
	assertThat(current.getStatus())
			.isEqualTo( ExecutionStatus.RUNNING);
	
	assertThat(current.getWorkerId())
			.isEqualTo("worker-b");
				
	
	}
	
	// Test legitimate failure
	@Test
	void currentWorkerCanScheduleRetry() {
		
		UUID executionId = createReadyExecution(3);
		
		JobExecution executionA = claimService.claim(executionId, "worker-A");
		
		ExecutionResult failure =
				ExecutionResult.failure(
						FailureType.SERVER_ERROR, 
						500, 
						"provider failure");
		
		Job job = jobRepository.findById(executionA.getJobId())
				.orElseThrow();
		
		boolean handled = 
				retryService.handleFailure(
						job, 
						executionId, 
						"worker-A", 
						failure);
		
		
		assertThat(handled).isTrue();
		
		JobExecution execution  = 
				executionRepository.findById(executionId)
				.orElseThrow();
		
		assertThat(execution.getStatus())
			.isEqualTo(ExecutionStatus.READY);
		
		assertThat(execution.getWorkerId())
				.isNull();
		
		assertThat(execution.getNextAttemptAt())
				.isNotNull();
		
	}	
	
	// Test Exhausted retries
	void exhaustedExecutionMovesToDlq() {
		
		UUID executionId = createReadyExecution(0);
		
		JobExecution executionA = claimService.claim(executionId, "worker-A");
		
		ExecutionResult  result =
				ExecutionResult.failure(
						FailureType.SERVER_ERROR, 
						500, 
						"provider failed");
		
		
		
		Job job = jobRepository.findById(executionA.getJobId())
				.orElseThrow();
		
		boolean handled = 
				retryService.handleFailure(
						job, 
						executionId, 
						"worker-A", 
						result);
		
		assertThat(handled).isTrue();
		
		JobExecution execution = 
				executionRepository
						.findById(executionId)
						.orElseThrow();
		
		assertThat(execution.getStatus())
				.isEqualTo(ExecutionStatus.DLQ);
	}
	
	
	private UUID createReadyExecution(int retries) {
		
		
		Job job = Job.create(
				"Stale Print JOb", 
				JobType.HTTP, 
				"*/5 * * * *", 
				"UTC", 
				"https://example.com", 
				MisfirePolicy.SKIP_MISSED, 
				1, retries, 30);
		
		job.advanceNextRunAt(clock.instant());
		
		jobRepository.save(job);
		
		JobExecution execution =
					JobExecution.create(job.getId(), clock.instant());
		
		executionRepository.save(execution);
		
		return execution.getId();
	}

}
