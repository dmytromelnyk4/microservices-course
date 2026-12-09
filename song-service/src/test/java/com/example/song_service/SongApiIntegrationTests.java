package com.example.song_service;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.song_service.repository.SongRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class SongApiIntegrationTests extends PostgresIntegrationTest {

    private static final String SONG = """
            {"id":1,"name":"We are the champions","artist":"Queen",
             "album":"News of the world","duration":"02:59","year":"1977"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SongRepository repository;

    @BeforeEach
    void cleanDatabase() {
        repository.deleteAll();
    }

    @Test
    void createsRetrievesAndDeletesStandaloneMetadata() throws Exception {
        mockMvc.perform(post("/songs").contentType(MediaType.APPLICATION_JSON).content(SONG))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"id\":1}"));
        mockMvc.perform(get("/songs/1"))
                .andExpect(status().isOk())
                .andExpect(content().json(SONG));
        mockMvc.perform(delete("/songs").param("id", "999,1,1"))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"ids\":[1]}"));
        mockMvc.perform(get("/songs/1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorMessage").value("Song metadata for ID=1 not found"))
                .andExpect(jsonPath("$.errorCode").value("404"));
        mockMvc.perform(delete("/songs").param("id", "1"))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"ids\":[]}"));
    }

    @Test
    void duplicateDoesNotReplaceExistingMetadata() throws Exception {
        mockMvc.perform(post("/songs").contentType(MediaType.APPLICATION_JSON).content(SONG))
                .andExpect(status().isOk());
        mockMvc.perform(post("/songs").contentType(MediaType.APPLICATION_JSON)
                .content(SONG.replace("Queen", "Another artist")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorMessage").value("Metadata for resource ID=1 already exists"))
                .andExpect(jsonPath("$.errorCode").value("409"));
        mockMvc.perform(get("/songs/1")).andExpect(content().json(SONG));
    }

    @Test
    void distinguishesMissingFieldsFromEmptyValues() throws Exception {
        mockMvc.perform(post("/songs").contentType(MediaType.APPLICATION_JSON).content("{\"id\":102}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().json("""
                        {"errorMessage":"Validation error","errorCode":"400","details":{
                          "name":"Song name is required",
                          "artist":"Artist name is required",
                          "album":"Album name is required",
                          "duration":"Duration is required",
                          "year":"Year is required"}}
                        """));
        mockMvc.perform(post("/songs").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"id":102,"name":"","artist":"","album":"","duration":"","year":""}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(content().json("""
                        {"errorMessage":"Validation error","errorCode":"400","details":{
                          "name":"Song name must be between 1 and 100 characters",
                          "artist":"Artist name must be between 1 and 100 characters",
                          "album":"Album name must be between 1 and 100 characters",
                          "duration":"Duration must be in mm:ss format with leading zeros",
                          "year":"Year must be between 1900 and 2099"}}
                        """));
    }

    @Test
    void validatesRequiredAndMalformedMetadata() throws Exception {
        mockMvc.perform(post("/songs").contentType(MediaType.APPLICATION_JSON)
                .content("{\"id\":0,\"name\":\"\",\"duration\":\"1:60\",\"year\":\"2100\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorMessage").value("Validation error"))
                .andExpect(jsonPath("$.details.id").exists())
                .andExpect(jsonPath("$.details.name").exists())
                .andExpect(jsonPath("$.details.artist").exists())
                .andExpect(jsonPath("$.details.album").exists())
                .andExpect(jsonPath("$.details.duration").exists())
                .andExpect(jsonPath("$.details.year").exists())
                .andExpect(jsonPath("$.errorCode").value("400"));
        mockMvc.perform(post("/songs").contentType(MediaType.APPLICATION_JSON)
                .content(SONG.replace("Queen", "a".repeat(101))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.artist").exists());
        mockMvc.perform(post("/songs").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("400"));
        mockMvc.perform(post("/songs").contentType(MediaType.APPLICATION_JSON)
                .content(SONG.replace("\"id\":1", "\"id\":1.5")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("400"));
        mockMvc.perform(post("/songs").contentType(MediaType.APPLICATION_JSON)
                .content(SONG.replace("\"id\":1", "\"id\":\"1\"")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("400"));
    }

    @Test
    void acceptsValidBoundariesAndRejectsOutOfRangeValues() throws Exception {
        mockMvc.perform(post("/songs").contentType(MediaType.APPLICATION_JSON)
                .content(SONG.replace("Queen", "a".repeat(100))
                        .replace("02:59", "00:00").replace("1977", "1900")))
                .andExpect(status().isOk());
        mockMvc.perform(post("/songs").contentType(MediaType.APPLICATION_JSON)
                .content(SONG.replace("\"id\":1", "\"id\":2")
                        .replace("02:59", "99:59").replace("1977", "2099")))
                .andExpect(status().isOk());
        mockMvc.perform(post("/songs").contentType(MediaType.APPLICATION_JSON)
                .content(SONG.replace("02:59", "00:60").replace("1977", "1899")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.duration").exists())
                .andExpect(jsonPath("$.details.year").exists());
    }

    @Test
    void rejectsInvalidIdsWithoutDeletingAnything() throws Exception {
        mockMvc.perform(post("/songs").contentType(MediaType.APPLICATION_JSON).content(SONG))
                .andExpect(status().isOk());
        for (String id : new String[] {"0", "-1", "abc", "1.5", "9223372036854775808"}) {
            mockMvc.perform(get("/songs/" + id))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorMessage").value(
                            "Invalid value '" + id + "' for ID. Must be a positive integer"))
                    .andExpect(jsonPath("$.errorCode").value("400"));
        }
        for (String ids : new String[] {"", "1,", "1,,2", "1, 2", "0", "1".repeat(201)}) {
            mockMvc.perform(delete("/songs").param("id", ids))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value("400"));
        }
        mockMvc.perform(delete("/songs"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/songs/1"))
                .andExpect(status().isOk());
    }

    @Test
    void returnsContractMessagesForInvalidCsvValuesAndLength() throws Exception {
        mockMvc.perform(delete("/songs").param("id", "1,2,3,4,V"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorMessage").value(
                        "Invalid ID format: 'V'. Only positive integers are allowed"));
        mockMvc.perform(delete("/songs").param("id", "1".repeat(201)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorMessage").value(
                        "CSV string is too long: received 201 characters, maximum allowed is 200"));
    }

    @Test
    void reportsFirstInvalidListIdWithoutDeletingSongs() throws Exception {
        mockMvc.perform(post("/songs").contentType(MediaType.APPLICATION_JSON).content(SONG))
                .andExpect(status().isOk());

        for (String[] input : new String[][] {
                {"1,", ""},
                {"1,,2", ""},
                {"1, 2", " 2"},
                {"1,01", "01"},
                {"1,9223372036854775808", "9223372036854775808"},
                {"1,V,0", "V"}
        }) {
            mockMvc.perform(delete("/songs").param("id", input[0]))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorMessage").value(
                            "Invalid ID format: '" + input[1] + "'. Only positive integers are allowed"));
        }

        mockMvc.perform(get("/songs/1")).andExpect(status().isOk());
    }

    @Test
    void acceptsIdListAtMaximumLength() throws Exception {
        mockMvc.perform(post("/songs").contentType(MediaType.APPLICATION_JSON).content(SONG))
                .andExpect(status().isOk());

        String ids = "10," + "1,".repeat(98) + "1";
        mockMvc.perform(delete("/songs").param("id", ids))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"ids\":[1]}"));
    }
}
