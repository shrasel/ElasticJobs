package com.jobsearch.service;

import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.opensearch._types.query_dsl.Query;
import org.opensearch.client.opensearch.core.SearchResponse;
import org.opensearch.client.opensearch.core.search.Hit;
import com.jobsearch.domain.model.JobDocument;
import com.jobsearch.domain.repository.JobElasticsearchRepository;
import com.jobsearch.web.dto.response.JobCardDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.tika.Tika;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Slf4j
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name = "search.provider", havingValue = "opensearch")
@Service
@RequiredArgsConstructor
public class OpenSearchResumeMatchingService implements ResumeMatchingService {

    private final OpenSearchClient client;
    private final JobElasticsearchRepository jobRepository;
    private final EmbeddingService embeddingService;
    private final Tika tika = new Tika();

    @Value("${elasticsearch.index-alias:jobs}")
    private String indexAlias;

    /**
     * Parses uploaded Resume PDF/DOCX, converts to a dense vector, and finds top matching jobs via Elasticsearch kNN.
     */
    public List<JobCardDto> matchResumeToJobs(
            MultipartFile resumeFile,
            Integer minSalary,
            Boolean visaRequired,
            int limit
    ) throws Exception {
        String parsedText;
        try (InputStream is = resumeFile.getInputStream()) {
            parsedText = tika.parseToString(is);
        }

        if (parsedText == null || parsedText.isBlank()) {
            log.warn("Resume parsing produced empty text");
            return Collections.emptyList();
        }

        log.info("Successfully parsed resume [{}], extracted {} characters of text",
                resumeFile.getOriginalFilename(), parsedText.length());

        return matchTextToJobs(parsedText, minSalary, visaRequired, limit);
    }

    /**
     * Matches raw resume text against jobs in Elasticsearch via kNN.
     */
    public List<JobCardDto> matchTextToJobs(
            String resumeText,
            Integer minSalary,
            Boolean visaRequired,
            int limit
    ) throws IOException {
        List<Float> resumeEmbedding = embeddingService.generateEmbedding(resumeText);

        List<Query> filterClauses = new ArrayList<>();
        filterClauses.add(Query.of(q -> q.term(t -> t.field("is_active").value(org.opensearch.client.opensearch._types.FieldValue.of(true)))));

        if (minSalary != null) {
            filterClauses.add(Query.of(q -> q
                    .range(n -> n
                            .field("salary.min")
                            .gte(org.opensearch.client.json.JsonData.of(minSalary))
                    )
            ));
        }

        if (Boolean.TRUE.equals(visaRequired)) {
            filterClauses.add(Query.of(q -> q.term(t -> t.field("visa_sponsored").value(org.opensearch.client.opensearch._types.FieldValue.of(true)))));
        }

        SearchResponse<JobDocument> response = client.search(s -> s
                .index(indexAlias)
                .size(limit)
                .query(vectorQuery(resumeEmbedding, limit, filterClauses)),
                JobDocument.class
        );

        return mapHitsToJobCards(response);
    }

    /**
     * Finds Similar Jobs based on the selected job's dense vector embedding.
     */
    public List<JobCardDto> findSimilarJobs(String jobId, int limit) throws IOException {
        Optional<JobDocument> targetJobOpt = jobRepository.findById(jobId);
        if (targetJobOpt.isEmpty()) {
            log.warn("Job not found with id: {}", jobId);
            return Collections.emptyList();
        }

        JobDocument targetJob = targetJobOpt.get();
        List<Float> jobVector = targetJob.getEmbedding();
        if (jobVector == null || jobVector.isEmpty()) {
            jobVector = embeddingService.generateEmbedding(targetJob.getTitle() + " " + targetJob.getDescription());
        }

        // Filter: active jobs, excluding self
        List<Query> filterClauses = List.of(
                Query.of(q -> q.term(t -> t.field("is_active").value(org.opensearch.client.opensearch._types.FieldValue.of(true)))),
                Query.of(q -> q.bool(b -> b.mustNot(mn -> mn.term(t -> t.field("id").value(org.opensearch.client.opensearch._types.FieldValue.of(jobId))))))
        );

        List<Float> finalVector = jobVector;
        SearchResponse<JobDocument> response = client.search(s -> s
                .index(indexAlias)
                .size(limit)
                .query(vectorQuery(finalVector, limit, filterClauses)),
                JobDocument.class
        );

        return mapHitsToJobCards(response);
    }

    private Query vectorQuery(List<Float> vector, int limit, List<Query> filters) {
        float[] values = new float[vector.size()];
        for (int i = 0; i < values.length; i++) values[i] = vector.get(i);
        Query filter = Query.of(q -> q.bool(b -> b.filter(filters)));
        return Query.of(q -> q.knn(k -> k.field("embedding").vector(values).k(limit).filter(filter)));
    }

    private List<JobCardDto> mapHitsToJobCards(SearchResponse<JobDocument> response) {
        List<JobCardDto> list = new ArrayList<>();
        for (Hit<JobDocument> hit : response.hits().hits()) {
            JobDocument doc = hit.source();
            if (doc != null) {
                list.add(JobCardDto.builder()
                        .id(doc.getId())
                        .title(doc.getTitle())
                        .company(doc.getCompany())
                        .description(doc.getDescription())
                        .skills(doc.getSkills())
                        .location(doc.getLocation())
                        .workplaceType(doc.getWorkplaceType())
                        .employmentType(doc.getEmploymentType())
                        .experienceLevel(doc.getExperienceLevel())
                        .salary(doc.getSalary())
                        .visaSponsored(doc.getVisaSponsored())
                        .postedAt(doc.getPostedAt())
                        .score(hit.score() != null ? Math.round(hit.score() * 10000.0) / 10000.0 : null)
                        .build());
            }
        }
        return list;
    }
}
