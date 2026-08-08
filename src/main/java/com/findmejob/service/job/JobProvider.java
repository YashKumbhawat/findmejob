package com.findmejob.service.job;

import com.findmejob.dto.JobListingDto;

import java.util.List;

/**
 * Abstraction over an external job listings data source. Swapping providers (Adzuna,
 * LinkedIn, Indeed, ...) only requires a new implementation - ingestion and matching
 * code depend on this interface, never on a concrete HTTP client.
 */
public interface JobProvider {

    List<JobListingDto> fetchJobs(String searchTerm, String location, int page);
}
