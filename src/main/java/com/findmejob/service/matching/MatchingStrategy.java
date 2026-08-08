package com.findmejob.service.matching;

import com.findmejob.entity.JobListing;
import com.findmejob.entity.UserPreference;

/**
 * Strategy interface for scoring how well a job fits a user's preferences. Kept as an
 * interface so the current rule-based keyword scorer can later be swapped for an
 * ML-based scorer (e.g. embedding similarity) without touching MatchService or the API.
 */
public interface MatchingStrategy {

    double score(UserPreference pref, JobListing job);
}
