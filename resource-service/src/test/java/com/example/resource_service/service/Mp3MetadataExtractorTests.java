package com.example.resource_service.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import com.example.resource_service.dto.Mp3Metadata;
import com.example.resource_service.exception.InvalidResourceException;
import org.junit.jupiter.api.Test;

class Mp3MetadataExtractorTests {

    private final Mp3MetadataExtractor extractor = new Mp3MetadataExtractor();

    @Test
    void extractsId3Tags() throws Exception {
        byte[] title = id3Frame("TIT2", "We are the champions");
        byte[] artist = id3Frame("TPE1", "Queen");
        byte[] album = id3Frame("TALB", "News of the world");
        byte[] year = id3Frame("TYER", "1977");
        int tagSize = title.length + artist.length + album.length + year.length;
        ByteArrayOutputStream mp3 = new ByteArrayOutputStream();
        mp3.write(new byte[] {
                'I', 'D', '3', 3, 0, 0,
                (byte) ((tagSize >> 21) & 0x7f),
                (byte) ((tagSize >> 14) & 0x7f),
                (byte) ((tagSize >> 7) & 0x7f),
                (byte) (tagSize & 0x7f)
        });
        mp3.write(title);
        mp3.write(artist);
        mp3.write(album);
        mp3.write(year);
        mp3.write(TestMp3.frame());

        Mp3Metadata metadata = extractor.extract(mp3.toByteArray());

        assertEquals("We are the champions", metadata.name());
        assertEquals("Queen", metadata.artist());
        assertEquals("News of the world", metadata.album());
        assertEquals("1977", metadata.year());
        assertEquals("00:00", metadata.duration());
    }

    @Test
    void convertsDurationSecondsToMinutesAndSeconds() {
        assertEquals("02:59", Mp3MetadataExtractor.formatDuration("179.9"));
    }

    @Test
    void rejectsInvalidDurationMetadata() {
        assertThrows(InvalidResourceException.class,
                () -> Mp3MetadataExtractor.formatDuration("not-a-duration"));
    }

    private byte[] id3Frame(String name, String value) throws Exception {
        byte[] text = value.getBytes(StandardCharsets.ISO_8859_1);
        int frameSize = text.length + 1;
        ByteArrayOutputStream frame = new ByteArrayOutputStream();
        frame.write(name.getBytes(StandardCharsets.US_ASCII));
        frame.write(new byte[] {
                (byte) (frameSize >> 24),
                (byte) (frameSize >> 16),
                (byte) (frameSize >> 8),
                (byte) frameSize,
                0,
                0
        });
        frame.write(0);
        frame.write(text);
        return frame.toByteArray();
    }

}
