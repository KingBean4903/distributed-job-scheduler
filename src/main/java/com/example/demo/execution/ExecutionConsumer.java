package com.example.demo.execution;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import com.example.demo.exceptions.WorkerCrashException;
import com.example.demo.execution.worker.Worker;

@Component
public class ExecutionConsumer {
	
	private final Worker worker;
	
	public ExecutionConsumer(Worker worker) {
		this.worker = worker;
	}

	@KafkaListener( 
			topics = "job-executions",
			groupId = "scheduler-workers")
	public void consume(
			ExecutionMessage message,
			Acknowledgment acknowledgment) {
		
		try {
			worker.execute(message.executionId());
			
			acknowledgment.acknowledge();
		} catch(CompletionException e) {
			throw new WorkerCrashException(e.getCause().getMessage());
		}
	}
}
