package com.example.demo.execution;

import java.util.UUID;

import org.apache.kafka.common.Uuid;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class ExecutionProducer {

	private final String TOPIC = "job-executions";
	
	private final KafkaTemplate<String, ExecutionMessage> kafkaTemplate;
	
	public ExecutionProducer(
			@Qualifier("jsonKafkaTemplate") KafkaTemplate<String, ExecutionMessage> kafkaTemplate) {
		this.kafkaTemplate = kafkaTemplate;
	}
	
	public void publish(UUID executionId) {
		ExecutionMessage message = 
				 new ExecutionMessage(executionId);
		
		kafkaTemplate.send(TOPIC,
				executionId.toString(), message);
	}
	
	
	
}
