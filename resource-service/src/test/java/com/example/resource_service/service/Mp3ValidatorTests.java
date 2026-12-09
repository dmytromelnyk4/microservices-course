package com.example.resource_service.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class Mp3ValidatorTests {

    private final Mp3Validator validator = new Mp3Validator();

    @Test
    void acceptsDecodableMp3Frame() {
        assertTrue(validator.isValid(TestMp3.frame()));
    }

    @Test
    void acceptsMultipleDecodableFrames() {
        byte[] frame = TestMp3.frame();
        byte[] audio = new byte[frame.length * 2];
        System.arraycopy(frame, 0, audio, 0, frame.length);
        System.arraycopy(frame, 0, audio, frame.length, frame.length);

        assertTrue(validator.isValid(audio));
    }

    @Test
    void rejectsNullAndEmptyInput() {
        assertFalse(validator.isValid(null));
        assertFalse(validator.isValid(new byte[0]));
    }

    @Test
    void rejectsNonMp3Data() {
        assertFalse(validator.isValid("not an MP3 file".getBytes(StandardCharsets.UTF_8)));
        assertFalse(validator.isValid(new byte[] {(byte) 0xff, (byte) 0xfb}));
    }
}
