package com.findmejob.dto;

import jakarta.validation.constraints.Size;

import java.util.List;

public record PreferenceRequest(
        @Size(max = 3, message = "You can select up to 3 preferred roles") List<String> preferredRoles,
        @Size(max = 3, message = "You can select up to 3 preferred locations") List<String> preferredLocations,
        int minExperience,
        int salaryExpectation,
        List<String> skills
) {
}
