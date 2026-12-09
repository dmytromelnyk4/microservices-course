package com.example.song_service.controller;

import com.example.song_service.dto.SongDto;
import com.example.song_service.dto.SongIdsResponseDto;
import com.example.song_service.dto.SongResponseDto;
import com.example.song_service.service.SongService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/songs")
public class SongController {

    private final SongService songService;

    public SongController(SongService songService) {
        this.songService = songService;
    }

    @PostMapping
    public ResponseEntity<SongResponseDto> createSong(@Valid @RequestBody SongDto song) {
        return ResponseEntity.ok(new SongResponseDto(songService.create(song)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SongDto> getSong(@PathVariable String id) {
        return ResponseEntity.ok(songService.get(id));
    }

    @DeleteMapping
    public ResponseEntity<SongIdsResponseDto> deleteSongs(@RequestParam("id") String ids) {
        return ResponseEntity.ok(new SongIdsResponseDto(songService.delete(ids)));
    }
}
