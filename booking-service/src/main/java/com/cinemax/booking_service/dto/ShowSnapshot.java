package com.cinemax.booking_service.dto;

 // Embedded show info snapshot for offline ticket rendering
@lombok.Data
@lombok.NoArgsConstructor
@lombok.AllArgsConstructor
@lombok.Builder
public class ShowSnapshot {
    private java.util.UUID movieId;
    private String movieTitle;
    private String moviePosterUrl;
    private String theaterName;
    private String theaterCity;
    private String screenName;
    private String screenType;
    private String startTime;       // ISO string — no deserialization dependency
    private String language;
}