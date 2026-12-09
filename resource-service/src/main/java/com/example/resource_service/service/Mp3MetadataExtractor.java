package com.example.resource_service.service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Locale;

import com.example.resource_service.dto.Mp3Metadata;
import com.example.resource_service.exception.InvalidResourceException;
import org.apache.tika.exception.TikaException;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.metadata.TikaCoreProperties;
import org.apache.tika.metadata.XMPDM;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.stereotype.Component;
import org.xml.sax.SAXException;

@Component
public class Mp3MetadataExtractor {

    public Mp3Metadata extract(byte[] audio) {
        Metadata metadata = new Metadata();
        try {
            new AutoDetectParser().parse(
                    new ByteArrayInputStream(audio),
                    new BodyContentHandler(-1),
                    metadata,
                    new ParseContext());
        } catch (IOException | SAXException | TikaException _) {
            throw new InvalidResourceException("Unable to extract MP3 metadata");
        }

        String name = metadata.get(TikaCoreProperties.TITLE);
        String artist = metadata.get(XMPDM.ARTIST);
        String album = metadata.get(XMPDM.ALBUM);
        String duration = metadata.get(XMPDM.DURATION);
        String year = metadata.get(XMPDM.RELEASE_DATE);
        if (name == null || artist == null || album == null || duration == null || year == null) {
            throw new InvalidResourceException("MP3 metadata is incomplete");
        }
        return new Mp3Metadata(name, artist, album, formatDuration(duration), year);
    }

    static String formatDuration(String rawDuration) {
        try {
            double seconds = Double.parseDouble(rawDuration);
            if (!Double.isFinite(seconds) || seconds < 0) {
                throw new NumberFormatException();
            }
            long wholeSeconds = (long) seconds;
            return String.format(Locale.ROOT, "%02d:%02d", wholeSeconds / 60, wholeSeconds % 60);
        } catch (NumberFormatException _) {
            throw new InvalidResourceException("Invalid MP3 duration metadata");
        }
    }

}
