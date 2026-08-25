package com.cinemax.admin_service.client;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "cinemax.services")
public class ServiceEndpoints {
    private String auth = "http://auth-service";
    private String booking = "http://booking-service";
    private String movie = "http://movie-service";

    public String getAuth() { return auth; }
    public void setAuth(String auth) { this.auth = auth; }
    public String getBooking() { return booking; }
    public void setBooking(String booking) { this.booking = booking; }
    public String getMovie() { return movie; }
    public void setMovie(String movie) { this.movie = movie; }
}
