package com.cinemax.admin_service.dto.request;

public record ReportRequest(
    String     reportType,       // REVENUE | OCCUPANCY | TOP_MOVIES | PEAK_HOURS
    String     from,             // ISO date yyyy-MM-dd
    String     to,
    String     format            // JSON | CSV
) {}
