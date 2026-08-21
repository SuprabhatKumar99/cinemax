package com.cinemax.movie_service.service;

import java.util.List;
import java.util.UUID;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cinemax.movie_service.dto.request.CreateScreenRequest;
import com.cinemax.movie_service.dto.request.CreateTheaterRequest;
import com.cinemax.movie_service.dto.response.ScreenResponse;
import com.cinemax.movie_service.dto.response.TheaterResponse;
import com.cinemax.movie_service.entity.Screen;
import com.cinemax.movie_service.entity.Theater;
import com.cinemax.movie_service.exception.ResourceNotFoundException;
// import com.cinemax.movie_service.repository.Repositories.*;
import com.cinemax.movie_service.repository.ScreenRepository;
import com.cinemax.movie_service.repository.TheaterRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class TheaterService {

    private final TheaterRepository theaterRepository;
    private final ScreenRepository  screenRepository;

    @Transactional
    public TheaterResponse create(CreateTheaterRequest req) {
        // Extract owner ID from JWT principal (set by JwtAuthFilter)
        UUID ownerId = extractCurrentUserId();

        Theater theater = Theater.builder()
            .name(req.name())
            .city(req.city())
            .locality(req.locality())
            .address(req.address())
            .ownerId(ownerId)
            .build();

        theater = theaterRepository.save(theater);
        log.info("Theater created: id={}, owner={}", theater.getId(), ownerId);
        return toResponse(theater);
    }

    @Transactional(readOnly = true)
    public TheaterResponse getById(UUID id) {
        return toResponse(findOrThrow(id));
    }

    @Transactional(readOnly = true)
    public List<TheaterResponse> getByCity(String city) {
        return theaterRepository.findByCityIgnoreCaseAndActiveTrue(city)
            .stream().map(this::toResponse).toList();
    }

    // @Transactional
    // public ScreenResponse addScreen(UUID theaterId, CreateScreenRequest req) {
    //     Theater theater = findOrThrow(theaterId);

    //     Screen screen = Screen.builder()
    //         .name(req.name())
    //         .type(req.type())
    //         .totalSeats(req.totalSeats())
    //         .layout(req.layout())
    //         .theater(theater)
    //         .build();

    //     screen = screenRepository.save(screen);
    //     log.info("Screen added: id={}, theater={}", screen.getId(), theaterId);
    //     return toScreenResponse(screen);
    // }
    @Transactional
    public ScreenResponse addScreen(UUID theaterId, CreateScreenRequest req) {
        Theater theater = findOrThrow(theaterId);

        Object layout = buildSeatLayout(req.layout());

        Screen screen = Screen.builder()
            .name(req.name())
            .type(req.type())
            .totalSeats(req.totalSeats())
            .layout(layout)
            .theater(theater)
            .build();

        screen = screenRepository.save(screen);

        log.info(
            "Screen added: id={}, theater={}, seats={}",
            screen.getId(),
            theaterId,
            screen.getTotalSeats()
        );

        return toScreenResponse(screen);
    }

    @Transactional(readOnly = true)
    public List<ScreenResponse> getScreens(UUID theaterId) {
        return screenRepository.findByTheaterIdAndActiveTrue(theaterId)
            .stream().map(this::toScreenResponse).toList();
    }

    // ------------------------------------------------------------------ //

    private Theater findOrThrow(UUID id) {
        return theaterRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Theater not found: " + id));
    }

    private UUID extractCurrentUserId() {
        // The JWT subject is the user UUID — set into principal by JwtAuthFilter
        String subject = SecurityContextHolder.getContext()
            .getAuthentication().getName();
        return UUID.fromString(subject);
    }

    private TheaterResponse toResponse(Theater t) {
        return new TheaterResponse(
            t.getId(), t.getName(), t.getCity(), t.getLocality(),
            t.getAddress(), t.getOwnerId(), t.getScreens().size(), t.isActive()
        );
    }

    private ScreenResponse toScreenResponse(Screen s) {
        return new ScreenResponse(
            s.getId(), s.getName(), s.getType(),
            s.getTotalSeats(), s.getLayout(), s.isActive()
        );
    }

    // Helpers
    @SuppressWarnings("unchecked")
    private Object buildSeatLayout(Object originalLayout) {

        if (!(originalLayout instanceof java.util.Map<?, ?> root)) {
            throw new IllegalArgumentException(
                "Invalid screen layout: expected JSON object"
            );
        }

        Object rowsObject = root.get("rows");

        if (!(rowsObject instanceof List<?> rows)) {
            throw new IllegalArgumentException(
                "Invalid screen layout: 'rows' must be an array"
            );
        }

        for (Object rowObject : rows) {

            if (!(rowObject instanceof java.util.Map<?, ?> row)) {
                continue;
            }

            Object labelObject = row.get("label");

            if (labelObject == null) {
                continue;
            }

            String label = labelObject.toString()
                .trim()
                .toUpperCase();

            String seatType = getSeatTypeForRow(label);

            Object seatsObject = row.get("seats");

            if (!(seatsObject instanceof List<?> seats)) {
                continue;
            }

            for (Object seatObject : seats) {

                if (!(seatObject instanceof java.util.Map<?, ?> seat)) {
                    continue;
                }

                // Map<?, ?> cannot be modified directly,
                // so cast the original mutable map.
                ((java.util.Map<String, Object>) seat)
                    .put("type", seatType);
            }
        }

        return originalLayout;
    }


    private String getSeatTypeForRow(String rowLabel) {

        if (rowLabel.equals("A") || rowLabel.equals("B")) {
            return "VIP";
        }

        if (rowLabel.equals("C") || rowLabel.equals("D")) {
            return "PREMIUM";
        }

        return "REGULAR";
    }
}
