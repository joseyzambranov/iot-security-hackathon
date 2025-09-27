package com.iotsecurity;

import com.iotsecurity.application.DeviceService;
import com.iotsecurity.dto.DeviceDto;
import com.iotsecurity.infrastructure.web.DeviceController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import java.util.Arrays;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DeviceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DeviceService deviceService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @WithMockUser(roles = "ADMIN")
    void testCreateDevice() throws Exception {
        DeviceDto deviceDto = new DeviceDto();
        deviceDto.setName("Test Device");
        deviceDto.setType("ACCESS_CONTROL");
        deviceDto.setLocation("Test Location");
        deviceDto.setStatus(com.iotsecurity.domain.Device.DeviceStatus.OFFLINE);

        DeviceDto savedDevice = new DeviceDto();
        savedDevice.setId(1L);
        savedDevice.setName("Test Device");
        savedDevice.setType("ACCESS_CONTROL");
        savedDevice.setLocation("Test Location");
        savedDevice.setStatus(com.iotsecurity.domain.Device.DeviceStatus.OFFLINE);

        when(deviceService.createDevice(any(DeviceDto.class))).thenReturn(savedDevice);

        mockMvc.perform(post("/api/devices")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(deviceDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Test Device"))
                .andExpect(jsonPath("$.type").value("ACCESS_CONTROL"))
                .andExpect(jsonPath("$.location").value("Test Location"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void testGetAllDevices() throws Exception {
        DeviceDto device1 = new DeviceDto();
        device1.setId(1L);
        device1.setName("Device 1");
        device1.setType("ACCESS_CONTROL");

        DeviceDto device2 = new DeviceDto();
        device2.setId(2L);
        device2.setName("Device 2");
        device2.setType("ACCESS_CONTROL");

        Page<DeviceDto> devicePage = new PageImpl<>(Arrays.asList(device1, device2));
        when(deviceService.getAllDevices(any(), any(), any(), any(), any())).thenReturn(devicePage);

        mockMvc.perform(get("/api/devices"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].name").value("Device 1"))
                .andExpect(jsonPath("$.content[1].name").value("Device 2"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void testGetDeviceById() throws Exception {
        Long deviceId = 1L;
        DeviceDto device = new DeviceDto();
        device.setId(deviceId);
        device.setName("Test Device");
        device.setType("ACCESS_CONTROL");

        when(deviceService.getDeviceById(deviceId)).thenReturn(device);

        mockMvc.perform(get("/api/devices/{id}", deviceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Test Device"))
                .andExpect(jsonPath("$.type").value("ACCESS_CONTROL"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void testGetDeviceByIdNotFound() throws Exception {
        Long deviceId = 999L;
        when(deviceService.getDeviceById(deviceId)).thenThrow(new RuntimeException("Device not found"));

        mockMvc.perform(get("/api/devices/{id}", deviceId))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void testDeleteDevice() throws Exception {
        Long deviceId = 1L;
        // deleteDevice returns void, so we use doNothing()

        mockMvc.perform(delete("/api/devices/{id}", deviceId)
                .with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void testDeleteDeviceNotFound() throws Exception {
        Long deviceId = 999L;
        // Simulate device not found by throwing exception on delete
        doThrow(new RuntimeException("Device not found")).when(deviceService).deleteDevice(deviceId);

        mockMvc.perform(delete("/api/devices/{id}", deviceId)
                .with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    void testUnauthorizedAccess() throws Exception {
        mockMvc.perform(get("/api/devices"))
                .andExpect(status().isForbidden());
    }
}