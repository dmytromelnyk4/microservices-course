package com.example.resource_service.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.example.resource_service.client.SongServiceClient;
import com.example.resource_service.dto.Mp3Metadata;
import com.example.resource_service.dto.SongMetadataDto;
import com.example.resource_service.entity.Resource;
import com.example.resource_service.exception.InvalidResourceException;
import com.example.resource_service.exception.ResourceNotFoundException;
import com.example.resource_service.exception.SongServiceException;
import com.example.resource_service.repository.ResourceRepository;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

@Service
public class ResourceService {

    private final ResourceRepository resourceRepository;
    private final Mp3Validator mp3Validator;
    private final Mp3MetadataExtractor metadataExtractor;
    private final SongServiceClient songServiceClient;

    public ResourceService(ResourceRepository resourceRepository, Mp3Validator mp3Validator,
            Mp3MetadataExtractor metadataExtractor, SongServiceClient songServiceClient) {
        this.resourceRepository = resourceRepository;
        this.mp3Validator = mp3Validator;
        this.metadataExtractor = metadataExtractor;
        this.songServiceClient = songServiceClient;
    }

    public Long create(byte[] audio) {
        if (!mp3Validator.isValid(audio)) {
            throw new InvalidResourceException("Invalid MP3 file");
        }

        Mp3Metadata metadata = metadataExtractor.extract(audio);
        Resource resource = resourceRepository.save(new Resource(audio));
        try {
            songServiceClient.create(new SongMetadataDto(
                    resource.getId(), metadata.name(), metadata.artist(), metadata.album(),
                    metadata.duration(), metadata.year()));
        } catch (SongServiceException exception) {
            try {
                resourceRepository.delete(resource);
            } catch (DataAccessException compensationFailure) {
                exception.addSuppressed(compensationFailure);
                throw new SongServiceException(
                        "Song Service metadata creation failed and resource compensation failed", exception);
            }
            throw exception;
        }
        return resource.getId();
    }

    public byte[] getAudio(String rawId) {
        Long id = parseId(rawId);
        return resourceRepository.findById(id)
                .map(Resource::getAudio)
                .orElseThrow(() -> new ResourceNotFoundException(id));
    }

    public List<Long> delete(String idsCsv) {
        List<Long> requestedIds = parseIds(idsCsv);
        Map<Long, Resource> existingResources = new LinkedHashMap<>();
        resourceRepository.findAllById(requestedIds)
                .forEach(resource -> existingResources.put(resource.getId(), resource));

        List<Long> deletedIds = requestedIds.stream()
                .distinct()
                .filter(existingResources::containsKey)
                .toList();
        if (deletedIds.isEmpty()) {
            return List.of();
        }

        songServiceClient.delete(deletedIds);
        resourceRepository.deleteAll(deletedIds.stream().map(existingResources::get).toList());
        return deletedIds;
    }

    private List<Long> parseIds(String idsCsv) {
        if (idsCsv == null || idsCsv.isEmpty()) {
            throw new InvalidResourceException("Invalid resource ID list");
        }
        if (idsCsv.length() > 200) {
            throw new InvalidResourceException("CSV string is too long: received " + idsCsv.length()
                    + " characters, maximum allowed is 200");
        }
        String[] parts = idsCsv.split(",", -1);
        List<Long> ids = new ArrayList<>(parts.length);
        for (String part : parts) {
            try {
                ids.add(parseId(part));
            } catch (InvalidResourceException exception) {
                throw new InvalidResourceException("Invalid ID format: '" + part + "'. Only positive integers are allowed");
            }
        }
        return ids;
    }

    private Long parseId(String rawId) {
        if (rawId == null || !rawId.matches("[1-9][0-9]*")) {
            throw new InvalidResourceException("Invalid value '" + rawId + "' for ID. Must be a positive integer");
        }
        try {
            return Long.parseLong(rawId);
        } catch (NumberFormatException exception) {
            throw new InvalidResourceException("Invalid value '" + rawId + "' for ID. Must be a positive integer");
        }
    }

}
