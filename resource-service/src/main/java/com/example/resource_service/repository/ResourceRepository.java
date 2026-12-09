package com.example.resource_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.resource_service.entity.Resource;

public interface ResourceRepository extends JpaRepository<Resource, Long> {
}
