package com.example.demo.execution.outbox;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OutboxRecoveryScheduler {

	private final OutboxRecoveryService recoveryService;
	
	public OutboxRecoveryScheduler(
			OutboxRecoveryService recoveryService)
	{
		this.recoveryService = recoveryService;
	}
	
	@Scheduled(fixedDelay= 10_000)
	public void recover() {
		int recovered =
				recoveryService.recoverStaleClaims();
		
		if (recovered > 0) {
			System.out.println("Recovered"
					+ recovered +
					" stale outbox events");
		}
		
	}
}
