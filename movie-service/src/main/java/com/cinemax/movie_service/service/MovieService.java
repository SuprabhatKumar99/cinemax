package com.cinemax.movie_service.service;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cinemax.movie_service.dto.request.CreateMovieRequest;
import com.cinemax.movie_service.dto.request.UpdateMovieRequest;
import com.cinemax.movie_service.dto.response.MovieResponse;
import com.cinemax.movie_service.dto.response.PageResponse;
import com.cinemax.movie_service.entity.Movie;
import com.cinemax.movie_service.entity.MovieDocument;
import com.cinemax.movie_service.exception.ConflictException;
import com.cinemax.movie_service.exception.ResourceNotFoundException;
import com.cinemax.movie_service.repository.MovieRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class MovieService {

    private final MovieRepository   movieRepository;
    private final MovieSearchService searchService;
    // private final S3MediaService    s3Service;

    // ------------------------------------------------------------------ //
    //  Create
    // ------------------------------------------------------------------ //

    @Transactional
    public MovieResponse create(CreateMovieRequest req) {
        if (movieRepository.existsByTitleIgnoreCaseAndReleaseDate(
                req.title(), req.releaseDate())) {
            throw new ConflictException(
                "Movie '%s' with release date %s already exists"
                    .formatted(req.title(), req.releaseDate()));
        }

        Movie movie = Movie.builder()
            .title(req.title())
            .description(req.description())
            .durationMinutes(req.durationMinutes())
            .releaseDate(req.releaseDate())
            .language(req.language())
            .certificate(req.certificate())
            .genres(req.genres())
            .castMembers(req.castMembers() != null ? req.castMembers() : java.util.List.of())
            .languages(req.languages() != null ? req.languages() : java.util.List.of(req.language()))
            .posterUrl(req.posterUrl())
            .trailerUrl(req.trailerUrl())
            .imdbRating(
                req.imdbRating() != null
                ? BigDecimal.valueOf(req.imdbRating())
                : null
            )
            .status(req.status() != null ? req.status() : Movie.MovieStatus.COMING_SOON)
            .build();

        movie = movieRepository.save(movie);
        syncToElasticsearch(movie);
        log.info("Movie created: id={}, title={}", movie.getId(), movie.getTitle());
        return toResponse(movie);
    }

    // ------------------------------------------------------------------ //
    //  Read
    // ------------------------------------------------------------------ //

    @Cacheable(value = "movies", key = "#id")
    @Transactional(readOnly = true)
    public MovieResponse getById(UUID id) {
        return toResponse(findOrThrow(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<MovieResponse> getAll(Movie.MovieStatus status,
                                               int page, int size, String sortBy) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortBy).descending());
        Page<Movie> movies = (status != null)
            ? movieRepository.findByStatus(status, pageable)
            : movieRepository.findAll(pageable);

        return toPageResponse(movies.map(this::toResponse));
    }

    // ------------------------------------------------------------------ //
    //  Update
    // ------------------------------------------------------------------ //

    @Transactional
    @CacheEvict(value = "movies", key = "#id")
    public MovieResponse update(UUID id, UpdateMovieRequest req) {
        Movie movie = findOrThrow(id);

        if (req.title()           != null) movie.setTitle(req.title());
        if (req.description()     != null) movie.setDescription(req.description());
        if (req.durationMinutes() != null) movie.setDurationMinutes(req.durationMinutes());
        if (req.releaseDate()     != null) movie.setReleaseDate(req.releaseDate());
        if (req.certificate()     != null) movie.setCertificate(req.certificate());
        if (req.genres()          != null) movie.setGenres(req.genres());
        if (req.castMembers()     != null) movie.setCastMembers(req.castMembers());
        if (req.languages()       != null) movie.setLanguages(req.languages());
        if (req.posterUrl()       != null) movie.setPosterUrl(req.posterUrl());
        if (req.trailerUrl()      != null) movie.setTrailerUrl(req.trailerUrl()); 
        
        if (req.imdbRating()      != null) {
            movie.setImdbRating(
                req.imdbRating() != null
                ? BigDecimal.valueOf(req.imdbRating())
                : null
            );
        }
        
        if (req.status()          != null) movie.setStatus(req.status());

        movie = movieRepository.save(movie);
        syncToElasticsearch(movie);
        return toResponse(movie);
    }

    // ------------------------------------------------------------------ //
    //  Delete
    // ------------------------------------------------------------------ //

    @Transactional
    @CacheEvict(value = "movies", key = "#id")
    public void delete(UUID id) {
        Movie movie = findOrThrow(id);
        movieRepository.delete(movie);
        searchService.deleteFromIndex(id.toString());
        log.info("Movie deleted: id={}", id);
    }

    // ------------------------------------------------------------------ //
    //  Poster upload
    // ------------------------------------------------------------------ //

    // @Transactional
    // @CacheEvict(value = "movies", key = "#id")
    // public PosterUploadResponse uploadPoster(UUID id, MultipartFile file) {
    //     Movie movie = findOrThrow(id);
    //     String url = s3Service.uploadPoster(id, file);
    //     movie.setPosterUrl(url);
    //     movieRepository.save(movie);
    //     syncToElasticsearch(movie);
    //     return new PosterUploadResponse(url);
    // }

    // ------------------------------------------------------------------ //
    //  Helpers
    // ------------------------------------------------------------------ //

    private Movie findOrThrow(UUID id) {
        return movieRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Movie not found: " + id));
    }

    private void syncToElasticsearch(Movie movie) {
        MovieDocument doc = MovieDocument.builder()
            .id(movie.getId().toString())
            .title(movie.getTitle())
            .description(movie.getDescription())
            .genres(movie.getGenres())
            .languages(movie.getLanguages())
            .certificate(movie.getCertificate())
            .status(movie.getStatus().name())
            .releaseDate(movie.getReleaseDate())
            .imdbRating(
                movie.getImdbRating() != null
                ? movie.getImdbRating().doubleValue()
                : null
            )
            .posterUrl(movie.getPosterUrl())
            .durationMinutes(movie.getDurationMinutes())
            .castMembers(movie.getCastMembers() != null
                ? String.join(" ", movie.getCastMembers()) : "")
            .build();
        searchService.indexMovie(doc);
    }

    private MovieResponse toResponse(Movie m) {
        return new MovieResponse(
            m.getId(), m.getTitle(), m.getDescription(), m.getDurationMinutes(),
            m.getReleaseDate(), m.getLanguage(), m.getCertificate(),
            m.getGenres(), m.getCastMembers(), m.getLanguages(),
            m.getPosterUrl(), m.getTrailerUrl(), 

            m.getImdbRating() != null ? m.getImdbRating().doubleValue(): null, 
            
            m.getStatus()
        );
    }

    private <T> PageResponse<T> toPageResponse(Page<T> page) {
        return new PageResponse<>(
            page.getContent(), page.getNumber(), page.getSize(),
            page.getTotalElements(), page.getTotalPages(), page.isLast()
        );
    }
}




