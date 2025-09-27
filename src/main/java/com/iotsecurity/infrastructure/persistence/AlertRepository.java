package com.iotsecurity.infrastructure.persistence;

import com.iotsecurity.domain.Alert;
import com.iotsecurity.domain.Device;
import com.iotsecurity.domain.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AlertRepository extends JpaRepository<Alert, Long> {

    Page<Alert> findByStatus(Alert.AlertStatus status, Pageable pageable);

    Page<Alert> findBySeverity(Alert.AlertSeverity severity, Pageable pageable);

    Page<Alert> findByAlertType(Alert.AlertType alertType, Pageable pageable);

    Page<Alert> findByDevice(Device device, Pageable pageable);

    Page<Alert> findByAssignedToUser(User user, Pageable pageable);

    Page<Alert> findByAssignedToUserIsNull(Pageable pageable);

    @Query("SELECT a FROM Alert a WHERE a.device.id = :deviceId")
    Page<Alert> findByDeviceId(@Param("deviceId") Long deviceId, Pageable pageable);

    @Query("SELECT a FROM Alert a WHERE a.status = :status AND a.severity = :severity")
    Page<Alert> findByStatusAndSeverity(@Param("status") Alert.AlertStatus status,
                                       @Param("severity") Alert.AlertSeverity severity, Pageable pageable);

    @Query("SELECT a FROM Alert a WHERE a.createdAt BETWEEN :startDate AND :endDate")
    Page<Alert> findByCreatedAtBetween(@Param("startDate") LocalDateTime startDate,
                                      @Param("endDate") LocalDateTime endDate, Pageable pageable);

    @Query("SELECT a FROM Alert a WHERE a.status IN :statuses")
    List<Alert> findByStatusIn(@Param("statuses") List<Alert.AlertStatus> statuses);

    @Query("SELECT COUNT(a) FROM Alert a WHERE a.status = :status")
    long countByStatus(@Param("status") Alert.AlertStatus status);

    @Query("SELECT COUNT(a) FROM Alert a WHERE a.severity = :severity")
    long countBySeverity(@Param("severity") Alert.AlertSeverity severity);

    @Query("SELECT COUNT(a) FROM Alert a WHERE a.alertType = :alertType")
    long countByAlertType(@Param("alertType") Alert.AlertType alertType);

    @Query("SELECT COUNT(a) FROM Alert a WHERE a.assignedToUser IS NULL")
    long countUnassigned();

    @Query("SELECT COUNT(a) FROM Alert a WHERE a.createdAt >= :since")
    long countAlertsSince(@Param("since") LocalDateTime since);

    @Query("SELECT a FROM Alert a WHERE a.notificationSent = false")
    List<Alert> findAlertsWithPendingNotifications();

    @Query("SELECT a FROM Alert a WHERE a.status = 'OPEN' AND a.severity IN ('HIGH', 'CRITICAL') ORDER BY a.createdAt DESC")
    List<Alert> findCriticalOpenAlerts();

    @Query("SELECT a FROM Alert a WHERE a.assignedToUser.id = :userId AND a.status IN ('OPEN', 'IN_PROGRESS')")
    List<Alert> findActiveAlertsByUser(@Param("userId") Long userId);

    @Query("SELECT a.alertType, COUNT(a) FROM Alert a WHERE a.createdAt >= :since GROUP BY a.alertType")
    List<Object[]> getAlertTypeStatistics(@Param("since") LocalDateTime since);

    @Query("SELECT a.severity, COUNT(a) FROM Alert a WHERE a.createdAt >= :since GROUP BY a.severity")
    List<Object[]> getAlertSeverityStatistics(@Param("since") LocalDateTime since);
}