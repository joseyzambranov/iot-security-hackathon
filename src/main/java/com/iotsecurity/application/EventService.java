package com.iotsecurity.application;

import com.iotsecurity.domain.AccessEvent;
import com.iotsecurity.domain.Alert;
import com.iotsecurity.domain.Device;
import com.iotsecurity.dto.AccessEventDto;
import com.iotsecurity.infrastructure.persistence.AccessEventRepository;
import com.iotsecurity.infrastructure.persistence.DeviceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Service
@Transactional
public class EventService {

    private static final Logger logger = LoggerFactory.getLogger(EventService.class);

    private final AccessEventRepository accessEventRepository;
    private final DeviceRepository deviceRepository;
    private final AlertService alertService;
    private final AnomalyDetectionService anomalyDetectionService;

    @Autowired
    public EventService(
            AccessEventRepository accessEventRepository,
            DeviceRepository deviceRepository,
            AlertService alertService,
            AnomalyDetectionService anomalyDetectionService
    ) {
        this.accessEventRepository = accessEventRepository;
        this.deviceRepository = deviceRepository;
        this.alertService = alertService;
        this.anomalyDetectionService = anomalyDetectionService;
    }

    public AccessEventDto processAccessEvent(AccessEventDto eventDto, Device device, String clientIp) {
        long startTime = System.currentTimeMillis();

        try {
            // Create access event
            AccessEvent event = new AccessEvent();
            event.setDevice(device);
            event.setEventType(eventDto.getEventType());
            event.setEventData(eventDto.getEventData());
            event.setAccessResult(eventDto.getAccessResult());
            event.setIpAddress(clientIp);
            event.setUserAgent(eventDto.getUserAgent());

            // Perform anomaly detection
            boolean anomalyDetected = anomalyDetectionService.detectAnomaly(event, device);
            event.setAnomalyDetected(anomalyDetected);

            // Calculate risk score
            double riskScore = calculateRiskScore(event, device);
            event.setRiskScore(riskScore);

            // Set processing time
            long processingTime = System.currentTimeMillis() - startTime;
            event.setProcessingTimeMs(processingTime);

            // Save event
            AccessEvent savedEvent = accessEventRepository.save(event);

            // Generate alerts if necessary
            generateAlertsIfNeeded(savedEvent);

            logger.debug("Access event processed for device: {} with result: {}",
                    device.getName(), event.getAccessResult());

            return new AccessEventDto(savedEvent);

        } catch (Exception e) {
            logger.error("Error processing access event for device {}: {}", device.getName(), e.getMessage());
            throw new RuntimeException("Failed to process access event", e);
        }
    }

    public Map<String, Object> processHeartbeat(Device device, Map<String, Object> metadata) {
        try {
            // Create heartbeat event
            AccessEvent heartbeat = new AccessEvent();
            heartbeat.setDevice(device);
            heartbeat.setEventType(AccessEvent.EventType.HEARTBEAT);
            heartbeat.setEventData(metadata != null ? metadata.toString() : "{}");
            heartbeat.setAccessResult(AccessEvent.AccessResult.GRANTED);
            heartbeat.setAnomalyDetected(false);
            heartbeat.setRiskScore(0.0);

            // Update device status
            device.setLastSeen(LocalDateTime.now());
            if (device.getStatus() == Device.DeviceStatus.OFFLINE) {
                device.setStatus(Device.DeviceStatus.ONLINE);
                logger.info("Device {} came back online", device.getName());
            }

            deviceRepository.save(device);
            accessEventRepository.save(heartbeat);

            Map<String, Object> response = new HashMap<>();
            response.put("status", "ok");
            response.put("timestamp", LocalDateTime.now());
            response.put("deviceStatus", device.getStatus());

            return response;

        } catch (Exception e) {
            logger.error("Error processing heartbeat for device {}: {}", device.getName(), e.getMessage());
            throw new RuntimeException("Failed to process heartbeat", e);
        }
    }

    @Transactional(readOnly = true)
    public Page<AccessEventDto> getAccessEvents(
            Pageable pageable,
            Long deviceId,
            AccessEvent.EventType eventType,
            AccessEvent.AccessResult accessResult,
            Boolean anomaliesOnly
    ) {
        Page<AccessEvent> events;

        if (anomaliesOnly != null && anomaliesOnly) {
            events = accessEventRepository.findByAnomalyDetected(true, pageable);
        } else if (deviceId != null && eventType != null) {
            Optional<Device> device = deviceRepository.findById(deviceId);
            if (device.isPresent()) {
                events = accessEventRepository.findByDeviceAndEventType(device.get(), eventType, pageable);
            } else {
                throw new RuntimeException("Device not found: " + deviceId);
            }
        } else if (deviceId != null) {
            events = accessEventRepository.findByDeviceId(deviceId, pageable);
        } else if (eventType != null) {
            events = accessEventRepository.findByEventType(eventType, pageable);
        } else if (accessResult != null) {
            events = accessEventRepository.findByAccessResult(accessResult, pageable);
        } else {
            events = accessEventRepository.findAll(pageable);
        }

        return events.map(AccessEventDto::new);
    }

    @Transactional(readOnly = true)
    public AccessEventDto getAccessEventById(Long eventId) {
        AccessEvent event = accessEventRepository.findById(eventId)
                .orElseThrow(() -> new RuntimeException("Access event not found: " + eventId));

        return new AccessEventDto(event);
    }

    private double calculateRiskScore(AccessEvent event, Device device) {
        double riskScore = 0.0;

        // Base risk by access result
        switch (event.getAccessResult()) {
            case DENIED -> riskScore += 0.5;
            case ERROR -> riskScore += 0.3;
            case TIMEOUT -> riskScore += 0.4;
            case GRANTED -> riskScore += 0.1;
        }

        // Additional risk factors
        if (!device.getIsWhitelisted()) {
            riskScore += 0.3;
        }

        if (device.getStatus() == Device.DeviceStatus.UNAUTHORIZED) {
            riskScore += 0.4;
        }

        // Time-based risk (events outside business hours are riskier)
        LocalDateTime now = LocalDateTime.now();
        int hour = now.getHour();
        if (hour < 6 || hour > 22) {
            riskScore += 0.2;
        }

        // Cap at 1.0
        return Math.min(riskScore, 1.0);
    }

    private void generateAlertsIfNeeded(AccessEvent event) {
        try {
            // Generate alert for denied access
            if (event.getAccessResult() == AccessEvent.AccessResult.DENIED) {
                Alert alert = new Alert(
                        "Unauthorized Access Attempt",
                        String.format("Device %s attempted unauthorized access", event.getDevice().getName()),
                        Alert.AlertSeverity.HIGH,
                        Alert.AlertType.UNAUTHORIZED_ACCESS,
                        event
                );
                alert.setRiskScore(event.getRiskScore());
                alertService.createAlertFromEvent(alert);
            }

            // Generate alert for anomalies
            if (event.getAnomalyDetected()) {
                Alert alert = new Alert(
                        "Anomaly Detected",
                        String.format("Suspicious activity detected from device %s", event.getDevice().getName()),
                        event.getRiskScore() > 0.7 ? Alert.AlertSeverity.HIGH : Alert.AlertSeverity.MEDIUM,
                        Alert.AlertType.ANOMALY_DETECTED,
                        event
                );
                alert.setRiskScore(event.getRiskScore());
                alertService.createAlertFromEvent(alert);
            }

            // Generate alert for high risk events
            if (event.getRiskScore() > 0.8) {
                Alert alert = new Alert(
                        "High Risk Activity",
                        String.format("High risk activity detected from device %s (Risk: %.2f)",
                                event.getDevice().getName(), event.getRiskScore()),
                        Alert.AlertSeverity.CRITICAL,
                        Alert.AlertType.SUSPICIOUS_ACTIVITY,
                        event
                );
                alert.setRiskScore(event.getRiskScore());
                alertService.createAlertFromEvent(alert);
            }

        } catch (Exception e) {
            logger.error("Error generating alerts for event {}: {}", event.getId(), e.getMessage());
        }
    }
}