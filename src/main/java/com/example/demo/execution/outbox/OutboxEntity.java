package com.example.demo.execution.outbox;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "outbox_events")
public class OutboxEntity {

	@Id
	private UUID id;
	
	@Column(nullable = false)
	private String topic;
	
	@Column(name = "event_type", nullable= false)
	private String eventType;
	
	@Column(name = "event_key", nullable= false)
	private String eventKey;
	
	@Column(nullable=false, columnDefinition="TEXT")
	private String payload;
	
	@Enumerated(EnumType.STRING)
	@Column(nullable= false)
	private OutboxStatus status;
	
	@Column(nullable = false)
	private int attempts;
	
	@Column(name = "next_attempt_at", nullable =false)
	private Instant nextAttemptAt;
	
	@Column(name="last_error")
	private String lastError;
	
	@Column(name="created_at", nullable=false)
	private Instant createdAt;
	
	@Column(name="published_at")
	private Instant publishedAt;
	
	// Measure stale
	@Column(name="claimed_at")
	private Instant claimedAt;
	
	
	protected OutboxEntity() {}
	
	public OutboxEntity(
			UUID id,
			String topic,
			String eventKey,
			String eventType,
			String payload,
			Instant createdAt
			) {
		
		this.id = id;
		this.topic= topic;
		this.eventType = eventType;
		this.payload = payload;
		this.eventKey = eventKey;
		this.status = OutboxStatus.PENDING;
		this.attempts = 0;
		this.nextAttemptAt = createdAt;
		this.createdAt = createdAt;
	}
	
	
	public static OutboxEntity create(
			String topic,
			String eventKey, 
			String eventType,
			String payload,
			Instant now) {
		
		return new OutboxEntity(
				UUID.randomUUID(),
				topic,
				eventKey,
				eventType,
				payload,
				now);
	}
	
	// Claim events
	public void claim(Instant now) {
		if (status != OutboxStatus.PENDING) {
				throw new IllegalStateException(
						"Only pending events can be claimed");
		}
		
		claimedAt = now;
		status = OutboxStatus.PUBLISHING;
		attempts++;
	}
	
	public void markPublished(Instant now) {
		if (status != OutboxStatus.PUBLISHING) {
			throw new IllegalStateException( 
					"Only publishing events can be marked as published");
		}
		
		status = OutboxStatus.PUBLISHED;
		publishedAt = now;
		claimedAt = null;
	}
	
	public void markFailed(String error, Instant nextAttemptAt) {
		if (status != OutboxStatus.PUBLISHING) {
			throw new IllegalStateException("Only publishing events can fail");
		}
		
		status = OutboxStatus.PENDING;
		lastError = error;
		this.nextAttemptAt = nextAttemptAt;
		
		claimedAt = null;
	}
	
	public UUID getId() { return id; }
	public String getTopic() { return topic; }
	public String getEventKey() { return eventKey; }
	public String getEventType() { return eventType; }
	public String getPayload() { return payload; }
	public OutboxStatus getStatus() { return status; }
	public int getAttempts() { return attempts; }
	public Instant getNextAttempt() { return nextAttemptAt; }
	public String getLastError() {  return lastError; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getPublishedAt() {  return publishedAt; }
	public Instant getClaimedAt() { return claimedAt; }
	
}
