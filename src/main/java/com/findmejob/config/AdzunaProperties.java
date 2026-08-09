package com.findmejob.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "adzuna")
public record AdzunaProperties(
        String appId,
        String appKey,
        String baseUrl,
        String country,
        List<String> searchTerms,
        String location,
        int resultsPerPage,
        int pagesPerTerm
) {
}
