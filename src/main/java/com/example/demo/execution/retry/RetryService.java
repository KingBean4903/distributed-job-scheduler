package com.example.demo.execution.retry;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.execution.domain.JobExecution;
import com.example.demo.execution.executor.ExecutionResult;
import com.example.demo.execution.repository.JobExectionRepository;
import com.example.demo.job.Job;

@Service
public class RetryService {
	
	private final JobExectionRepository executionRepository;
	private final RetryPolicy retryPolicy;
	private final Clock clock;
	
	public RetryService(
			JobExectionRepository executionRepository,
			RetryPolicy retryPolicy,
			Clock clock) {
		this.executionRepository = executionRepository;
		this.retryPolicy = retryPolicy;
		this.clock = clock;
	}
	
	@Transactional
	public boolean handleFailure(
			Job job,
			UUID executionId,
			String workerId,
			ExecutionResult result) { 
		
		JobExecution execution = executionRepository.findById(executionId)
								.orElseThrow(() -> 
										new IllegalStateException(
												"Execution was not found: " + 
										executionId));
		
				
		
		//execution.fail(result.error());
		
		RetryDecision decision = 
					retryPolicy.decide(job, execution, result);
		
		Instant now =
				Instant.now(clock);
				 
		
		if (decision.retry()) {
			Instant nextAttemptAt = Instant
					.now()
					.plusSeconds(decision.delaySeconds());
			
//			execution.scheduleRetry(nextAttemptAt);
		
			int updated = executionRepository.retryIfOwned(
					executionId, 
					workerId, 
					nextAttemptAt, 
					result.error(),
					now);
			return updated == 1;
		} 
				
			int updated = executionRepository.moveToDlqIfOwned(executionId, workerId, workerId, now);
//			execution.moveToDlq(decision.reason());
			
			return updated == 1;
		}
	
	

}
