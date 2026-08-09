package com.findmejob.config;

import com.findmejob.entity.JobListing;
import com.findmejob.entity.JobType;
import com.findmejob.repository.JobListingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Seeds sample job listings when running locally against H2, so the matching/ranking
 * pipeline and UI can be exercised without depending on the external Adzuna API.
 * Never runs against the real (MySQL) profile. Salary/experience are deliberately left
 * null on some entries to exercise the "Not provided" UI fallback.
 */
@Profile("h2")
@Component
@RequiredArgsConstructor
public class DevJobSeeder implements CommandLineRunner {

    private final JobListingRepository jobListingRepository;

    @Override
    public void run(String... args) {
        if (jobListingRepository.count() > 0) {
            return;
        }

        seed("seed-1", "Backend Developer", "Accenture", "Bangalore", "IT Jobs", JobType.FULL_TIME,
                "We are looking for a Backend Developer with strong Java and Spring Boot experience. "
                        + "Hands-on with MySQL, REST APIs, and microservices. 0-2 years experience welcome.",
                "https://example.com/jobs/seed-1", 0, 0, 400000, 700000);

        seed("seed-2", "Java Spring Boot Developer", "Infosys", "Bangalore", "IT Jobs", JobType.FULL_TIME,
                "Java, Spring Boot, Spring Security, Hibernate, MySQL. Build and maintain REST APIs for "
                        + "enterprise applications. Git and CI/CD experience a plus.",
                "https://example.com/jobs/seed-2", 1, null, null, null);

        seed("seed-3", "Software Engineer - Backend", "Flipkart", "Bangalore", "IT Jobs", JobType.FULL_TIME,
                "Design and build scalable backend systems using Java, Spring Boot, and MySQL. "
                        + "Experience with system design and data structures and algorithms expected.",
                "https://example.com/jobs/seed-3", 2, 2, 900000, 1500000);

        seed("seed-4", "Frontend Developer - React", "Zomato", "Mumbai", "IT Jobs", JobType.FULL_TIME,
                "React, JavaScript, CSS. Build user-facing features for our consumer app. "
                        + "No backend experience required.",
                "https://example.com/jobs/seed-4", 3, 0, 500000, null);

        seed("seed-5", "Java Developer", "TCS", "Pune", "IT Jobs", JobType.CONTRACT,
                "Core Java, Spring, Hibernate, SQL. Maintain and extend internal enterprise applications. "
                        + "Docker and Kubernetes knowledge is a bonus.",
                "https://example.com/jobs/seed-5", 4, null, null, null);

        seed("seed-6", "DevOps Engineer", "Wipro", "Hyderabad", "IT Jobs", JobType.FULL_TIME,
                "AWS, Kubernetes, CI/CD, Linux. Manage cloud infrastructure and deployment pipelines.",
                "https://example.com/jobs/seed-6", 5, 3, null, null);

        seed("seed-7", "Backend Engineer (Node.js)", "Swiggy", "Bangalore", "IT Jobs", JobType.FULL_TIME,
                "Node.js, MongoDB, REST APIs, microservices. Build and scale backend services for food delivery.",
                "https://example.com/jobs/seed-7", 6, 1, 700000, 1100000);

        seed("seed-8", "Senior Java Backend Developer", "Amazon", "Bangalore", "IT Jobs", JobType.FULL_TIME,
                "Java, Spring Boot, MySQL, AWS, system design, microservices, REST API, Kafka, Redis. "
                        + "5+ years experience in backend systems at scale.",
                "https://example.com/jobs/seed-8", 7, 5, 2500000, 4000000);
    }

    private void seed(String externalId, String title, String company, String location, String category,
            JobType jobType, String description, String applyUrl, int daysAgo,
            Integer minExperienceYears, Integer salaryMin, Integer salaryMax) {
        JobListing listing = JobListing.builder()
                .externalJobId(externalId)
                .title(title)
                .companyName(company)
                .location(location)
                .category(category)
                .jobType(jobType)
                .description(description)
                .postedDate(Instant.now().minus(daysAgo, ChronoUnit.DAYS))
                .applyUrl(applyUrl)
                .minExperienceYears(minExperienceYears)
                .salaryMin(salaryMin)
                .salaryMax(salaryMax)
                .build();
        jobListingRepository.save(listing);
    }
}
