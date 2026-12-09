package com.example.resource_service.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.resource_service.dto.ResourceIdsResponseDto;
import com.example.resource_service.dto.ResourceResponseDto;
import com.example.resource_service.service.ResourceService;

@RestController
@RequestMapping("/resources")
public class ResourceController {

    private final ResourceService resourceService;

    public ResourceController(ResourceService resourceService) {
        this.resourceService = resourceService;
    }

    @PostMapping(consumes = "audio/mpeg")
    public ResponseEntity<ResourceResponseDto> createResource(@RequestBody byte[] audio) {
        Long id = resourceService.create(audio);
        return ResponseEntity.ok(new ResourceResponseDto(id));
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> getResource(@PathVariable String id) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("audio/mpeg"))
                .body(resourceService.getAudio(id));
    }

    @DeleteMapping
    public ResponseEntity<ResourceIdsResponseDto> deleteResources(@RequestParam("id") String ids) {
        return ResponseEntity.ok(new ResourceIdsResponseDto(resourceService.delete(ids)));
    }

}
