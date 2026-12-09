package com.example.resource_service.client;

import java.util.List;

import com.example.resource_service.dto.SongMetadataDto;
import com.example.resource_service.exception.SongServiceException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class SongServiceClient {

    private final RestClient restClient;

    public SongServiceClient(@Value("${song-service.base-url}") String baseUrl) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
    }

    public void create(SongMetadataDto metadata) {
        try {
            restClient.post()
                    .uri("/songs")
                    .body(metadata)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException exception) {
            throw new SongServiceException("Unable to create song metadata", exception);
        }
    }

    public void delete(List<Long> ids) {
        try {
            restClient.delete()
                    .uri(uriBuilder -> uriBuilder.path("/songs")
                            .queryParam("id", String.join(",", ids.stream().map(String::valueOf).toList()))
                            .build())
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException exception) {
            throw new SongServiceException("Unable to delete song metadata", exception);
        }
    }

}
