package com.jobsearch.service;

import com.jobsearch.web.dto.request.JobSearchRequest;
import com.jobsearch.web.dto.response.JobSearchResponse;
import java.io.IOException;
public interface JobSearchService { JobSearchResponse search(JobSearchRequest request) throws IOException; }
