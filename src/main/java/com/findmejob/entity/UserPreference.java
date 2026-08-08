package com.findmejob.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Collections;
import java.util.Set;

@Entity
@Table(name = "user_preferences")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // One preference row per user (unique fk).
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "preferred_role")
    private String preferredRole;

    @Column(name = "preferred_location")
    private String preferredLocation;

    @Column(name = "min_experience")
    private int minExperience;

    @Column(name = "salary_expectation")
    private int salaryExpectation;

    /**
     * Skills live on the normalized User<->Skill join table (user_skills) rather than a
     * separate preference_skills table, since a user's skill set is a property of the
     * user, not of a particular preference snapshot. This delegates for convenience so
     * matching logic can read pref.getSkills() directly.
     */
    public Set<Skill> getSkills() {
        return user != null ? user.getSkills() : Collections.emptySet();
    }
}
