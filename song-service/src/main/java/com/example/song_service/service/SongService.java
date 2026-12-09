package com.example.song_service.service;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.example.song_service.dto.SongDto;
import com.example.song_service.entity.Song;
import com.example.song_service.exception.SongAlreadyExistsException;
import com.example.song_service.exception.SongNotFoundException;
import com.example.song_service.repository.SongRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SongService {

    private final SongRepository songRepository;
    private final SongIdParser songIdParser;

    public SongService(SongRepository songRepository, SongIdParser songIdParser) {
        this.songRepository = songRepository;
        this.songIdParser = songIdParser;
    }

    public Long create(SongDto song) {
        try {
            songRepository.saveAndFlush(new Song(song));
        } catch (DataIntegrityViolationException exception) {
            for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
                if (cause instanceof SQLException sqlException && "23505".equals(sqlException.getSQLState())) {
                    throw new SongAlreadyExistsException(song.id());
                }
            }
            throw exception;
        }
        return song.id();
    }

    public SongDto get(String rawId) {
        Long id = songIdParser.parseId(rawId);
        return songRepository.findById(id)
                .map(Song::toDto)
                .orElseThrow(() -> new SongNotFoundException(id));
    }

    @Transactional
    public List<Long> delete(String idsCsv) {
        List<Long> requestedIds = songIdParser.parseIds(idsCsv);
        Map<Long, Song> existingSongs = new LinkedHashMap<>();
        songRepository.findAllById(requestedIds).forEach(song -> existingSongs.put(song.getId(), song));

        List<Long> deletedIds = requestedIds.stream()
                .distinct()
                .filter(existingSongs::containsKey)
                .toList();
        songRepository.deleteAll(deletedIds.stream().map(existingSongs::get).toList());
        return deletedIds;
    }
}
