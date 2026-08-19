package com.cinemax.movie_service.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.cinemax.movie_service.entity.Theater;

public interface TheaterRepository extends JpaRepository<Theater, UUID> {

    List<Theater> findByCityIgnoreCaseAndActiveTrue(String city);

    Page<Theater> findByOwnerId(UUID ownerId, Pageable pageable);

    Optional<Theater> findByIdAndOwnerId(UUID id, UUID ownerId);
}