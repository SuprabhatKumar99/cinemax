package com.cinemax.admin_service.client.dto;

public final class MovieAnalyticsDto {
    private MovieAnalyticsDto() {}
    public record ShowMetaPoint(String showId, String movieTitle, String theaterName,
                                String city, String startTime, int totalSeats, String status) {}
}
