package com.cinemax.auth_service.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.time.Instant;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cinemax.auth_service.entity.User;
import com.cinemax.auth_service.entity.enums.AuthProvider;
import com.cinemax.auth_service.entity.enums.Role;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    Optional<User> findByProviderAndProviderId(AuthProvider provider, String providerId);
    
    List<User> findAllByRoleOrderByCreatedAtDesc(Role role);

    List<User> findByCreatedAtBetween(Instant from, Instant to);
}
