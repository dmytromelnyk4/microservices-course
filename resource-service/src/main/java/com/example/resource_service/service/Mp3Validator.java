package com.example.resource_service.service;

import java.io.ByteArrayInputStream;
import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.BitstreamException;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.DecoderException;
import javazoom.jl.decoder.Header;
import org.springframework.stereotype.Component;

@Component
public class Mp3Validator {

    public boolean isValid(byte[] audio) {
        if (audio == null || audio.length == 0) {
            return false;
        }

        try {
            Bitstream bitstream = new Bitstream(new ByteArrayInputStream(audio));
            try {
                Decoder decoder = new Decoder();
                boolean foundFrame = false;
                Header frame;
                while ((frame = bitstream.readFrame()) != null) {
                    try {
                        decoder.decodeFrame(frame, bitstream);
                    } finally {
                        bitstream.closeFrame();
                    }
                    foundFrame = true;
                }
                return foundFrame;
            } finally {
                bitstream.close();
            }
        } catch (BitstreamException | DecoderException _) {
            return false;
        }
    }

}
