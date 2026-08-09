package com.findmejob.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(
        name = "job_listings",
        indexes = {
                @Index(name = "idx_job_listings_posted_date", columnList = "posted_date"),
                @Index(name = "idx_job_listings_category", columnList = "category")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class JobListing {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "external_job_id", nullable = false, unique = true, length = 100)
    private String externalJobId;

    @Column(nullable = false, length = 500)
    private String title;

    @Column(name = "company_name", length = 255)
    private String companyName;

    @Column(length = 255)
    private String location;

    @Column(length = 255)
    private String category;

    @Enumerated(EnumType.STRING)
    @Column(name = "job_type", length = 20)
    private JobType jobType;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "posted_date")
    private Instant postedDate;

    @Column(name = "apply_url", length = 1000)
    private String applyUrl;

    // Adzuna only populates salary for a minority of India listings; null means the
    // posting didn't provide one (shown as "Not provided" in the UI), not a parsing failure.
    @Column(name = "salary_min")
    private Integer salaryMin;

    @Column(name = "salary_max")
    private Integer salaryMax;

    // Adzuna's API has no structured experience field; extracted with a simple regex
    // heuristic over the description (rule-based, same spirit as resume skill matching).
    // Null means no experience mention was found, not that 0 years are required.
    @Column(name = "min_experience_years")
    private Integer minExperienceYears;
}
