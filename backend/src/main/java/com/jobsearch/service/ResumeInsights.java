package com.jobsearch.service;

import com.jobsearch.domain.model.Skill;
import com.jobsearch.web.dto.response.JobCardDto;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** A transparent heuristic: exact listed-skill mentions, then vector search order. */
final class ResumeInsights {
    private ResumeInsights() {}

    static List<JobCardDto> annotate(List<JobCardDto> jobs, String text) {
        String normalized = text.toLowerCase(Locale.ROOT);
        for (JobCardDto job : jobs) {
            List<String> found = new ArrayList<>();
            if (job.getSkills() != null) for (Skill skill : job.getSkills()) {
                if (skill == null || skill.getName() == null || skill.getName().isBlank()) continue;
                String name = skill.getName().trim();
                Pattern mention = Pattern.compile("(?<![\\p{L}\\p{N}])" + Pattern.quote(name.toLowerCase(Locale.ROOT)) + "(?![\\p{L}\\p{N}])");
                if (mention.matcher(normalized).find() && !found.contains(name)) found.add(name);
            }
            job.setMatchedSkills(found);
            String experience = job.getExperienceLevel();
            if (experience != null && Pattern.compile("(?<![\\p{L}\\p{N}])" + Pattern.quote(experience.toLowerCase(Locale.ROOT)) + "(?![\\p{L}\\p{N}])").matcher(normalized).find()) {
                job.setMatchedExperience(experience);
            }
        }
        // List.sort is stable, retaining the search engine order for equal counts.
        jobs.sort(Comparator.comparingInt((JobCardDto j) -> j.getMatchedSkills().size()).reversed());
        return jobs;
    }
}
