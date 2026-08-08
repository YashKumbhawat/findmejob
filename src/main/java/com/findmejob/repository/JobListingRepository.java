package com.findmejob.repository;

import com.findmejob.entity.JobListing;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface JobListingRepository extends JpaRepository<JobListing, Long> {

    boolean existsByExternalJobId(String externalJobId);

    Optional<JobListing> findByExternalJobId(String externalJobId);
}
