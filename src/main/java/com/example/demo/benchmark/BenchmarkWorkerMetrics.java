package com.example.demo.benchmark;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.LongAdder;

public class BenchmarkWorkerMetrics {
	
	private final AtomicInteger activeWorkers =
			new AtomicInteger();
	
	private final LongAdder claimedJobs = new LongAdder();
	
	private final LongAdder completedJobs = new LongAdder();
	
	public void onClaimed(int count) {
		claimedJobs.add(count);
	}
	
	public void onExecutionStarted() {
		activeWorkers.incrementAndGet();
	}
	
	public void onExecutionFinished() {
		activeWorkers.decrementAndGet();
		completedJobs.increment();
	}
	
	public int activeWorkers() {
		return activeWorkers.get();
	}
	
	public long claimedJobs() {
		return claimedJobs.sum();
	}
	
	public long completedJobs() {
		return completedJobs.sum();
	}

}
