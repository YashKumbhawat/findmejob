package com.findmejob.repository;

import com.findmejob.entity.Match;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface MatchRepository extends JpaRepository<Match, Long> {

    Optional<Match> findByUserIdAndJobId(Long userId, Long jobId);

    @Query("SELECT m FROM Match m WHERE m.user.id = :userId ORDER BY m.matchScore DESC, m.job.postedDate DESC")
    Page<Match> findRankedByUserId(@Param("userId") Long userId, Pageable pageable);

    // Must run before deleteByPostedDateBefore on JobListingRepository - matches hold a
    // plain FK to job_listings (no cascade configured), so the job row can't be deleted
    // while a match still references it.
    @Modifying
    @Query("DELETE FROM Match m WHERE m.job.postedDate < :cutoff")
    int deleteByJobPostedDateBefore(@Param("cutoff") Instant cutoff);
}
