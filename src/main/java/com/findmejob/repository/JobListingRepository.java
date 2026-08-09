package com.findmejob.repository;

import com.findmejob.entity.JobListing;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface JobListingRepository extends JpaRepository<JobListing, Long> {

    boolean existsByExternalJobId(String externalJobId);

    Optional<JobListing> findByExternalJobId(String externalJobId);

    @Modifying
    @Query("DELETE FROM JobListing j WHERE j.postedDate < :cutoff")
    int deleteByPostedDateBefore(@Param("cutoff") Instant cutoff);
}
