package com.findmejob.dto;

/**
 * Per-criterion explanation of why a job scored the way it did, in priority order
 * (role > experience > skills > salary > location). Each field is {@code null} when the
 * user hasn't set a preference for that criterion, so the UI can distinguish "didn't match"
 * from "wasn't checked".
 */
public record MatchBreakdownDto(
        Boolean roleMatch,
        String experienceFit,
        Integer skillMatchPercent,
        String salaryFit,
        Boolean locationMatch
) {
}
