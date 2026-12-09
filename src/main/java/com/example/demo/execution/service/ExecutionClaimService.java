package com.example.demo.execution.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.example.demo.execution.domain.ExecutionStatus;
import com.example.demo.execution.domain.JobExecution;
import com.example.demo.execution.repository.JobExectionRepository;

import jakarta.transaction.Transactional;

@Service
public class ExecutionClaimService {

	private final JobExectionRepository executionRepository;
	private final Duration workerLeaseDuration;
	private final ExecutionClaimHook claimHook;
	private final Clock clock;
		
	public ExecutionClaimService(
			JobExectionRepository executionRepository,
			Duration workerLeaseDuration,
			ExecutionClaimHook claimHook,
			Clock clock) {
		this.executionRepository = executionRepository;
		this.workerLeaseDuration = workerLeaseDuration;
		this.claimHook = claimHook;
		this.clock = clock;
	}
	
	@Transactional
	public List<JobExecution> claim(
			String workerId,
			int limit) {
		
		Instant now = Instant.now(clock);
		
		List<JobExecution> executions =
				executionRepository.findReadyExecutionsForUpdate(limit, now);
		
		Instant leaseExpiresAt =
					now.plusSeconds(workerLeaseDuration.getSeconds());
		
		for (JobExecution execution: executions) {
			execution.start(workerId, leaseExpiresAt);
		}
		
		return executions;
	}
	
	@Transactional
	public JobExecution claim(
			UUID executionId,
			String workerId) {
		
		JobExecution execution =
				executionRepository.findByIdForUpdate( 
						executionId)
						.orElseThrow(() -> new IllegalArgumentException(
								"Execution not found: " + executionId));
		
		if(execution.getStatus() != ExecutionStatus.READY) {
			return null;
		}
		
		Instant now = Instant.now(clock);
		
		Instant leaseExpiresAt = now.plus(workerLeaseDuration);
		
		
		execution.start(workerId, leaseExpiresAt);
		

		return execution;
		
	}
	
}
