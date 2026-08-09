package com.findmejob.service.matching;

import com.findmejob.entity.JobListing;
import com.findmejob.entity.Skill;
import com.findmejob.entity.UserPreference;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * Rule-based scorer with a strict priority order - Experience > Role > Skills > Salary >
 * Location - rather than a flat weighted sum. A flat sum (e.g. skills worth more raw points
 * than experience) let a job needing 2 years outrank one needing 0 for a user who explicitly
 * asked for 0, just because it happened to match more skill keywords. That's wrong: a
 * higher-priority criterion must never be outweighed by any combination of lower-priority
 * ones. Experience leads so a user can always see what they're actually qualified for first,
 * even if nothing else about a posting matches.
 *
 * <p>Each tier's weight is chosen so it strictly exceeds the sum of every weight below it
 * (51 > 25+15+6+3, 25 > 15+6+3, 15 > 6+3, 6 > 3), so the tiers sum to 100 while still
 * behaving like a lexicographic (Experience, Role, Skills, Salary, Location) sort when
 * compared as a single number - no separate sort key needed, and the score still reads as
 * a normal 0-100 "how good a fit" percentage.
 *
 * <p>Missing data is treated as neutral (0.5), not disqualifying: Adzuna leaves
 * salary/experience blank for most India listings, and a user who hasn't set a role/location
 * preference shouldn't have that tier count against every job.
 */
@Component
public class KeywordMatchingStrategy implements MatchingStrategy {

    private static final double EXPERIENCE_WEIGHT = 51;
    private static final double ROLE_WEIGHT = 25;
    private static final double SKILLS_WEIGHT = 15;
    private static final double SALARY_WEIGHT = 6;
    private static final double LOCATION_WEIGHT = 3;

    @Override
    public double score(UserPreference pref, JobListing job) {
        return explain(pref, job).totalScore();
    }

    /** Exposes the per-criterion breakdown so the UI can show why a job ranked where it did. */
    public MatchBreakdown explain(UserPreference pref, JobListing job) {
        Boolean roleMatch = hasPreference(pref.getPreferredRoles()) ? matchesAny(pref.getPreferredRoles(), job.getTitle()) : null;
        ExperienceFit experienceFit = experienceFit(pref, job);
        Double skillFraction = pref.getSkills().isEmpty() ? null : skillMatchFraction(pref, job);
        SalaryFit salaryFit = salaryFit(pref, job);
        Boolean locationMatch = hasPreference(pref.getPreferredLocations()) ? matchesLocation(pref.getPreferredLocations(), job.getLocation()) : null;

        double total = 0;
        total += EXPERIENCE_WEIGHT * experienceFit.componentValue();
        total += ROLE_WEIGHT * component(roleMatch);
        total += SKILLS_WEIGHT * (skillFraction != null ? skillFraction : 0);
        total += SALARY_WEIGHT * salaryFit.componentValue();
        total += LOCATION_WEIGHT * component(locationMatch);

        return new MatchBreakdown(Math.min(total, 100), roleMatch, experienceFit, skillFraction, salaryFit, locationMatch);
    }

    private double component(Boolean matched) {
        return matched != null && matched ? 1.0 : 0.0;
    }

    private boolean hasPreference(List<String> values) {
        return values != null && values.stream().anyMatch(v -> v != null && !v.isBlank());
    }

    private double skillMatchFraction(UserPreference pref, JobListing job) {
        Set<Skill> skills = pref.getSkills();
        // Adzuna truncates description to a ~500-char preview, so the "Requirements: X, Y, Z"
        // section is frequently cut off before it appears. The title isn't truncated and
        // often names key skills directly (e.g. "Java Backend Developer"), so it's searched
        // too rather than relying on the description alone.
        String haystack = ((job.getTitle() != null ? job.getTitle() : "") + " "
                + (job.getDescription() != null ? job.getDescription() : "")).toLowerCase();
        if (haystack.isBlank()) {
            return 0;
        }
        long hits = skills.stream()
                .filter(skill -> haystack.contains(skill.getName().toLowerCase()))
                .count();
        return (double) hits / skills.size();
    }

    private boolean matchesAny(List<String> preferred, String jobTitle) {
        if (jobTitle == null) {
            return false;
        }
        String title = jobTitle.toLowerCase();
        return preferred.stream()
                .filter(value -> value != null && !value.isBlank())
                .anyMatch(value -> title.contains(value.toLowerCase()));
    }

    private boolean matchesLocation(List<String> preferred, String jobLocation) {
        if (jobLocation == null) {
            return false;
        }
        // Adzuna locations are often hierarchical ("Bangalore, Karnataka"), so a preference
        // of just "Bangalore" should match rather than requiring an exact full-string match.
        String location = jobLocation.toLowerCase();
        return preferred.stream()
                .filter(value -> value != null && !value.isBlank())
                .anyMatch(value -> location.contains(value.toLowerCase()));
    }

    private ExperienceFit experienceFit(UserPreference pref, JobListing job) {
        if (job.getMinExperienceYears() == null) {
            return ExperienceFit.UNKNOWN;
        }
        return pref.getMinExperience() >= job.getMinExperienceYears() ? ExperienceFit.MEETS : ExperienceFit.BELOW_REQUIREMENT;
    }

    private SalaryFit salaryFit(UserPreference pref, JobListing job) {
        Integer effectiveSalary = job.getSalaryMax() != null ? job.getSalaryMax() : job.getSalaryMin();
        if (effectiveSalary == null || pref.getSalaryExpectation() <= 0) {
            return SalaryFit.UNKNOWN;
        }
        return effectiveSalary >= pref.getSalaryExpectation() ? SalaryFit.MEETS : SalaryFit.BELOW_EXPECTATION;
    }

    public enum ExperienceFit {
        MEETS(1.0), UNKNOWN(0.5), BELOW_REQUIREMENT(0.0);

        private final double componentValue;

        ExperienceFit(double componentValue) {
            this.componentValue = componentValue;
        }

        public double componentValue() {
            return componentValue;
        }
    }

    public enum SalaryFit {
        MEETS(1.0), UNKNOWN(0.5), BELOW_EXPECTATION(0.0);

        private final double componentValue;

        SalaryFit(double componentValue) {
            this.componentValue = componentValue;
        }

        public double componentValue() {
            return componentValue;
        }
    }

    public record MatchBreakdown(
            double totalScore,
            Boolean roleMatch,
            ExperienceFit experienceFit,
            Double skillMatchFraction,
            SalaryFit salaryFit,
            Boolean locationMatch
    ) {
    }
}
