package com.cinemax.movie_service.repository;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.cinemax.movie_service.entity.Movie;

// ─── JPA repositories ───────────────────────────────────────────────────────

public interface MovieRepository extends JpaRepository<Movie, UUID> {

    Page<Movie> findByStatus(Movie.MovieStatus status, Pageable pageable);

    boolean existsByTitleIgnoreCaseAndReleaseDate(String title, java.time.LocalDate date);
}





