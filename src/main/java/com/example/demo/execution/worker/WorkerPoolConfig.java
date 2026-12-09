package com.example.demo.execution.worker;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class WorkerPoolConfig {
	
	@Bean(destroyMethod = "shutdown")
	public ExecutorService workerExecutor(
			@Value("${scheduler.worker.threads:4}")
			int threads,
			@Value("${scheduler.worker.queue-capacity:100}")
			int queueCapacity) {
		
					return new ThreadPoolExecutor(
							threads, 
							threads, 
							0L,
							TimeUnit.MILLISECONDS,
							new ArrayBlockingQueue<>(queueCapacity),
							new ThreadPoolExecutor.CallerRunsPolicy());
			}
	
	
}
