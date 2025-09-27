package com.iotsecurity.infrastructure.persistence;

import com.iotsecurity.domain.AccessEvent;
import com.iotsecurity.domain.Device;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AccessEventRepository extends JpaRepository<AccessEvent, Long> {

    Page<AccessEvent> findByDevice(Device device, Pageable pageable);

    Page<AccessEvent> findByEventType(AccessEvent.EventType eventType, Pageable pageable);

    Page<AccessEvent> findByAccessResult(AccessEvent.AccessResult accessResult, Pageable pageable);

    Page<AccessEvent> findByAnomalyDetected(Boolean anomalyDetected, Pageable pageable);

    Page<AccessEvent> findByDeviceAndEventType(Device device, AccessEvent.EventType eventType, Pageable pageable);

    Page<AccessEvent> findByDeviceAndAccessResult(Device device, AccessEvent.AccessResult accessResult, Pageable pageable);

    @Query("SELECT e FROM AccessEvent e WHERE e.device.id = :deviceId")
    Page<AccessEvent> findByDeviceId(@Param("deviceId") Long deviceId, Pageable pageable);

    @Query("SELECT e FROM AccessEvent e WHERE e.timestamp BETWEEN :startDate AND :endDate")
    Page<AccessEvent> findByTimestampBetween(@Param("startDate") LocalDateTime startDate,
                                           @Param("endDate") LocalDateTime endDate, Pageable pageable);

    @Query("SELECT e FROM AccessEvent e WHERE e.riskScore >= :threshold")
    List<AccessEvent> findHighRiskEvents(@Param("threshold") Double threshold);

    @Query("SELECT COUNT(e) FROM AccessEvent e WHERE e.accessResult = :result")
    long countByAccessResult(@Param("result") AccessEvent.AccessResult result);

    @Query("SELECT COUNT(e) FROM AccessEvent e WHERE e.anomalyDetected = true")
    long countAnomalies();

    @Query("SELECT COUNT(e) FROM AccessEvent e WHERE e.timestamp >= :since")
    long countEventsSince(@Param("since") LocalDateTime since);

    @Query("SELECT e FROM AccessEvent e WHERE e.device.id = :deviceId AND e.timestamp >= :since ORDER BY e.timestamp DESC")
    List<AccessEvent> findRecentEventsByDevice(@Param("deviceId") Long deviceId, @Param("since") LocalDateTime since);

    @Query("SELECT AVG(e.processingTimeMs) FROM AccessEvent e WHERE e.timestamp >= :since")
    Double getAverageProcessingTime(@Param("since") LocalDateTime since);
}