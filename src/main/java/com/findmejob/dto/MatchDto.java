package com.findmejob.dto;

import com.findmejob.entity.MatchStatus;

public record MatchDto(
        Long jobId,
        String title,
        String companyName,
        String location,
        double score,
        String applyUrl,
        MatchStatus status,
        Integer minExperienceYears,
        Integer salaryMin,
        Integer salaryMax,
        MatchBreakdownDto breakdown
) {
}
