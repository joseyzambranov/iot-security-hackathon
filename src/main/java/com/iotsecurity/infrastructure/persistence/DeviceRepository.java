package com.iotsecurity.infrastructure.persistence;

import com.iotsecurity.domain.Device;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface DeviceRepository extends JpaRepository<Device, Long> {

    Optional<Device> findByApiKey(String apiKey);

    Optional<Device> findByName(String name);

    List<Device> findByStatus(Device.DeviceStatus status);
    Page<Device> findByStatus(Device.DeviceStatus status, Pageable pageable);

    List<Device> findByIsWhitelisted(Boolean isWhitelisted);
    Page<Device> findByIsWhitelisted(Boolean isWhitelisted, Pageable pageable);

    List<Device> findByType(String type);
    Page<Device> findByType(String type, Pageable pageable);

    List<Device> findByLocation(String location);
    Page<Device> findByLocation(String location, Pageable pageable);

    @Query("SELECT d FROM Device d WHERE d.lastSeen < :threshold")
    List<Device> findDevicesNotSeenSince(@Param("threshold") LocalDateTime threshold);

    @Query("SELECT d FROM Device d WHERE d.isWhitelisted = true AND d.status = :status")
    List<Device> findWhitelistedDevicesByStatus(@Param("status") Device.DeviceStatus status);

    @Query("SELECT COUNT(d) FROM Device d WHERE d.status = :status")
    long countByStatus(@Param("status") Device.DeviceStatus status);

    @Query("SELECT COUNT(d) FROM Device d WHERE d.isWhitelisted = true")
    long countWhitelistedDevices();

    @Query("SELECT DISTINCT d.type FROM Device d")
    List<String> findDistinctDeviceTypes();

    @Query("SELECT DISTINCT d.location FROM Device d")
    List<String> findDistinctLocations();

    @Query("SELECT d FROM Device d WHERE d.firmwareVersion IS NULL OR d.firmwareVersion = ''")
    List<Device> findDevicesWithoutFirmwareVersion();

    @Query("SELECT d FROM Device d WHERE d.lastSeen BETWEEN :startDate AND :endDate")
    List<Device> findDevicesSeenBetween(@Param("startDate") LocalDateTime startDate,
                                       @Param("endDate") LocalDateTime endDate);

    boolean existsByApiKey(String apiKey);

    boolean existsByName(String name);
}