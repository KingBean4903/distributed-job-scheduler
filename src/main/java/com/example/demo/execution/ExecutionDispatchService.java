package com.example.demo.execution;

import java.util.UUID;

import org.springframework.stereotype.Service;

@Service
public class ExecutionDispatchService {

	private final ExecutionProducer producer;
	
	public ExecutionDispatchService(ExecutionProducer producer) {
		this.producer = producer;
	}
	
	
	public void dispatch(UUID executionId) {
			producer.publish(executionId);
	}
	
}
