package com.siemapp.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.siemapp.model.UserEntity;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<UserEntity, Long> {
    Optional<UserEntity> findByUsername(String username);
    
    @Query("SELECT u FROM UserEntity u WHERE u.roles LIKE %:role%")
    List<UserEntity> findByRolesContaining(String role);
}