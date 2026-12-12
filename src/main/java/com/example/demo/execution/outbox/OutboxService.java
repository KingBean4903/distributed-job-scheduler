package com.example.demo.execution.outbox;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.example.demo.execution.ExecutionMessage;

import tools.jackson.databind.ObjectMapper;

@Service
public class OutboxService {

	private static final String TOPIC = "job-executions";
	
	private final OutboxEventRepository repository;
	private final ObjectMapper objectMapper;
	private final Clock clock;
	
	public OutboxService(
		OutboxEventRepository repository,
		ObjectMapper objectMapper,
		Clock clock) {
		
		this.repository = repository;
		this.objectMapper = objectMapper;
		this.clock = clock;
		
	}
	public void enqueueExecution(UUID executionId) {
		
		try {
			
			ExecutionMessage message =
					new ExecutionMessage(executionId);
			
			String payload = 
					objectMapper.writeValueAsString(message);
			
			OutboxEntity event = OutboxEntity.create(
					TOPIC, 
					executionId.toString(), 
					"JobExectionCreated",
					payload, Instant.now(clock));
			
			repository.save(event);
		} catch(JsonProcessingException e) {
			throw new IllegalStateException("Failed to serialize execution event", e);
		}
	}
	
	
}
