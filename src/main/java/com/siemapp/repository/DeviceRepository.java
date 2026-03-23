package com.siemapp.repository;

import com.siemapp.model.Device;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DeviceRepository extends JpaRepository<Device, Long> {
	List<Device> findTop5By();
	Optional<Device> findByName(String name);
}