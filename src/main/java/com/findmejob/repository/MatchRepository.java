package com.findmejob.repository;

import com.findmejob.entity.Match;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface MatchRepository extends JpaRepository<Match, Long> {

    Optional<Match> findByUserIdAndJobId(Long userId, Long jobId);

    @Query("SELECT m FROM Match m WHERE m.user.id = :userId ORDER BY m.matchScore DESC, m.job.postedDate DESC")
    Page<Match> findRankedByUserId(@Param("userId") Long userId, Pageable pageable);
}
