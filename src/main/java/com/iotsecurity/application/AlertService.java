package com.iotsecurity.application;

import com.iotsecurity.domain.Alert;
import com.iotsecurity.domain.User;
import com.iotsecurity.dto.AlertDto;
import com.iotsecurity.infrastructure.persistence.AlertRepository;
import com.iotsecurity.infrastructure.persistence.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional
public class AlertService {

    private static final Logger logger = LoggerFactory.getLogger(AlertService.class);

    private final AlertRepository alertRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    @Autowired
    public AlertService(
            AlertRepository alertRepository,
            UserRepository userRepository,
            NotificationService notificationService
    ) {
        this.alertRepository = alertRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public Page<AlertDto> getAllAlerts(
            Pageable pageable,
            Alert.AlertStatus status,
            Alert.AlertSeverity severity,
            Alert.AlertType alertType,
            Long deviceId,
            Boolean unassignedOnly
    ) {
        Page<Alert> alerts;

        if (unassignedOnly != null && unassignedOnly) {
            alerts = alertRepository.findByAssignedToUserIsNull(pageable);
        } else if (status != null && severity != null) {
            alerts = alertRepository.findByStatusAndSeverity(status, severity, pageable);
        } else if (deviceId != null) {
            alerts = alertRepository.findByDeviceId(deviceId, pageable);
        } else if (status != null) {
            alerts = alertRepository.findByStatus(status, pageable);
        } else if (severity != null) {
            alerts = alertRepository.findBySeverity(severity, pageable);
        } else if (alertType != null) {
            alerts = alertRepository.findByAlertType(alertType, pageable);
        } else {
            alerts = alertRepository.findAll(pageable);
        }

        return alerts.map(AlertDto::new);
    }

    @Transactional(readOnly = true)
    public AlertDto getAlertById(Long alertId) {
        Alert alert = alertRepository.findById(alertId)
                .orElseThrow(() -> new RuntimeException("Alert not found: " + alertId));

        return new AlertDto(alert);
    }

    public AlertDto createAlert(AlertDto alertDto, String createdByUsername) {
        Alert alert = new Alert();
        alert.setTitle(alertDto.getTitle());
        alert.setDescription(alertDto.getDescription());
        alert.setSeverity(alertDto.getSeverity());
        alert.setAlertType(alertDto.getAlertType());
        alert.setStatus(Alert.AlertStatus.OPEN);
        alert.setRiskScore(alertDto.getRiskScore());

        // Set device if provided
        if (alertDto.getDeviceId() != null) {
            // Note: In a complete implementation, you'd inject DeviceRepository here
            // For now, we'll leave this as a placeholder
            logger.info("Alert created for device ID: {}", alertDto.getDeviceId());
        }

        Alert savedAlert = alertRepository.save(alert);

        // Send notifications asynchronously
        sendAlertNotifications(savedAlert);

        logger.info("Manual alert created: {} (ID: {}) by user: {}",
                savedAlert.getTitle(), savedAlert.getId(), createdByUsername);

        return new AlertDto(savedAlert);
    }

    public AlertDto createAlertFromEvent(Alert alert) {
        Alert savedAlert = alertRepository.save(alert);

        // Send notifications asynchronously
        sendAlertNotifications(savedAlert);

        logger.info("System alert created: {} (ID: {}) for device: {}",
                savedAlert.getTitle(), savedAlert.getId(),
                savedAlert.getDevice() != null ? savedAlert.getDevice().getName() : "N/A");

        return new AlertDto(savedAlert);
    }

    public AlertDto assignAlert(Long alertId, Long userId, String assignedByUsername) {
        Alert alert = alertRepository.findById(alertId)
                .orElseThrow(() -> new RuntimeException("Alert not found: " + alertId));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found: " + userId));

        alert.assignTo(user);
        Alert updatedAlert = alertRepository.save(alert);

        logger.info("Alert {} assigned to user {} by {}", alertId, user.getUsername(), assignedByUsername);

        return new AlertDto(updatedAlert);
    }

    public AlertDto resolveAlert(Long alertId, String resolvedByUsername, String notes) {
        Alert alert = alertRepository.findById(alertId)
                .orElseThrow(() -> new RuntimeException("Alert not found: " + alertId));

        User resolvedByUser = userRepository.findByUsername(resolvedByUsername)
                .orElseThrow(() -> new RuntimeException("User not found: " + resolvedByUsername));

        alert.resolve(resolvedByUser.getId(), notes);
        Alert resolvedAlert = alertRepository.save(alert);

        logger.info("Alert {} resolved by user: {}", alertId, resolvedByUsername);

        return new AlertDto(resolvedAlert);
    }

    public AlertDto markAsFalsePositive(Long alertId, String resolvedByUsername, String notes) {
        Alert alert = alertRepository.findById(alertId)
                .orElseThrow(() -> new RuntimeException("Alert not found: " + alertId));

        User resolvedByUser = userRepository.findByUsername(resolvedByUsername)
                .orElseThrow(() -> new RuntimeException("User not found: " + resolvedByUsername));

        alert.markAsfalsePositive(resolvedByUser.getId(), notes);
        Alert updatedAlert = alertRepository.save(alert);

        logger.info("Alert {} marked as false positive by user: {}", alertId, resolvedByUsername);

        return new AlertDto(updatedAlert);
    }

    public Map<String, Object> resendNotification(Long alertId, String channels) {
        Alert alert = alertRepository.findById(alertId)
                .orElseThrow(() -> new RuntimeException("Alert not found: " + alertId));

        Map<String, Object> result = new HashMap<>();
        List<String> channelList = List.of(channels.split(","));

        boolean telegramSent = false;
        boolean slackSent = false;

        if (channelList.contains("telegram")) {
            telegramSent = notificationService.sendTelegramAlert(alert);
            if (telegramSent) {
                alert.setTelegramSent(true);
            }
        }

        if (channelList.contains("slack")) {
            slackSent = notificationService.sendSlackAlert(alert);
            if (slackSent) {
                alert.setSlackSent(true);
            }
        }

        alert.setNotificationSent(telegramSent || slackSent);
        alertRepository.save(alert);

        result.put("telegramSent", telegramSent);
        result.put("slackSent", slackSent);
        result.put("timestamp", LocalDateTime.now());

        logger.info("Notification resent for alert: {}", alertId);

        return result;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getAlertStatistics() {
        Map<String, Object> statistics = new HashMap<>();

        long totalAlerts = alertRepository.count();
        long openAlerts = alertRepository.countByStatus(Alert.AlertStatus.OPEN);
        long inProgressAlerts = alertRepository.countByStatus(Alert.AlertStatus.IN_PROGRESS);
        long resolvedAlerts = alertRepository.countByStatus(Alert.AlertStatus.RESOLVED);
        long unassignedAlerts = alertRepository.countUnassigned();

        statistics.put("totalAlerts", totalAlerts);
        statistics.put("openAlerts", openAlerts);
        statistics.put("inProgressAlerts", inProgressAlerts);
        statistics.put("resolvedAlerts", resolvedAlerts);
        statistics.put("unassignedAlerts", unassignedAlerts);

        // Severity distribution
        Map<String, Long> severityDistribution = new HashMap<>();
        for (Alert.AlertSeverity severity : Alert.AlertSeverity.values()) {
            long count = alertRepository.countBySeverity(severity);
            severityDistribution.put(severity.name(), count);
        }
        statistics.put("severityDistribution", severityDistribution);

        // Type distribution
        Map<String, Long> typeDistribution = new HashMap<>();
        for (Alert.AlertType type : Alert.AlertType.values()) {
            long count = alertRepository.countByAlertType(type);
            typeDistribution.put(type.name(), count);
        }
        statistics.put("typeDistribution", typeDistribution);

        // Recent alerts (last 24 hours)
        LocalDateTime twentyFourHoursAgo = LocalDateTime.now().minusHours(24);
        long recentAlerts = alertRepository.countAlertsSince(twentyFourHoursAgo);
        statistics.put("recentAlerts", recentAlerts);

        return statistics;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getAlertDashboard() {
        Map<String, Object> dashboard = new HashMap<>();

        // Critical open alerts
        List<Alert> criticalAlerts = alertRepository.findCriticalOpenAlerts();
        List<AlertDto> criticalAlertDtos = criticalAlerts.stream()
                .map(AlertDto::new)
                .collect(Collectors.toList());
        dashboard.put("criticalAlerts", criticalAlertDtos);

        // Alert trend (last 7 days)
        Map<String, Long> alertTrend = new HashMap<>();
        for (int i = 6; i >= 0; i--) {
            LocalDateTime dayStart = LocalDateTime.now().minusDays(i).withHour(0).withMinute(0).withSecond(0);
            LocalDateTime dayEnd = dayStart.plusDays(1);
            long dailyCount = alertRepository.findByCreatedAtBetween(dayStart, dayEnd, Pageable.unpaged()).getTotalElements();
            alertTrend.put(dayStart.toLocalDate().toString(), dailyCount);
        }
        dashboard.put("alertTrend", alertTrend);

        // Top alert types (last 30 days)
        LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);
        List<Object[]> typeStats = alertRepository.getAlertTypeStatistics(thirtyDaysAgo);
        Map<String, Long> topAlertTypes = new HashMap<>();
        for (Object[] stat : typeStats) {
            topAlertTypes.put(((Alert.AlertType) stat[0]).name(), (Long) stat[1]);
        }
        dashboard.put("topAlertTypes", topAlertTypes);

        // Severity trend (last 30 days)
        List<Object[]> severityStats = alertRepository.getAlertSeverityStatistics(thirtyDaysAgo);
        Map<String, Long> severityTrend = new HashMap<>();
        for (Object[] stat : severityStats) {
            severityTrend.put(((Alert.AlertSeverity) stat[0]).name(), (Long) stat[1]);
        }
        dashboard.put("severityTrend", severityTrend);

        // Response time metrics
        dashboard.put("averageResolutionTime", calculateAverageResolutionTime());

        return dashboard;
    }

    public void processAutomaticAlerts() {
        // Find alerts that need notifications
        List<Alert> pendingNotifications = alertRepository.findAlertsWithPendingNotifications();

        for (Alert alert : pendingNotifications) {
            sendAlertNotifications(alert);
        }

        // Auto-close old resolved alerts
        LocalDateTime oneWeekAgo = LocalDateTime.now().minusWeeks(1);
        List<Alert> oldResolvedAlerts = alertRepository.findByStatusIn(
                List.of(Alert.AlertStatus.RESOLVED, Alert.AlertStatus.FALSE_POSITIVE));

        for (Alert alert : oldResolvedAlerts) {
            if (alert.getResolvedAt() != null && alert.getResolvedAt().isBefore(oneWeekAgo)) {
                alert.setStatus(Alert.AlertStatus.CLOSED);
                alertRepository.save(alert);
                logger.debug("Auto-closed old resolved alert: {}", alert.getId());
            }
        }
    }

    private void sendAlertNotifications(Alert alert) {
        try {
            boolean telegramSent = false;
            boolean slackSent = false;

            // Send Telegram notification for high/critical alerts
            if (alert.getSeverity() == Alert.AlertSeverity.HIGH ||
                alert.getSeverity() == Alert.AlertSeverity.CRITICAL) {
                telegramSent = notificationService.sendTelegramAlert(alert);
            }

            // Send Slack notification for all alerts
            slackSent = notificationService.sendSlackAlert(alert);

            // Update notification status
            alert.setTelegramSent(telegramSent);
            alert.setSlackSent(slackSent);
            alert.setNotificationSent(telegramSent || slackSent);

            alertRepository.save(alert);

        } catch (Exception e) {
            logger.error("Error sending notifications for alert {}: {}", alert.getId(), e.getMessage());
        }
    }

    private Double calculateAverageResolutionTime() {
        // Calculate average time from creation to resolution for resolved alerts
        List<Alert> resolvedAlerts = alertRepository.findByStatusIn(List.of(Alert.AlertStatus.RESOLVED));

        if (resolvedAlerts.isEmpty()) {
            return 0.0;
        }

        double totalHours = resolvedAlerts.stream()
                .filter(alert -> alert.getResolvedAt() != null)
                .mapToDouble(alert -> {
                    long minutes = java.time.Duration.between(alert.getCreatedAt(), alert.getResolvedAt()).toMinutes();
                    return minutes / 60.0; // Convert to hours
                })
                .sum();

        return totalHours / resolvedAlerts.size();
    }
}