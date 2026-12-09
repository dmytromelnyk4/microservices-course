package com.example.resource_service.dto;

public record SongMetadataDto(
        Long id,
        String name,
        String artist,
        String album,
        String duration,
        String year) {
}
