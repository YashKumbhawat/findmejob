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
}
