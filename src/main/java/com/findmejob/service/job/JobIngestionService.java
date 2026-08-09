package com.findmejob.service.job;

import com.findmejob.config.AdzunaProperties;
import com.findmejob.dto.JobListingDto;
import com.findmejob.entity.JobListing;
import com.findmejob.repository.JobListingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/**
 * Periodically pulls new job listings from the configured JobProvider and persists any
 * that aren't already known (deduped by externalJobId). Batch/scheduled ingestion rather
 * than fetching synchronously on each user request keeps read paths fast and decouples
 * us from the external API's latency/rate limits.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class JobIngestionService {

    private final JobProvider jobProvider;
    private final JobListingRepository jobListingRepository;
    private final AdzunaProperties adzunaProperties;

    @Scheduled(cron = "${ingestion.cron}")
    public void ingestJobs() {
        int totalFetched = 0;
        int totalNew = 0;

        for (String term : adzunaProperties.searchTerms()) {
            for (int page = 1; page <= adzunaProperties.pagesPerTerm(); page++) {
                List<JobListingDto> jobs = jobProvider.fetchJobs(term, adzunaProperties.location(), page);
                totalFetched += jobs.size();

                for (JobListingDto dto : jobs) {
                    if (dto.externalJobId() == null || jobListingRepository.existsByExternalJobId(dto.externalJobId())) {
                        continue;
                    }
                    JobListing listing = JobListing.builder()
                            .externalJobId(dto.externalJobId())
                            .title(dto.title())
                            .companyName(dto.companyName())
                            .location(dto.location())
                            .category(dto.category())
                            .jobType(dto.jobType())
                            .description(dto.description())
                            .postedDate(dto.postedDate() != null ? dto.postedDate() : Instant.now())
                            .applyUrl(dto.applyUrl())
                            .salaryMin(dto.salaryMin())
                            .salaryMax(dto.salaryMax())
                            .minExperienceYears(dto.minExperienceYears())
                            .build();
                    jobListingRepository.save(listing);
                    totalNew++;
                }

                // Adzuna returns fewer than a full page on the last page of real results;
                // stop paginating a term once we hit that instead of wasting calls on empties.
                if (jobs.size() < adzunaProperties.resultsPerPage()) {
                    break;
                }
            }
        }

        log.info("Job ingestion complete: fetched={}, newlySaved={}", totalFetched, totalNew);
    }
}
