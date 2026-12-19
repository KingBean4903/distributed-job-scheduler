package com.example.demo.scheduler.execution.executor;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.Acknowledgment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import org.apache.kafka.common.Uuid;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.example.demo.exceptions.WorkerCrashException;
import com.example.demo.execution.ExecutionConsumer;
import com.example.demo.execution.ExecutionMessage;
import com.example.demo.execution.ExecutionProducer;
import com.example.demo.execution.domain.ExecutionStatus;
import com.example.demo.execution.domain.JobExecution;
import com.example.demo.execution.repository.JobExectionRepository;
import com.example.demo.job.Job;
import com.example.demo.job.JobRepository;
import com.example.demo.job.JobType;
import com.example.demo.scheduling.scheduler.MisfirePolicy;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

@SpringBootTest
@ExtendWith(MockitoExtension.class)
public class KafkaCrashTests {
	
	@Autowired
	ExecutionConsumer consumer;
	
	private static final String TOPIC = "job-executions";
	private static final String GROUP = "scheduler-workers";
	
	@Autowired
	KafkaTemplate<String, ExecutionMessage> kafkaTemplate;
	
	@Mock
	private Acknowledgment acknowledgment;
	
	@Autowired
	JobRepository jobRepository;
	
	@Autowired
	JobExectionRepository executionRepository;
	
	@Test
	void messageIsDeliveredWhenWorkerCrashesBeforeClaim() throws InterruptedException {
		
		UUID executionId = createReadyExecution();
		
		// TODO : send to kafka
		
//		assertThrows(
//				WorkerCrashException.class,
//				() -> consumer.consume(new ExecutionMessage(executionId), acknowledgment));
		
		
		// TODO create two workers
		// using ExcutorService
		// crash worker A let 
		// workerB execute
		// assert workerA crash
		// assert JobExecution is 1
		
		kafkaTemplate.send(
				TOPIC,
				executionId.toString(),
				new ExecutionMessage(executionId));
		
		
		ExecutorService executor = 
				Executors.newSingleThreadExecutor();	
		
		
		CountDownLatch excutionClaimed = new CountDownLatch(1);
		CountDownLatch allowCrash = new CountDownLatch(1);
		
		Future<?> worker= executor.submit(() -> {
						
			excutionClaimed.countDown();
			
			allowCrash.await();
			
			throw new WorkerCrashException("Worker Crashed");
			
		});
		
		excutionClaimed.await();
		
		allowCrash.countDown();
		
		JobExecution execution = executionRepository
									.findById(executionId)
							.orElseThrow();
		
		assertThat(execution.getStatus())
				.isEqualTo(ExecutionStatus.READY);
		
		verify(acknowledgment, never())
				.acknowledge();
		
		executor.shutdown();
	}
	
	
	UUID createReadyExecution( ) { 
		
		
			Job job =Job.create(
					"kafka-test-job", 
					JobType.HTTP, 
					"*/5 * * * *", 
					"UTC", 
					"http://localhost:8800/load-test", 
					MisfirePolicy.SKIP_MISSED, 
					1, 
					0, 
					30);
			
			// job.advanceNextRunAt(Instant.parse(CONSTANT_DATE));
			
	
		
		jobRepository.save(job);
		jobRepository.flush();
		
		JobExecution execution = JobExecution.create(job.getId(), 
						Instant.now());
		
		execution = executionRepository.save(execution);
		executionRepository.flush();
		
		return execution.getId();
	}

}
