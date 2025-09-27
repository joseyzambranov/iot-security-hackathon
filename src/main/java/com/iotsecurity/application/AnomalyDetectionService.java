package com.iotsecurity.application;

import com.iotsecurity.domain.AccessEvent;
import com.iotsecurity.domain.Device;
import com.iotsecurity.infrastructure.persistence.AccessEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AnomalyDetectionService {

    private static final Logger logger = LoggerFactory.getLogger(AnomalyDetectionService.class);

    private final AccessEventRepository accessEventRepository;

    // Thresholds for anomaly detection
    private static final int MAX_FAILED_ATTEMPTS_PER_HOUR = 5;
    private static final int MAX_EVENTS_PER_MINUTE = 10;
    private static final double SUSPICIOUS_TIME_THRESHOLD = 0.3; // 30% outside normal hours

    @Autowired
    public AnomalyDetectionService(AccessEventRepository accessEventRepository) {
        this.accessEventRepository = accessEventRepository;
    }

    public boolean detectAnomaly(AccessEvent event, Device device) {
        try {
            boolean anomalyDetected = false;

            // 1. Check for excessive failed attempts
            if (hasExcessiveFailedAttempts(device)) {
                logger.warn("Excessive failed attempts detected for device: {}", device.getName());
                anomalyDetected = true;
            }

            // 2. Check for high frequency events
            if (hasHighFrequencyEvents(device)) {
                logger.warn("High frequency events detected for device: {}", device.getName());
                anomalyDetected = true;
            }

            // 3. Check for unusual time patterns
            if (isUnusualTime(event)) {
                logger.warn("Unusual time pattern detected for device: {}", device.getName());
                anomalyDetected = true;
            }

            // 4. Check for non-whitelisted device activity
            if (!device.getIsWhitelisted()) {
                logger.warn("Non-whitelisted device activity: {}", device.getName());
                anomalyDetected = true;
            }

            // 5. Check for unauthorized device status
            if (device.getStatus() == Device.DeviceStatus.UNAUTHORIZED) {
                logger.warn("Unauthorized device attempting access: {}", device.getName());
                anomalyDetected = true;
            }

            return anomalyDetected;

        } catch (Exception e) {
            logger.error("Error during anomaly detection for device {}: {}", device.getName(), e.getMessage());
            return false;
        }
    }

    private boolean hasExcessiveFailedAttempts(Device device) {
        LocalDateTime oneHourAgo = LocalDateTime.now().minusHours(1);

        List<AccessEvent> recentEvents = accessEventRepository
                .findRecentEventsByDevice(device.getId(), oneHourAgo);

        long failedAttempts = recentEvents.stream()
                .filter(event -> event.getAccessResult() == AccessEvent.AccessResult.DENIED)
                .count();

        return failedAttempts > MAX_FAILED_ATTEMPTS_PER_HOUR;
    }

    private boolean hasHighFrequencyEvents(Device device) {
        LocalDateTime oneMinuteAgo = LocalDateTime.now().minusMinutes(1);

        List<AccessEvent> recentEvents = accessEventRepository
                .findRecentEventsByDevice(device.getId(), oneMinuteAgo);

        return recentEvents.size() > MAX_EVENTS_PER_MINUTE;
    }

    private boolean isUnusualTime(AccessEvent event) {
        LocalDateTime timestamp = event.getTimestamp() != null ? event.getTimestamp() : LocalDateTime.now();
        int hour = timestamp.getHour();

        // Consider hours outside 6 AM - 10 PM as unusual
        return hour < 6 || hour > 22;
    }

    public double calculateAnomalyScore(Device device) {
        try {
            double score = 0.0;
            LocalDateTime twentyFourHoursAgo = LocalDateTime.now().minusHours(24);

            List<AccessEvent> recentEvents = accessEventRepository
                    .findRecentEventsByDevice(device.getId(), twentyFourHoursAgo);

            if (recentEvents.isEmpty()) {
                return 0.0;
            }

            // Calculate failure rate
            long totalEvents = recentEvents.size();
            long failedEvents = recentEvents.stream()
                    .filter(event -> event.getAccessResult() == AccessEvent.AccessResult.DENIED)
                    .count();

            double failureRate = (double) failedEvents / totalEvents;
            score += failureRate * 0.4; // 40% weight for failure rate

            // Calculate unusual time activity
            long unusualTimeEvents = recentEvents.stream()
                    .filter(this::isUnusualTime)
                    .count();

            double unusualTimeRate = (double) unusualTimeEvents / totalEvents;
            score += unusualTimeRate * 0.3; // 30% weight for unusual time

            // Check device status factors
            if (!device.getIsWhitelisted()) {
                score += 0.2; // 20% penalty for non-whitelisted
            }

            if (device.getStatus() == Device.DeviceStatus.UNAUTHORIZED) {
                score += 0.1; // 10% penalty for unauthorized status
            }

            return Math.min(score, 1.0); // Cap at 1.0

        } catch (Exception e) {
            logger.error("Error calculating anomaly score for device {}: {}", device.getName(), e.getMessage());
            return 0.0;
        }
    }

    public boolean isDeviceBehaviorSuspicious(Device device) {
        double anomalyScore = calculateAnomalyScore(device);
        return anomalyScore > 0.6; // Threshold for suspicious behavior
    }

    public String generateAnomalyReport(Device device) {
        try {
            StringBuilder report = new StringBuilder();
            report.append("Anomaly Analysis Report for Device: ").append(device.getName()).append("\n");
            report.append("Device ID: ").append(device.getId()).append("\n");
            report.append("Analysis Time: ").append(LocalDateTime.now()).append("\n\n");

            double anomalyScore = calculateAnomalyScore(device);
            report.append("Overall Anomaly Score: ").append(String.format("%.2f", anomalyScore)).append("\n");

            LocalDateTime twentyFourHoursAgo = LocalDateTime.now().minusHours(24);
            List<AccessEvent> recentEvents = accessEventRepository
                    .findRecentEventsByDevice(device.getId(), twentyFourHoursAgo);

            report.append("Total Events (24h): ").append(recentEvents.size()).append("\n");

            long failedEvents = recentEvents.stream()
                    .filter(event -> event.getAccessResult() == AccessEvent.AccessResult.DENIED)
                    .count();
            report.append("Failed Attempts (24h): ").append(failedEvents).append("\n");

            long unusualTimeEvents = recentEvents.stream()
                    .filter(this::isUnusualTime)
                    .count();
            report.append("Unusual Time Events (24h): ").append(unusualTimeEvents).append("\n");

            report.append("Device Whitelisted: ").append(device.getIsWhitelisted()).append("\n");
            report.append("Device Status: ").append(device.getStatus()).append("\n");

            if (anomalyScore > 0.6) {
                report.append("\n⚠️  SUSPICIOUS BEHAVIOR DETECTED\n");
                report.append("Recommended Actions:\n");
                report.append("- Review device access patterns\n");
                report.append("- Verify device legitimacy\n");
                report.append("- Consider temporary access restriction\n");
            }

            return report.toString();

        } catch (Exception e) {
            logger.error("Error generating anomaly report for device {}: {}", device.getName(), e.getMessage());
            return "Error generating anomaly report: " + e.getMessage();
        }
    }
}