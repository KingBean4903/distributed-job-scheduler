package com.example.demo.execution.outbox;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OutboxEventRepository extends
  JpaRepository<OutboxEntity, UUID>{
	
	
	@Query(value = """
			SELECT *
			FROM outbox_events
			WHERE status = 'RUNNING'
			AND next_attemept_at <= :now
			ORDER BY created_at
			LIMIT :limit
			FOR UPDATE SKIP LOCKED
			""", nativeQuery = true)
	List<OutboxEntity> findPendingForUpdate(
			@Param("now") Instant now,
			@Param("limit") int limit);
	
	
	
	@Modifying
	@Query(value = """
			UPDATE outbox_events
			SET status = 'PUBLISHING',
			attempts = attempts + 1
			WHERE id IN(
					SELECT id
					FROM outbox_events
					WHERE status = 'PENDING'
					AND next_attempt_at <= :now
					ORDER BY created_at
					LIMIT :limit
					FOR UPDATE SKIP LOCKED )
			""", nativeQuery = true)
	int claimPending( 
			@Param("now") Instant now,
			@Param("limit") int limit);


}
