package com.example.demo.scheduler.execution.executor.outbox;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.example.demo.execution.outbox.OutboxEntity;
import com.example.demo.execution.outbox.OutboxEventRepository;
import com.example.demo.execution.outbox.OutboxRecoveryService;
import com.example.demo.execution.outbox.OutboxStatus;
import com.example.demo.scheduler.execution.executor.config.MutableClock;

@SpringBootTest
public class OutboxTests {
	
	@Autowired
	OutboxEventRepository repository;
	
	@Autowired
	OutboxRecoveryService recoveryService;
	
	
	@Test
	void shouldRecoverEventWhenPublishDiesAfterKafkaPublish() {
		
		Instant initial =
				Instant.parse("2026-09-15T10:00:00Z");
		
		MutableClock clock = new MutableClock(initial);
		
		OutboxEntity event = OutboxEntity.create(
				"job-executions", 
				"execution-1", 
				"JobExecutionCreated", 
				"{\"executionId\": \"execution-1\"}", 
				initial);
		
		event.claim(initial);
		
		repository.save(event);
		
		clock.advance(Duration.ofSeconds(31));
		
		int recovered = recoveryService.recoverStaleClaims();
		
		assertThat(recovered).isEqualTo(1);
		
		OutboxEntity recoveredEvent = 
				repository.findById(event.getId())
						.orElseThrow();
		
		assertThat(recoveredEvent.getStatus())
					.isEqualTo(OutboxStatus.PENDING);
		
		assertThat(recoveredEvent.getClaimedAt())
				.isNull();
	}

	@Test
	void shouldRecoverStalePublishingEvent() {
		
		Instant initial =
				Instant.parse("2026-09-15T10:00:00Z");
		
		MutableClock clock =
				new MutableClock(initial);
		
		OutboxEntity event = OutboxEntity.create(
				"job-execution", 
				"execution-1", 
				"JobExecutionCreated", 
				"{\"executionId\": \"execution-1\" }", initial);
		
		event.claim(initial);
		
		repository.save(event);
		
		clock.advance(Duration.ofSeconds(31));
		
		int recovered = recoveryService.recoverStaleClaims();
		
		assertThat(recovered).isEqualTo(1);
		
		OutboxEntity recoveredEvent =
				repository.findById(event.getId())
				.orElseThrow();
		
		assertThat(recoveredEvent.getStatus())
				.isEqualTo(OutboxStatus.PENDING);
		
		assertThat(recoveredEvent.getClaimedAt())
				.isNull();

	
	}
}
