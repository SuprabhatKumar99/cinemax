package com.cinemax.movie_service.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cinemax.movie_service.entity.Show;
import com.cinemax.movie_service.repository.ShowRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminAnalyticsService {

    private final ShowRepository showRepository;

    public List<ShowMetaPoint> showMeta(LocalDate from, LocalDate to) {
        LocalDateTime start = from.atStartOfDay();
        LocalDateTime end = to.plusDays(1).atStartOfDay();

        return showRepository.findByStartTimeBetween(start, end).stream()
                .map(this::toPoint)
                .toList();
    }

    private ShowMetaPoint toPoint(Show show) {
        return new ShowMetaPoint(
                show.getId().toString(),
                show.getMovie().getTitle(),
                show.getScreen().getTheater().getName(),
                show.getScreen().getTheater().getCity(),
                show.getStartTime().toString(),
                show.getScreen().getTotalSeats(),
                show.getStatus().name()
        );
    }

    public record ShowMetaPoint(
            String showId,
            String movieTitle,
            String theaterName,
            String city,
            String startTime,
            int totalSeats,
            String status) {}
}
