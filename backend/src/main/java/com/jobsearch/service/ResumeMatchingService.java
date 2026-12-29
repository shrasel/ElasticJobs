package com.jobsearch.service;

import com.jobsearch.web.dto.response.JobCardDto;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.List;
public interface ResumeMatchingService { List<JobCardDto> matchResumeToJobs(MultipartFile file, Integer salary, Boolean visa, int limit) throws Exception; List<JobCardDto> matchTextToJobs(String text, Integer salary, Boolean visa, int limit) throws IOException; List<JobCardDto> findSimilarJobs(String id, int limit) throws IOException; }
