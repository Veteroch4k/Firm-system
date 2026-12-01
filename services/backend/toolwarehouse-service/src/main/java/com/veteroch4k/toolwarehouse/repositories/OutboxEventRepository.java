package com.veteroch4k.toolwarehouse.repositories;

import com.veteroch4k.toolwarehouse.models.outbox.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {


    @NativeQuery("""
            SELECT * FROM toolwarehouse_service.outbox_events
            WHERE status = 'NEW'
            ORDER BY id
            LIMIT :batchSize
            FOR UPDATE SKIP LOCKED
            """)
    List<OutboxEvent> findBatchForPublish(@Param("batchSize") int batchSize);
}
