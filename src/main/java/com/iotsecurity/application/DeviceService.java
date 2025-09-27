package com.iotsecurity.application;

import com.iotsecurity.domain.Device;
import com.iotsecurity.dto.DeviceDto;
import com.iotsecurity.infrastructure.persistence.DeviceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class DeviceService {

    private static final Logger logger = LoggerFactory.getLogger(DeviceService.class);

    private final DeviceRepository deviceRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    @Autowired
    public DeviceService(DeviceRepository deviceRepository) {
        this.deviceRepository = deviceRepository;
    }

    @Transactional(readOnly = true)
    public Page<DeviceDto> getAllDevices(
            Pageable pageable,
            Device.DeviceStatus status,
            String type,
            String location,
            Boolean whitelisted
    ) {
        Page<Device> devices;

        // Simplified filtering - using repository methods where available
        if (status != null) {
            devices = deviceRepository.findByStatus(status, pageable);
        } else if (type != null) {
            devices = deviceRepository.findByType(type, pageable);
        } else if (location != null) {
            devices = deviceRepository.findByLocation(location, pageable);
        } else if (whitelisted != null) {
            devices = deviceRepository.findByIsWhitelisted(whitelisted, pageable);
        } else {
            devices = deviceRepository.findAll(pageable);
        }

        return devices.map(DeviceDto::new);
    }

    @Transactional(readOnly = true)
    public DeviceDto getDeviceById(Long deviceId) {
        Device device = deviceRepository.findById(deviceId)
                .orElseThrow(() -> new RuntimeException("Device not found: " + deviceId));

        return new DeviceDto(device);
    }

    public DeviceDto createDevice(DeviceDto deviceDto) {
        // Check if device name already exists
        if (deviceRepository.existsByName(deviceDto.getName())) {
            throw new IllegalArgumentException("Device name already exists: " + deviceDto.getName());
        }

        // Generate unique API key
        String apiKey = generateUniqueApiKey();

        Device device = new Device();
        device.setName(deviceDto.getName());
        device.setType(deviceDto.getType());
        device.setApiKey(apiKey);
        device.setLocation(deviceDto.getLocation());
        device.setStatus(Device.DeviceStatus.OFFLINE);
        device.setFirmwareVersion(deviceDto.getFirmwareVersion());
        device.setIsWhitelisted(deviceDto.getIsWhitelisted() != null ? deviceDto.getIsWhitelisted() : true);

        Device savedDevice = deviceRepository.save(device);

        logger.info("New device created: {} (ID: {}) with API key generated",
                savedDevice.getName(), savedDevice.getId());

        return new DeviceDto(savedDevice, true); // Include API key in response for creation
    }

    public DeviceDto updateDevice(Long deviceId, DeviceDto deviceDto) {
        Device device = deviceRepository.findById(deviceId)
                .orElseThrow(() -> new RuntimeException("Device not found: " + deviceId));

        // Check if new name conflicts with existing device
        if (!device.getName().equals(deviceDto.getName()) &&
            deviceRepository.existsByName(deviceDto.getName())) {
            throw new IllegalArgumentException("Device name already exists: " + deviceDto.getName());
        }

        device.setName(deviceDto.getName());
        device.setType(deviceDto.getType());
        device.setLocation(deviceDto.getLocation());
        device.setFirmwareVersion(deviceDto.getFirmwareVersion());

        if (deviceDto.getStatus() != null) {
            device.setStatus(deviceDto.getStatus());
        }

        if (deviceDto.getIsWhitelisted() != null) {
            device.setIsWhitelisted(deviceDto.getIsWhitelisted());
        }

        Device updatedDevice = deviceRepository.save(device);

        logger.info("Device updated: {} (ID: {})", updatedDevice.getName(), deviceId);

        return new DeviceDto(updatedDevice);
    }

    public void deleteDevice(Long deviceId) {
        Device device = deviceRepository.findById(deviceId)
                .orElseThrow(() -> new RuntimeException("Device not found: " + deviceId));

        deviceRepository.delete(device);

        logger.info("Device deleted: {} (ID: {})", device.getName(), deviceId);
    }

    public DeviceDto updateWhitelistStatus(Long deviceId, Boolean whitelisted) {
        Device device = deviceRepository.findById(deviceId)
                .orElseThrow(() -> new RuntimeException("Device not found: " + deviceId));

        device.setIsWhitelisted(whitelisted);

        // If removing from whitelist, set status to unauthorized
        if (!whitelisted) {
            device.setStatus(Device.DeviceStatus.UNAUTHORIZED);
        }

        Device updatedDevice = deviceRepository.save(device);

        logger.info("Device {} whitelist status updated to: {}", deviceId, whitelisted);

        return new DeviceDto(updatedDevice);
    }

    public String regenerateApiKey(Long deviceId) {
        Device device = deviceRepository.findById(deviceId)
                .orElseThrow(() -> new RuntimeException("Device not found: " + deviceId));

        String newApiKey = generateUniqueApiKey();
        device.setApiKey(newApiKey);

        deviceRepository.save(device);

        logger.info("API key regenerated for device: {} (ID: {})", device.getName(), deviceId);

        return newApiKey;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getDeviceStatistics() {
        Map<String, Object> statistics = new HashMap<>();

        long totalDevices = deviceRepository.count();
        long onlineDevices = deviceRepository.countByStatus(Device.DeviceStatus.ONLINE);
        long offlineDevices = deviceRepository.countByStatus(Device.DeviceStatus.OFFLINE);
        long unauthorizedDevices = deviceRepository.countByStatus(Device.DeviceStatus.UNAUTHORIZED);
        long whitelistedDevices = deviceRepository.countWhitelistedDevices();

        statistics.put("totalDevices", totalDevices);
        statistics.put("onlineDevices", onlineDevices);
        statistics.put("offlineDevices", offlineDevices);
        statistics.put("unauthorizedDevices", unauthorizedDevices);
        statistics.put("whitelistedDevices", whitelistedDevices);
        statistics.put("nonWhitelistedDevices", totalDevices - whitelistedDevices);

        // Calculate percentages
        if (totalDevices > 0) {
            statistics.put("onlinePercentage", (double) onlineDevices / totalDevices * 100);
            statistics.put("whitelistedPercentage", (double) whitelistedDevices / totalDevices * 100);
        } else {
            statistics.put("onlinePercentage", 0.0);
            statistics.put("whitelistedPercentage", 0.0);
        }

        // Get device types distribution
        List<String> deviceTypes = deviceRepository.findDistinctDeviceTypes();
        Map<String, Long> typeDistribution = new HashMap<>();
        for (String type : deviceTypes) {
            long count = deviceRepository.findByType(type).size();
            typeDistribution.put(type, count);
        }
        statistics.put("deviceTypeDistribution", typeDistribution);

        // Get locations distribution
        List<String> locations = deviceRepository.findDistinctLocations();
        Map<String, Long> locationDistribution = new HashMap<>();
        for (String location : locations) {
            long count = deviceRepository.findByLocation(location).size();
            locationDistribution.put(location, count);
        }
        statistics.put("locationDistribution", locationDistribution);

        // Devices not seen recently (offline for more than 1 hour)
        LocalDateTime oneHourAgo = LocalDateTime.now().minusHours(1);
        List<Device> staleDevices = deviceRepository.findDevicesNotSeenSince(oneHourAgo);
        statistics.put("staleDevices", staleDevices.size());

        return statistics;
    }

    @Transactional(readOnly = true)
    public List<String> getDeviceTypes() {
        return deviceRepository.findDistinctDeviceTypes();
    }

    public void markDevicesOffline() {
        LocalDateTime threshold = LocalDateTime.now().minusMinutes(5); // 5 minutes without heartbeat
        List<Device> staleDevices = deviceRepository.findDevicesNotSeenSince(threshold);

        for (Device device : staleDevices) {
            if (device.getStatus() == Device.DeviceStatus.ONLINE) {
                device.setStatus(Device.DeviceStatus.OFFLINE);
                deviceRepository.save(device);
                logger.info("Device {} marked as offline (no heartbeat for 5+ minutes)", device.getName());
            }
        }
    }

    private String generateUniqueApiKey() {
        String apiKey;
        do {
            apiKey = generateRandomApiKey();
        } while (deviceRepository.existsByApiKey(apiKey));

        return apiKey;
    }

    private String generateRandomApiKey() {
        // Generate 64-character hexadecimal API key (256 bits)
        StringBuilder apiKey = new StringBuilder();
        String hexChars = "0123456789ABCDEF";

        for (int i = 0; i < 64; i++) {
            apiKey.append(hexChars.charAt(secureRandom.nextInt(hexChars.length())));
        }

        return apiKey.toString();
    }
}