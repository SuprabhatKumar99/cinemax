package com.cinemax.admin_service.client.dto;

public final class AuthAnalyticsDto {
    private AuthAnalyticsDto() {}
    public record DailyNewUsersPoint(String date, long newUsers) {}
}
