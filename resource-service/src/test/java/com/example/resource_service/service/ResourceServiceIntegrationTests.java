package com.example.resource_service.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.resource_service.client.SongServiceClient;
import com.example.resource_service.dto.Mp3Metadata;
import com.example.resource_service.dto.SongMetadataDto;
import com.example.resource_service.entity.Resource;
import com.example.resource_service.PostgresIntegrationTest;
import com.example.resource_service.exception.InvalidResourceException;
import com.example.resource_service.exception.SongServiceException;
import com.example.resource_service.repository.ResourceRepository;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

@Transactional
class ResourceServiceIntegrationTests extends PostgresIntegrationTest {

    @Autowired
    private ResourceService service;

    @Autowired
    private ResourceRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private Mp3MetadataExtractor metadataExtractor;

    @MockitoBean
    private SongServiceClient songServiceClient;

    @Test
    void savesValidAudioAndReturnsItsId() {
        byte[] audio = TestMp3.frame();
        when(metadataExtractor.extract(audio))
                .thenReturn(new Mp3Metadata("title", "artist", "album", "01:00", "1977"));

        Long id = service.create(audio);

        assertNotNull(id);
        byte[] storedAudio = jdbcTemplate.queryForObject(
                "select audio from resources where id = ?", byte[].class, id);
        assertArrayEquals(audio, storedAudio);
        verify(songServiceClient).create(
                new SongMetadataDto(id, "title", "artist", "album", "01:00", "1977"));
    }

    @Test
    void rejectsInvalidAudioWithoutSaving() {
        long countBefore = repository.count();

        InvalidResourceException exception = assertThrows(InvalidResourceException.class,
                () -> service.create("not an MP3 file".getBytes(StandardCharsets.UTF_8)));

        assertEquals("Invalid MP3 file", exception.getMessage());
        assertEquals(countBefore, repository.count());
    }

    @Test
    void rejectsNullAudioWithoutSaving() {
        long countBefore = repository.count();

        assertThrows(InvalidResourceException.class, () -> service.create(null));

        assertEquals(countBefore, repository.count());
    }

    @Test
    void removesSavedResourceWhenSongMetadataCreationFails() {
        byte[] audio = TestMp3.frame();
        when(metadataExtractor.extract(audio))
                .thenReturn(new Mp3Metadata("title", "artist", "album", "01:00", "1977"));
        doThrow(new SongServiceException("Unable to create song metadata"))
                .when(songServiceClient).create(any());
        long countBefore = repository.count();

        assertThrows(SongServiceException.class, () -> service.create(audio));

        assertEquals(countBefore, repository.count());
    }

    @Test
    void deletesExistingResourcesAndRequestsMetadataDeletion() {
        List<Resource> resources = repository.saveAll(List.of(
                new Resource(new byte[] {1}), new Resource(new byte[] {2})));
        List<Long> ids = resources.stream().map(Resource::getId).toList();

        List<Long> deletedIds = service.delete(ids.get(0) + "," + ids.get(1) + ",999999");

        assertEquals(ids, deletedIds);
        verify(songServiceClient).delete(ids);
        assertEquals(0, repository.count());
    }

    @Test
    void rejectsInvalidIdsWithContractMessages() {
        for (String id : new String[] {"ABC", "1.1", "-1", "0", "9223372036854775808"}) {
            InvalidResourceException exception = assertThrows(InvalidResourceException.class,
                    () -> service.getAudio(id));
            assertEquals("Invalid value '" + id + "' for ID. Must be a positive integer", exception.getMessage());
        }
    }

    @Test
    void rejectsInvalidCsvValuesAndLengthWithContractMessages() {
        InvalidResourceException invalidId = assertThrows(InvalidResourceException.class,
                () -> service.delete("1,2,3,4,V"));
        assertEquals("Invalid ID format: 'V'. Only positive integers are allowed", invalidId.getMessage());

        InvalidResourceException invalidLength = assertThrows(InvalidResourceException.class,
                () -> service.delete("1".repeat(201)));
        assertEquals("CSV string is too long: received 201 characters, maximum allowed is 200",
                invalidLength.getMessage());
    }
}
