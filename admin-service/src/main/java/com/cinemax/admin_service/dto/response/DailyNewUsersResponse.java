package com.cinemax.admin_service.dto.response;

public record DailyNewUsersResponse(
    String date,
    long   newUsers
) {}