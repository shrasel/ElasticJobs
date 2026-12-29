package com.jobsearch.domain.repository;

import com.jobsearch.domain.model.JobDocument;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
public interface JobElasticsearchRepository { void save(JobDocument job) throws IOException; void saveAll(List<JobDocument> jobs) throws IOException; Optional<JobDocument> findById(String id) throws IOException; boolean deleteById(String id) throws IOException; }
