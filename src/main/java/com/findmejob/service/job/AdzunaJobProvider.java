package com.findmejob.service.job;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.findmejob.config.AdzunaProperties;
import com.findmejob.dto.JobListingDto;
import com.findmejob.entity.JobType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * JobProvider backed by the Adzuna job search API. All Adzuna-specific parsing lives
 * here so the rest of the app only ever depends on the JobProvider interface / JobListingDto.
 *
 * <p>Uses {@link HttpClient} directly rather than Spring's {@code RestTemplate}: Adzuna's
 * API sits behind bot-protection that silently returns 200 + empty results (not an error)
 * when the request comes through RestTemplate/JdkClientHttpRequestFactory, regardless of
 * the underlying TLS stack - but succeeds for an unwrapped {@link HttpClient} call with an
 * identical URL. The plain client avoids whatever fingerprint RestTemplate adds.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdzunaJobProvider implements JobProvider {

    private final AdzunaProperties adzunaProperties;
    private final ObjectMapper objectMapper;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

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
        log.debug("Adzuna request URL: {}", url);
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                log.warn("Adzuna returned HTTP {} for term '{}'", response.statusCode(), searchTerm);
                return jobs;
            }

            JsonNode root = objectMapper.readTree(response.body());
            if (!root.has("results")) {
                log.warn("Adzuna response for term '{}' had no 'results' field", searchTerm);
                return jobs;
            }
            for (JsonNode node : root.get("results")) {
                jobs.add(mapToDto(node));
            }
            log.info("Adzuna returned {} results for term '{}'", jobs.size(), searchTerm);
        } catch (Exception e) {
            log.warn("Failed to fetch jobs from Adzuna for term '{}': {}", searchTerm, e.toString());
        }
        return jobs;
    }

    // "3+ years experience", "2-4 years of experience"
    private static final Pattern EXPERIENCE_PATTERN = Pattern.compile(
            "(\\d{1,2})\\s*\\+?\\s*(?:-|to)?\\s*(?:\\d{1,2})?\\s*years?\\s*(?:of\\s*)?(?:experience|exp\\b)",
            Pattern.CASE_INSENSITIVE);

    // Reversed phrasing: "Experience: 3-5 years", "Experience required: 2 years" - the label
    // comes before the number instead of after it, which the pattern above never matches.
    private static final Pattern EXPERIENCE_LABEL_FIRST_PATTERN = Pattern.compile(
            "experience\\s*(?:required)?\\s*:?\\s*(\\d{1,2})\\s*(?:[-–]|to)?\\s*(?:\\d{1,2})?\\s*\\+?\\s*years?",
            Pattern.CASE_INSENSITIVE);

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
        Integer salaryMin = intOrNull(node, "salary_min");
        Integer salaryMax = intOrNull(node, "salary_max");
        Integer minExperienceYears = extractMinExperienceYears(description);

        return new JobListingDto(externalId, title, companyName, locationName, category,
                jobType, description, postedDate, applyUrl, salaryMin, salaryMax, minExperienceYears);
    }

    /**
     * Adzuna's search API has no structured "years of experience" field, so this pulls a
     * rough estimate from the free-text description via regex - checking both common
     * phrasings ("3+ years experience" and the reversed "Experience: 3-5 years"). Rule-based
     * and best-effort, same spirit as the resume skill matcher - returns null (shown as
     * "Not provided") rather than guessing 0 when neither pattern is found.
     */
    private Integer extractMinExperienceYears(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }
        Integer fromNumberFirst = firstMatch(EXPERIENCE_PATTERN, description);
        if (fromNumberFirst != null) {
            return fromNumberFirst;
        }
        return firstMatch(EXPERIENCE_LABEL_FIRST_PATTERN, description);
    }

    private Integer firstMatch(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            try {
                return Integer.parseInt(matcher.group(1));
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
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

    private Integer intOrNull(JsonNode node, String field) {
        if (node == null) {
            return null;
        }
        JsonNode value = node.get(field);
        return (value == null || value.isNull()) ? null : value.asInt();
    }
}
