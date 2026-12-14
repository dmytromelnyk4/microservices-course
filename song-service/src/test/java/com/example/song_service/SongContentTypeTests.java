package com.example.song_service;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

import com.example.song_service.controller.SongController;
import com.example.song_service.exception.ApiExceptionHandler;
import com.example.song_service.service.SongService;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

class SongContentTypeTests {

    @Test
    void rejectsUnsupportedContentType() throws Exception {
        SongService songService = mock(SongService.class);
        MockMvc mockMvc = standaloneSetup(new SongController(songService))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();

        mockMvc.perform(post("/songs").contentType(MediaType.TEXT_PLAIN).content("not JSON"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("""
                        {"errorMessage":"Unsupported media type","errorCode":"400"}
                        """, true));
        verifyNoInteractions(songService);
    }
}
