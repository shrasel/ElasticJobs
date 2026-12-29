package com.jobsearch.service;

import com.jobsearch.domain.model.Skill;
import com.jobsearch.web.dto.response.JobCardDto;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ResumeInsightsTest {
    @Test
    void reportsExactSkillAndExperienceMentionsAndKeepsSearchOrderForTies() {
        JobCardDto a = JobCardDto.builder().title("First").experienceLevel("SENIOR").skills(List.of(Skill.builder().name("Java").build())).build();
        JobCardDto b = JobCardDto.builder().title("Second").skills(List.of(Skill.builder().name("JavaScript").build())).build();
        JobCardDto c = JobCardDto.builder().title("Third").skills(List.of(Skill.builder().name("Java").build())).build();
        var result = ResumeInsights.annotate(new ArrayList<>(List.of(a, b, c)), "Senior Java developer");
        assertEquals(List.of(a, c, b), result);
        assertEquals(List.of("Java"), a.getMatchedSkills());
        assertEquals("SENIOR", a.getMatchedExperience());
        assertTrue(b.getMatchedSkills().isEmpty());
    }
}
