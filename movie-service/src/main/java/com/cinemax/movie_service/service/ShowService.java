package com.cinemax.movie_service.service;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cinemax.movie_service.dto.request.CreateShowRequest;
import com.cinemax.movie_service.dto.response.ShowResponse;
import com.cinemax.movie_service.entity.Movie;
import com.cinemax.movie_service.entity.Screen;
import com.cinemax.movie_service.entity.Show;
import com.cinemax.movie_service.entity.Theater;
import com.cinemax.movie_service.exception.ConflictException;
import com.cinemax.movie_service.exception.ResourceNotFoundException;
import com.cinemax.movie_service.repository.MovieRepository;
import com.cinemax.movie_service.repository.ScreenRepository;
import com.cinemax.movie_service.repository.ShowRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class ShowService {

    private final ShowRepository   showRepository;
    private final MovieRepository  movieRepository;
    private final ScreenRepository screenRepository;

    // Buffer between consecutive shows on the same screen (cleaning / ads time)
    private static final int SCREEN_BUFFER_MINUTES = 30;

    // ------------------------------------------------------------------ //
    //  Create Show
    // ------------------------------------------------------------------ //

    @Transactional
    public ShowResponse create(CreateShowRequest req) {
        Movie  movie  = movieRepository.findById(req.movieId())
            .orElseThrow(() -> new ResourceNotFoundException("Movie not found: " + req.movieId()));
        Screen screen = screenRepository.findById(req.screenId())
            .orElseThrow(() -> new ResourceNotFoundException("Screen not found: " + req.screenId()));

        LocalDateTime start = req.startTime();
        LocalDateTime end   = start.plusMinutes(movie.getDurationMinutes() + SCREEN_BUFFER_MINUTES);

        // Conflict check — no two shows can overlap on the same screen
        List<Show> conflicts = showRepository.findConflictingShows(req.screenId(), start, end);
        if (!conflicts.isEmpty()) {
            throw new ConflictException(
                "Screen '%s' is already booked from %s to %s"
                    .formatted(screen.getName(), start, end));
        }

        Show show = Show.builder()
            .movie(movie)
            .screen(screen)
            .startTime(start)
            .endTime(end)
            .language(req.language())
            .subtitleLanguage(req.subtitleLanguage())
            .pricing(req.pricing())
            .availableSeats(screen.getTotalSeats())
            .status(Show.ShowStatus.SCHEDULED)
            .build();

        show = showRepository.save(show);
        log.info("Show created: id={}, movie={}, screen={}", show.getId(),
                 movie.getTitle(), screen.getName());
        return toResponse(show);
    }

    // ------------------------------------------------------------------ //
    //  Query: shows for a movie in a city
    // ------------------------------------------------------------------ //

    @Cacheable(value = "shows-by-movie-city", key = "#movieId + '-' + #city")
    @Transactional(readOnly = true)
    public List<ShowResponse> getAvailableShows(UUID movieId, String city) {
        return showRepository
            .findAvailableShowsForMovieInCity(movieId, city, LocalDateTime.now())
            .stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<String> getAvailableCities(UUID movieId) {
        return showRepository.findAvailableCitiesForMovie(movieId, LocalDateTime.now());
    }

    // ------------------------------------------------------------------ //
    //  Query: shows for a theater
    // ------------------------------------------------------------------ //

    @Transactional(readOnly = true)
    public List<ShowResponse> getShowsForTheater(UUID theaterId) {
        return showRepository
            .findByScreenTheaterId(theaterId,
                org.springframework.data.domain.Pageable.unpaged())
            .stream()
            .map(this::toResponse)
            .toList();
    }

    // ------------------------------------------------------------------ //
    //  Get single show (used by booking service)
    // ------------------------------------------------------------------ //

    @Cacheable(value = "show", key = "#id")
    @Transactional(readOnly = true)
    public ShowResponse getById(UUID id) {
        return toResponse(findOrThrow(id));
    }

    // ------------------------------------------------------------------ //
    //  Cancel
    // ------------------------------------------------------------------ //

    @Transactional
    @CacheEvict(value = {"show", "shows-by-movie-city"}, allEntries = true)
    public void cancel(UUID id) {
        Show show = findOrThrow(id);
        show.setStatus(Show.ShowStatus.CANCELLED);
        showRepository.save(show);
        log.info("Show cancelled: id={}", id);
    }

    // ------------------------------------------------------------------ //
    //  Dynamic pricing multiplier
    //  Called by Booking Service via internal API
    // ------------------------------------------------------------------ //

    @Transactional(readOnly = true)
    public java.math.BigDecimal getPriceForSeatType(UUID showId, String seatType) {
        Show show = findOrThrow(showId);
        java.math.BigDecimal base = show.getPricing().get(seatType);
        if (base == null) throw new ResourceNotFoundException(
            "No pricing for seat type: " + seatType);

        return base.multiply(getDynamicMultiplier(show.getStartTime()));
    }

    // ------------------------------------------------------------------ //
    //  Helpers
    // ------------------------------------------------------------------ //

    private java.math.BigDecimal getDynamicMultiplier(LocalDateTime showTime) {
        DayOfWeek day = showTime.getDayOfWeek();
        boolean isWeekend = day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
        boolean isPrime   = showTime.getHour() >= 18;   // evening shows

        if (isWeekend && isPrime) return new java.math.BigDecimal("1.30");  // +30%
        if (isWeekend)            return new java.math.BigDecimal("1.15");  // +15%
        if (isPrime)              return new java.math.BigDecimal("1.10");  // +10%
        return java.math.BigDecimal.ONE;
    }

    private Show findOrThrow(UUID id) {
        return showRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Show not found: " + id));
    }

    private ShowResponse toResponse(Show s) {
        Screen  sc = s.getScreen();
        Theater t  = sc.getTheater();
        Movie   m  = s.getMovie();
        return new ShowResponse(
            s.getId(), m.getId(), m.getTitle(), m.getPosterUrl(), m.getDurationMinutes(),
            sc.getId(), sc.getName(), sc.getType(), sc.getLayout(),
            t.getId(), t.getName(), t.getCity(),
            s.getStartTime(), s.getEndTime(),
            s.getLanguage(), s.getSubtitleLanguage(),
            s.getPricing(), s.getAvailableSeats(), s.getStatus()
        );
    }


    public BigDecimal getSeatPrice(UUID showId, String seatType) {

        Show show = showRepository.findById(showId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Show not found: " + showId));

        if (show.getPricing() == null) {
            throw new ResourceNotFoundException(
                    "No pricing configured for show: " + showId);
        }

        BigDecimal price = show.getPricing().get(seatType);

        if (price == null) {
            throw new ResourceNotFoundException(
                    "No pricing configured for seat type: " + seatType);
        }

        return price;
    }
}
