package com.findmejob.dto;

import java.util.List;

public record PreferenceResponse(
        List<String> preferredRoles,
        List<String> preferredLocations,
        int minExperience,
        int salaryExpectation,
        List<String> skills
) {
}
