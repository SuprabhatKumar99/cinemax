package com.cinemax.movie_service.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cinemax.movie_service.entity.Screen;

public interface ScreenRepository extends JpaRepository<Screen, UUID> {

    List<Screen> findByTheaterIdAndActiveTrue(UUID theaterId);

    Optional<Screen> findByIdAndTheaterId(UUID id, UUID theaterId);
}