package com.jobsearch.service;

import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.opensearch.indices.CreateIndexRequest;
import org.opensearch.client.opensearch.indices.ExistsRequest;
import org.opensearch.client.opensearch.indices.UpdateAliasesRequest;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.InputStream;

@Slf4j
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name = "search.provider", havingValue = "opensearch")
@Service
@RequiredArgsConstructor
public class OpenSearchIndexInitializationService implements IndexInitializationService {

    private final OpenSearchClient elasticsearchClient;
    private final org.opensearch.client.RestClient openSearchRestClient;

    @Value("${elasticsearch.index-name:jobs_v1}")
    private String indexName;

    @Value("${elasticsearch.index-alias:jobs}")
    private String indexAlias;

    @Value("classpath:opensearch/jobs-index-mapping.json")
    private Resource mappingResource;

    @PostConstruct
    public void initializeIndex() {
        try {
            var pipeline = new org.opensearch.client.Request("PUT", "/_search/pipeline/jobs-rrf");
            pipeline.setJsonEntity("{\"phase_results_processors\":[{\"score-ranker-processor\":{\"combination\":{\"technique\":\"rrf\",\"rank_constant\":60}}}]}");
            openSearchRestClient.performRequest(pipeline);
            boolean exists = elasticsearchClient.indices()
                    .exists(ExistsRequest.of(e -> e.index(indexName)))
                    .value();

            if (!exists) {
                log.info("Elasticsearch index [{}] does not exist. Creating schema...", indexName);
                try (InputStream is = mappingResource.getInputStream()) {
                    var request = new org.opensearch.client.Request("PUT", "/" + indexName);
                    request.setJsonEntity(new String(is.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
                    openSearchRestClient.performRequest(request);
                    log.info("Successfully created index [{}]", indexName);
                }

                // Create alias
                elasticsearchClient.indices().updateAliases(UpdateAliasesRequest.of(u -> u
                        .actions(a -> a.add(add -> add.index(indexName).alias(indexAlias)))
                ));
                log.info("Successfully pointed alias [{}] to index [{}]", indexAlias, indexName);
            } else {
                log.info("Elasticsearch index [{}] already exists.", indexName);
            }
        } catch (Exception e) {
            log.error("Failed to initialize Elasticsearch index [{}]: {}", indexName, e.getMessage(), e);
            throw new RuntimeException("Index initialization failed", e);
        }
    }

    public void recreateIndex() {
        try {
            log.warn("Recreating index [{}]...", indexName);
            boolean exists = elasticsearchClient.indices().exists(ExistsRequest.of(e -> e.index(indexName))).value();
            if (exists) {
                elasticsearchClient.indices().delete(d -> d.index(indexName));
                log.info("Deleted existing index [{}]", indexName);
            }
            initializeIndex();
        } catch (Exception e) {
            log.error("Failed to recreate index: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to recreate index", e);
        }
    }
}
