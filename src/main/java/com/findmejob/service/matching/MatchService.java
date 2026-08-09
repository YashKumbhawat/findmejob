package com.findmejob.service.matching;

import com.findmejob.dto.MatchBreakdownDto;
import com.findmejob.dto.MatchDto;
import com.findmejob.dto.PagedResponse;
import com.findmejob.entity.JobListing;
import com.findmejob.entity.Match;
import com.findmejob.entity.MatchStatus;
import com.findmejob.entity.User;
import com.findmejob.entity.UserPreference;
import com.findmejob.exception.ResourceNotFoundException;
import com.findmejob.repository.JobListingRepository;
import com.findmejob.repository.MatchRepository;
import com.findmejob.repository.UserPreferenceRepository;
import com.findmejob.service.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MatchService {

    private final CurrentUserService currentUserService;
    private final UserPreferenceRepository userPreferenceRepository;
    private final JobListingRepository jobListingRepository;
    private final MatchRepository matchRepository;
    private final MatchingStrategy matchingStrategy;

    // Injected concretely (not just via the MatchingStrategy interface) purely to expose a
    // per-criterion breakdown for the UI. Scoring/persistence still goes through the
    // interface, so a future ML-based strategy doesn't need to implement explain().
    private final KeywordMatchingStrategy explainableStrategy;

    /**
     * Recomputes/upserts Match rows for the current user against all known job listings,
     * then returns a ranked, paginated view. Recomputing on read keeps scores fresh as
     * new jobs are ingested, without needing a separate background job per user.
     */
    @Transactional
    public PagedResponse<MatchDto> getRankedMatches(int page, int size) {
        User user = currentUserService.getCurrentUser();
        UserPreference preference = userPreferenceRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Set your preferences before viewing matches"));

        List<JobListing> jobs = jobListingRepository.findAll();
        for (JobListing job : jobs) {
            double score = matchingStrategy.score(preference, job);

            Match match = matchRepository.findByUserIdAndJobId(user.getId(), job.getId())
                    .orElseGet(() -> Match.builder()
                            .user(user)
                            .job(job)
                            .matchStatus(MatchStatus.PENDING)
                            .build());
            match.setMatchScore(score);
            match.setMatchedAt(Instant.now());
            matchRepository.save(match);
        }

        Pageable pageable = PageRequest.of(page, size);
        Page<Match> matchPage = matchRepository.findRankedByUserId(user.getId(), pageable);

        List<MatchDto> content = matchPage.getContent().stream()
                .map(match -> toDto(match, preference))
                .toList();

        return new PagedResponse<>(content, matchPage.getNumber(), matchPage.getSize(),
                matchPage.getTotalElements(), matchPage.getTotalPages());
    }

    /** Lets a user manually mark a job as viewed/applied/dismissed instead of it staying PENDING forever. */
    @Transactional
    public MatchDto updateStatus(Long jobId, MatchStatus status) {
        User user = currentUserService.getCurrentUser();
        Match match = matchRepository.findByUserIdAndJobId(user.getId(), jobId)
                .orElseThrow(() -> new ResourceNotFoundException("No match found for this job"));
        match.setMatchStatus(status);
        matchRepository.save(match);

        UserPreference preference = userPreferenceRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Set your preferences before viewing matches"));
        return toDto(match, preference);
    }

    private MatchDto toDto(Match match, UserPreference preference) {
        JobListing job = match.getJob();
        KeywordMatchingStrategy.MatchBreakdown breakdown = explainableStrategy.explain(preference, job);
        MatchBreakdownDto breakdownDto = new MatchBreakdownDto(
                breakdown.roleMatch(),
                breakdown.experienceFit().name(),
                breakdown.skillMatchFraction() != null ? (int) Math.round(breakdown.skillMatchFraction() * 100) : null,
                breakdown.salaryFit().name(),
                breakdown.locationMatch()
        );

        return new MatchDto(
                job.getId(),
                job.getTitle(),
                job.getCompanyName(),
                job.getLocation(),
                match.getMatchScore(),
                job.getApplyUrl(),
                match.getMatchStatus(),
                job.getMinExperienceYears(),
                job.getSalaryMin(),
                job.getSalaryMax(),
                breakdownDto
        );
    }
}
