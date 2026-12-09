package com.example.song_service.service;

import java.util.Arrays;
import java.util.List;

import com.example.song_service.exception.InvalidSongException;
import org.springframework.stereotype.Component;

@Component
public class SongIdParser {

    public List<Long> parseIds(String idsCsv) {
        if (idsCsv == null || idsCsv.isEmpty()) {
            throw new InvalidSongException("Invalid song ID list");
        }
        if (idsCsv.length() > 200) {
            throw new InvalidSongException("CSV string is too long: received " + idsCsv.length()
                    + " characters, maximum allowed is 200");
        }
        return Arrays.stream(idsCsv.split(",", -1))
                .map(part -> parseId(part,
                        "Invalid ID format: '" + part + "'. Only positive integers are allowed"))
                .toList();
    }

    public Long parseId(String rawId) {
        return parseId(rawId, "Invalid value '" + rawId + "' for ID. Must be a positive integer");
    }

    private Long parseId(String rawId, String errorMessage) {
        if (rawId == null || !rawId.matches("[1-9][0-9]*")) {
            throw new InvalidSongException(errorMessage);
        }
        try {
            return Long.parseLong(rawId);
        } catch (NumberFormatException exception) {
            throw new InvalidSongException(errorMessage);
        }
    }
}
