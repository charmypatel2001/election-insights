package com.election.insights.controller;

import com.election.insights.dto.IngestResultDto;
import com.election.insights.service.ResultsIngestService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.CacheManager;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final CacheManager           cacheManager;
    private final ResultsIngestService   ingestService;

    @PostMapping("/cache/evict")
    public ResponseEntity<Map<String, String>> evictAll() {
        cacheManager.getCacheNames()
                .forEach(name -> {
                    var cache = cacheManager.getCache(name);
                    if (cache != null) cache.clear();
                });
        return ResponseEntity.ok(Map.of("status", "all caches evicted"));
    }

    @PostMapping(value = "/upload-results", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> uploadResults(
            @RequestPart("file") MultipartFile file,
            @RequestParam(defaultValue = "1") Long electionId) {
        try {
            IngestResultDto result = ingestService.ingest(file, electionId);
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            int status = e.getMessage().contains("5 MB") ? 413 : 400;
            return ResponseEntity.status(status).body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }
}
