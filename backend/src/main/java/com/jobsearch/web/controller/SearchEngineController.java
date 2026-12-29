package com.jobsearch.web.controller;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/v1/search-engine")
public class SearchEngineController {
    private final String provider;
    private final ObjectProvider<ElasticsearchClient> elasticsearch;
    private final ObjectProvider<OpenSearchClient> opensearch;

    public SearchEngineController(@Value("${search.provider:elasticsearch}") String provider,
                                  ObjectProvider<ElasticsearchClient> elasticsearch,
                                  ObjectProvider<OpenSearchClient> opensearch) {
        this.provider = provider;
        this.elasticsearch = elasticsearch;
        this.opensearch = opensearch;
    }

    @GetMapping
    public ResponseEntity<EngineInfo> getEngineInfo() {
        boolean isOpenSearch = "opensearch".equalsIgnoreCase(provider);
        String name = isOpenSearch ? "OpenSearch" : "Elasticsearch";
        String version = null;
        try {
            version = isOpenSearch
                    ? opensearch.getObject().info().version().number()
                    : elasticsearch.getObject().info().version().number();
        } catch (IOException | RuntimeException ignored) {
            // Keep the configured provider visible when its server is unreachable.
        }
        String hybridNote = isOpenSearch
                ? "Hybrid ranking combines keyword and vector results with reciprocal rank fusion."
                : "Hybrid ranking uses reciprocal rank fusion; availability depends on your Elasticsearch license.";
        EngineInfo info = new EngineInfo(name, version, version != null,
                List.of("Weighted keyword & fuzzy search", "Semantic vector search", "Hybrid RRF ranking",
                        "Geo-radius filtering", "Faceted filters", "Autocomplete & resume matching"), hybridNote);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(info);
    }

    public record EngineInfo(String name, String version, boolean connected,
                             List<String> features, String hybridNote) {}
}
