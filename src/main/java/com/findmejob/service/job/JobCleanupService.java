package com.findmejob.service.job;

import com.findmejob.repository.JobListingRepository;
import com.findmejob.repository.MatchRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Purges job listings (and their matches) older than the configured retention window.
 * Without this, ingestion running hourly forever would grow job_listings unbounded -
 * a real concern given Render's free Postgres tier has a storage cap.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class JobCleanupService {

    private final JobListingRepository jobListingRepository;
    private final MatchRepository matchRepository;

    @Value("${cleanup.retention-days}")
    private int retentionDays;

    @Scheduled(cron = "${cleanup.cron}")
    @Transactional
    public void purgeStaleJobs() {
        Instant cutoff = Instant.now().minus(retentionDays, ChronoUnit.DAYS);
        int matchesDeleted = matchRepository.deleteByJobPostedDateBefore(cutoff);
        int jobsDeleted = jobListingRepository.deleteByPostedDateBefore(cutoff);
        log.info("Cleanup: removed {} job listing(s) posted before {} days ago ({} associated match(es) removed first)",
                jobsDeleted, retentionDays, matchesDeleted);
    }
}
