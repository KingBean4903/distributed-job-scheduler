package com.example.demo.execution.outbox;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OutboxRecoveryService {

	private final OutboxEventRepository repository;
	private final Clock clock;
	
	public OutboxRecoveryService(
			OutboxEventRepository repository,
			 Clock clock) {
		this.repository = repository;
		this.clock = clock;
	}
	
	
	private final Duration claimTimeout = 
			Duration.ofSeconds(30);
	
	@Transactional
	public int recoverStaleClaims() {
		Instant now = Instant.now(clock);
		
		Instant staleBefore = now.minus(claimTimeout);
		
		return repository.recoverStaleClaims(staleBefore, now);
		
	}
	
}
