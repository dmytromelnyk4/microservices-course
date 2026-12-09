package com.example.song_service.entity;

import com.example.song_service.dto.SongDto;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "songs")
public class Song implements Persistable<Long> {

    @Id
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 100)
    private String artist;

    @Column(nullable = false, length = 100)
    private String album;

    @Column(nullable = false, length = 5)
    private String duration;

    @Column(nullable = false, length = 4)
    private String year;

    @Transient
    private boolean newSong = true;

    protected Song() {
    }

    public Song(SongDto song) {
        this.id = song.id();
        this.name = song.name();
        this.artist = song.artist();
        this.album = song.album();
        this.duration = song.duration();
        this.year = song.year();
    }

    @Override
    public Long getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return newSong;
    }

    @PostLoad
    @PostPersist
    private void markNotNew() {
        newSong = false;
    }

    public SongDto toDto() {
        return new SongDto(id, name, artist, album, duration, year);
    }
}
