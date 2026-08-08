package com.findmejob.service.matching;

import com.findmejob.entity.JobListing;
import com.findmejob.entity.UserPreference;
import org.springframework.stereotype.Component;

/**
 * Rule-based scorer: +10 per matched skill keyword found in the job description,
 * +20 if the job title contains the preferred role, +15 if the location matches exactly
 * (case-insensitive). Deliberately simple and explainable - a placeholder for a future
 * ML-based ranking model behind the same MatchingStrategy interface.
 */
@Component
public class KeywordMatchingStrategy implements MatchingStrategy {

    @Override
    public double score(UserPreference pref, JobListing job) {
        double score = 0;

        long skillHits = pref.getSkills().stream()
                .filter(skill -> job.getDescription() != null
                        && job.getDescription().toLowerCase().contains(skill.getName().toLowerCase()))
                .count();
        score += skillHits * 10;

        if (job.getTitle() != null && pref.getPreferredRole() != null
                && job.getTitle().toLowerCase().contains(pref.getPreferredRole().toLowerCase())) {
            score += 20;
        }

        if (job.getLocation() != null && pref.getPreferredLocation() != null
                && job.getLocation().equalsIgnoreCase(pref.getPreferredLocation())) {
            score += 15;
        }

        return score;
    }
}
