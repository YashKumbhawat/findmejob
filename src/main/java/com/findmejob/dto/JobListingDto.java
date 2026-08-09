package com.findmejob.dto;

import com.findmejob.entity.JobType;

import java.time.Instant;

/**
 * Transport object for job data fetched from an external provider (e.g. Adzuna).
 * Kept decoupled from the JobListing JPA entity so provider payload shape changes
 * don't ripple into persistence, and so new providers can be swapped in without
 * touching persistence code.
 */
public record JobListingDto(
        String externalJobId,
        String title,
        String companyName,
        String location,
        String category,
        JobType jobType,
        String description,
        Instant postedDate,
        String applyUrl,
        Integer salaryMin,
        Integer salaryMax,
        Integer minExperienceYears
) {
}
