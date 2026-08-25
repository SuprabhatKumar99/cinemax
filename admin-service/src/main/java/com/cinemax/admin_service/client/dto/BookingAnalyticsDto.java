package com.cinemax.admin_service.client.dto;

import java.math.BigDecimal;

public final class BookingAnalyticsDto {
    private BookingAnalyticsDto() {}

    public record DailyRevenuePoint(String date, BigDecimal revenue, long bookingCount) {}
    public record TheaterRevenuePoint(String theaterName, String theaterCity,
                                      BigDecimal revenue, long bookings, long seatsSold) {}
    public record PeakHourPoint(int hour, long bookingCount, BigDecimal revenue) {}
    public record DashboardKpiPoint(BigDecimal totalRevenue, long totalBookings, long uniqueUsers,
                                    BigDecimal avgBookingValue, long totalSeatsSold,
                                    long cancellations, BigDecimal cancellationRate) {}
    public record TopMoviePoint(String movieId, String title, String posterUrl,
                                BigDecimal revenue, long totalBookings, long seatsSold) {}
    public record RepeatRatePoint(long totalUsers, long repeatUsers, BigDecimal repeatRatePct) {}
    public record OccupancyPoint(String showId, String showDate, long bookedSeats) {}
}
