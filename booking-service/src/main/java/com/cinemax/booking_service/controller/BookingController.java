package com.cinemax.booking_service.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.cinemax.booking_service.dto.UserPrincipal;
import com.cinemax.booking_service.dto.request.CreateBookingRequest;
import com.cinemax.booking_service.dto.request.LockSeatsRequest;
import com.cinemax.booking_service.dto.response.BookingResponse;
import com.cinemax.booking_service.dto.response.LockSeatsResponse;
import com.cinemax.booking_service.dto.response.PageResponse;
import com.cinemax.booking_service.dto.response.SeatAvailabilityResponse;
import com.cinemax.booking_service.service.BookingService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/bookings")
@RequiredArgsConstructor
@Tag(name = "Bookings", description = "Seat locking, booking creation, and history")
public class BookingController {

    private final BookingService bookingService;

    /**
     * Step 1 — Lock seats.
     * Client calls this immediately after the user selects seats.
     * Returns a lockToken valid for 5 minutes.
     */
    @PostMapping("/lock")
    @Operation(summary = "Lock seats for 5 minutes")
    public ResponseEntity<LockSeatsResponse> lockSeats(
            @Valid @RequestBody LockSeatsRequest req,
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(
            bookingService.lockSeats(req, principal.userId(), extractToken(auth)));
    }

    /**
     * Step 2 — Confirm booking.
     * Must be called within the seat-lock TTL with a valid lockToken.
     * Returns bookingId which is then passed to /payments/initiate.
     */
    @PostMapping
    @Operation(summary = "Create booking (requires valid lock token)")
    public ResponseEntity<BookingResponse> createBooking(
            @Valid @RequestBody CreateBookingRequest req,
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestHeader("Authorization") String auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(bookingService.createBooking(req, principal.userId(), extractToken(auth)));
    }

    @GetMapping
    @Operation(summary = "Get booking history for current user")
    public ResponseEntity<PageResponse<BookingResponse>> getMyBookings(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(
            bookingService.getUserBookings(principal.userId(), page, size));
    }

    @GetMapping("/{ref}")
    @Operation(summary = "Get booking by reference (e.g. CX-A3F9K2)")
    public ResponseEntity<BookingResponse> getByRef(
            @PathVariable String ref,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(bookingService.getBookingByRef(ref, principal.userId()));
    }

    @GetMapping("/staff/{ref}")
    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN')")
    @Operation(summary = "Staff lookup of any booking by reference")
    public ResponseEntity<BookingResponse> getByRefForStaff(@PathVariable String ref) {
        return ResponseEntity.ok(bookingService.getBookingByRefForStaff(ref));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Cancel a PENDING booking (before payment)")
    public void cancel(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal) {
        bookingService.cancelPendingBooking(id, principal.userId());
    }

    @GetMapping("/shows/{showId}/seats")
    @Operation(summary = "Real-time seat availability for a show")
    public ResponseEntity<SeatAvailabilityResponse> getSeatAvailability(
            @PathVariable UUID showId,
            @RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(bookingService.getSeatAvailability(showId, extractToken(auth)));
    }

    private String extractToken(String bearer) {
        if (StringUtils.hasText(bearer) && bearer.startsWith("Bearer ")) return bearer.substring(7);
        throw new IllegalArgumentException("Missing Authorization header");
    }
}