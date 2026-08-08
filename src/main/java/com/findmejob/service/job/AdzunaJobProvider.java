package com.findmejob.service.job;

import com.fasterxml.jackson.databind.JsonNode;
import com.findmejob.config.AdzunaProperties;
import com.findmejob.dto.JobListingDto;
import com.findmejob.entity.JobType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * JobProvider backed by the Adzuna job search API. All Adzuna-specific parsing lives
 * here so the rest of the app only ever depends on the JobProvider interface / JobListingDto.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdzunaJobProvider implements JobProvider {

    private final RestTemplate restTemplate;
    private final AdzunaProperties adzunaProperties;

    @Override
    public List<JobListingDto> fetchJobs(String searchTerm, String location, int page) {
        String url = UriComponentsBuilder
                .fromUriString(adzunaProperties.baseUrl() + "/" + adzunaProperties.country() + "/search/" + page)
                .queryParam("app_id", adzunaProperties.appId())
                .queryParam("app_key", adzunaProperties.appKey())
                .queryParam("what", searchTerm)
                .queryParam("where", location)
                .queryParam("sort_by", "date")
                .queryParam("results_per_page", adzunaProperties.resultsPerPage())
                .toUriString();

        List<JobListingDto> jobs = new ArrayList<>();
        try {
            JsonNode root = restTemplate.getForObject(url, JsonNode.class);
            if (root == null || !root.has("results")) {
                return jobs;
            }
            for (JsonNode node : root.get("results")) {
                jobs.add(mapToDto(node));
            }
        } catch (Exception e) {
            log.warn("Failed to fetch jobs from Adzuna for term '{}': {}", searchTerm, e.getMessage());
        }
        return jobs;
    }

    private JobListingDto mapToDto(JsonNode node) {
        String externalId = textOrNull(node, "id");
        String title = textOrNull(node, "title");
        String companyName = textOrNull(node.path("company"), "display_name");
        String locationName = textOrNull(node.path("location"), "display_name");
        String category = textOrNull(node.path("category"), "label");
        String description = textOrNull(node, "description");
        String applyUrl = textOrNull(node, "redirect_url");
        JobType jobType = mapJobType(textOrNull(node, "contract_time"));
        Instant postedDate = parseInstant(textOrNull(node, "created"));

        return new JobListingDto(externalId, title, companyName, locationName, category,
                jobType, description, postedDate, applyUrl);
    }

    private JobType mapJobType(String contractTime) {
        if (contractTime == null) {
            return JobType.UNKNOWN;
        }
        return switch (contractTime.toLowerCase()) {
            case "full_time" -> JobType.FULL_TIME;
            case "part_time" -> JobType.PART_TIME;
            default -> JobType.UNKNOWN;
        };
    }

    private Instant parseInstant(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private String textOrNull(JsonNode node, String field) {
        if (node == null) {
            return null;
        }
        JsonNode value = node.get(field);
        return (value == null || value.isNull()) ? null : value.asText();
    }
}
