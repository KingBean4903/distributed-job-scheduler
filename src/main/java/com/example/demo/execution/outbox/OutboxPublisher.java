package com.example.demo.execution.outbox;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;


@Component
public class OutboxPublisher {

	private final OutboxEventRepository repository;
	private final KafkaTemplate<String, String> kafkaTemplate;
	
	private final Clock clock;
	
	public OutboxPublisher(
			OutboxEventRepository repository,
			@Qualifier("stringKafkaTemplate") KafkaTemplate<String, String> kafkaTemplate,
			Clock clock) {
		this.repository = repository;
		this.kafkaTemplate = kafkaTemplate;
		this.clock = clock;
	}
	
	@Scheduled(fixedDelay = 1000)
	public void publish() {
		Instant now = Instant.now(clock);
		
		List<OutboxEntity> events = 
				repository.findPendingForUpdate(now,50);
		
		for (OutboxEntity event : events) {
			publishEvent(event);
		}
		
		
	}
	
	private void publishEvent(OutboxEntity event) {
		
		try { 
			
			kafkaTemplate
				.send(event.getTopic(), 
						event.getEventKey(),
						event.getPayload()
						)
				.get(10, TimeUnit.SECONDS);
			
			markPublished(event);
			
		} catch (Exception e) {
			
			System.out.println("Failed to publish outbox event " + event.getId());
			
			markFailed(event, e);
		}
	}
	
	private void markPublished(OutboxEntity event) {
		repository.findById(event.getId())
				.ifPresent(current -> {
					
					current.markPublished(Instant.now());
				

						repository.save(current);
				});
	}
	
	private void markFailed(OutboxEntity event, Exception exception) {
		repository.findById(event.getId())
				.ifPresent(current -> {
					Instant now = Instant.now(clock);
					
					current.markFailed(exception.getMessage(), now.plusSeconds(50));
					
					repository.save(current);
				});
	}
		
	
	
}
