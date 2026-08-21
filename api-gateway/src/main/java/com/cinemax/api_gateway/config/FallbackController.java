package com.cinemax.api_gateway.config;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;

import java.util.Map;

/**
 * Circuit breaker fallback — returned when a downstream service is
 * unavailable (circuit OPEN) or response times out.
 *
 * Angular can detect the "circuit_open" code and show a friendly
 * "Service temporarily unavailable" screen instead of a spinner.
 */
@RestController
@RequestMapping("/fallback")
public class FallbackController {

    @GetMapping
    public ResponseEntity<Map<String, String>> fallback(ServerWebExchange exchange) {
        String path = exchange.getRequest().getPath().value();
        return ResponseEntity
            .status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(Map.of(
                "error",   "Service temporarily unavailable",
                "code",    "circuit_open",
                "path",    path,
                "message", "The requested service is down. Please try again in a moment."
            ));
    }
}
