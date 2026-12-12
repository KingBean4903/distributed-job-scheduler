package com.example.demo.execution.outbox;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OutboxClaimService {

	private final OutboxEventRepository repository;
	private final Clock clock;
	
	public OutboxClaimService(
			 OutboxEventRepository repository,
			 Clock clock)
	{
		this.repository = repository;
		
		this.clock = clock;
	}
	
	@Transactional
	public List<OutboxEntity> claim(int limit) {
		
		Instant now = Instant.now(clock);
		
		List<OutboxEntity> events = 
				repository.findPendingForUpdate(now, limit);
		
		for (OutboxEntity event: events) {
			event.claim(now);
		}
		
		return events;
	}
	
	
}
