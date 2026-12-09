package com.example.resource_service.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.List;

import com.example.resource_service.exception.InvalidResourceException;
import com.example.resource_service.exception.ResourceNotFoundException;
import com.example.resource_service.service.ResourceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ResourceController.class)
class ResourceUploadControllerTests {

    @MockitoBean
    private ResourceService service;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void uploadsMp3AndReturnsItsId() throws Exception {
        byte[] audio = validMp3Frame();
        when(service.create(audio)).thenReturn(1L);

        mockMvc.perform(post("/resources")
                .contentType("audio/mpeg")
                .content(audio))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"id\":1}"));

        verify(service).create(audio);
    }

    @Test
    void rejectsNonMp3ContentTypeWithStandardError() throws Exception {
        mockMvc.perform(post("/resources")
                .contentType("application/json")
                .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().json("""
                        {
                          "errorMessage": "Invalid file format: application/json. Only MP3 files are allowed",
                          "errorCode": "400"
                        }
                        """));

        verifyNoInteractions(service);
    }

    @Test
    void rejectsInvalidMp3Body() throws Exception {
        byte[] audio = "not an MP3 file".getBytes(StandardCharsets.UTF_8);
        when(service.create(audio)).thenThrow(new InvalidResourceException("Invalid MP3 file"));

        mockMvc.perform(post("/resources")
                .contentType("audio/mpeg")
                .content(audio))
                .andExpect(status().isBadRequest())
                .andExpect(content().json("""
                        {
                          "errorMessage": "Invalid MP3 file",
                          "errorCode": "400"
                        }
                        """));

        verify(service).create(audio);
    }

    @Test
    void rejectsMissingBody() throws Exception {
        mockMvc.perform(post("/resources")
                .contentType("audio/mpeg"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void retrievesAudioAsMp3() throws Exception {
        byte[] audio = validMp3Frame();
        when(service.getAudio("1")).thenReturn(audio);

        mockMvc.perform(get("/resources/1"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "audio/mpeg"))
                .andExpect(content().bytes(audio));

        verify(service).getAudio("1");
    }

    @Test
    void returnsNotFoundForMissingResource() throws Exception {
        when(service.getAudio("99")).thenThrow(new ResourceNotFoundException(99L));

        mockMvc.perform(get("/resources/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().json("""
                        {
                          "errorMessage": "Resource with ID=99 not found",
                          "errorCode": "404"
                        }
                        """));
    }

    @Test
    void deletesIdsAndReturnsDeletedIds() throws Exception {
        when(service.delete("1,2")).thenReturn(List.of(1L, 2L));

        mockMvc.perform(delete("/resources").param("id", "1,2"))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"ids\":[1,2]}"));

        verify(service).delete("1,2");
    }

    @Test
    void returnsStandardErrorForInvalidResourceId() throws Exception {
        when(service.getAudio("abc")).thenThrow(new InvalidResourceException(
                "Invalid value 'abc' for ID. Must be a positive integer"));

        mockMvc.perform(get("/resources/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().json("""
                        {
                          "errorMessage": "Invalid value 'abc' for ID. Must be a positive integer",
                          "errorCode": "400"
                        }
                        """));
    }

    private byte[] validMp3Frame() {
        byte[] frame = new byte[417];
        frame[0] = (byte) 0xff;
        frame[1] = (byte) 0xfb;
        frame[2] = (byte) 0x90;
        frame[3] = 0x64;
        return frame;
    }

}
