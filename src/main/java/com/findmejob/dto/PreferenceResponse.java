package com.findmejob.dto;

import java.util.List;

public record PreferenceResponse(
        String preferredRole,
        String preferredLocation,
        int minExperience,
        int salaryExpectation,
        List<String> skills
) {
}
