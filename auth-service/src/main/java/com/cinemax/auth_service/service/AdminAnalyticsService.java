package com.cinemax.auth_service.service;

import java.time.LocalDate;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cinemax.auth_service.entity.User;
import com.cinemax.auth_service.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminAnalyticsService {

    private static final ZoneId ZONE = ZoneId.systemDefault();
    private final UserRepository userRepository;

    public List<DailyNewUsersPoint> dailyNewUsers(LocalDate from, LocalDate to) {
        Instant start = from.atStartOfDay(ZONE).toInstant();
        Instant end = to.plusDays(1).atStartOfDay(ZONE).toInstant();
        return userRepository.findByCreatedAtBetween(start, end).stream()
                .collect(Collectors.groupingBy(u -> u.getCreatedAt().atZone(ZONE).toLocalDate(), Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(e -> new DailyNewUsersPoint(e.getKey().toString(), e.getValue()))
                .toList();
    }

    public record DailyNewUsersPoint(String date, long newUsers) {}
}
