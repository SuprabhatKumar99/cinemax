package com.cinemax.movie_service.exception;

public class ConflictException extends RuntimeException {
    public ConflictException(String message) { super(message); }
}