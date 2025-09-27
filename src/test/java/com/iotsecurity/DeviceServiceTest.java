package com.iotsecurity;

import com.iotsecurity.application.DeviceService;
import com.iotsecurity.domain.Device;
import com.iotsecurity.domain.Device.DeviceStatus;
import com.iotsecurity.dto.DeviceDto;
import com.iotsecurity.infrastructure.persistence.DeviceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.List;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("test")
class DeviceServiceTest {

    @Mock
    private DeviceRepository deviceRepository;

    private DeviceService deviceService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        deviceService = new DeviceService(deviceRepository);
    }

    @Test
    void testCreateDevice() {
        DeviceDto deviceDto = new DeviceDto();
        deviceDto.setName("Test Device");
        deviceDto.setType("ACCESS_CONTROL");
        deviceDto.setLocation("Test Location");

        Device savedDevice = new Device();
        savedDevice.setId(1L);
        savedDevice.setName("Test Device");
        savedDevice.setType("ACCESS_CONTROL");
        savedDevice.setLocation("Test Location");
        savedDevice.setStatus(DeviceStatus.OFFLINE);

        when(deviceRepository.save(any(Device.class))).thenReturn(savedDevice);

        DeviceDto result = deviceService.createDevice(deviceDto);

        assertNotNull(result);
        assertEquals("Test Device", result.getName());
        assertEquals("ACCESS_CONTROL", result.getType());
        assertEquals("Test Location", result.getLocation());
        verify(deviceRepository, times(1)).save(any(Device.class));
    }

    @Test
    void testGetDeviceById() {
        Long deviceId = 1L;
        Device device = new Device();
        device.setId(deviceId);
        device.setName("Test Device");
        device.setType("ACCESS_CONTROL");

        when(deviceRepository.findById(deviceId)).thenReturn(Optional.of(device));

        DeviceDto result = deviceService.getDeviceById(deviceId);

        assertNotNull(result);
        assertEquals("Test Device", result.getName());
        assertEquals("ACCESS_CONTROL", result.getType());
    }

    @Test
    void testGetDeviceByIdNotFound() {
        Long deviceId = 999L;
        when(deviceRepository.findById(deviceId)).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> {
            deviceService.getDeviceById(deviceId);
        });
    }

    @Test
    void testGetAllDevices() {
        Device device1 = new Device();
        device1.setId(1L);
        device1.setName("Device 1");
        device1.setType("ACCESS_CONTROL");

        Device device2 = new Device();
        device2.setId(2L);
        device2.setName("Device 2");
        device2.setType("ACCESS_CONTROL");

        List<Device> deviceList = Arrays.asList(device1, device2);
        Page<Device> devicePage = new PageImpl<>(deviceList);
        Pageable pageable = PageRequest.of(0, 10);

        when(deviceRepository.findAll(pageable)).thenReturn(devicePage);

        Page<DeviceDto> result = deviceService.getAllDevices(pageable, null, null, null, null);

        assertEquals(2, result.getContent().size());
        assertEquals("Device 1", result.getContent().get(0).getName());
        assertEquals("Device 2", result.getContent().get(1).getName());
    }

    @Test
    void testDeleteDevice() {
        Long deviceId = 1L;
        Device device = new Device();
        device.setId(deviceId);

        when(deviceRepository.findById(deviceId)).thenReturn(Optional.of(device));

        assertDoesNotThrow(() -> {
            deviceService.deleteDevice(deviceId);
        });

        verify(deviceRepository, times(1)).delete(device);
    }

    @Test
    void testDeleteDeviceNotFound() {
        Long deviceId = 999L;
        when(deviceRepository.findById(deviceId)).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> {
            deviceService.deleteDevice(deviceId);
        });

        verify(deviceRepository, never()).delete(any(Device.class));
    }
}