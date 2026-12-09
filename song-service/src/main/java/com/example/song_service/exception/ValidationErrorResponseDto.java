package com.example.song_service.exception;

import java.util.Map;

public record ValidationErrorResponseDto(String errorMessage, Map<String, String> details, String errorCode) {
}
