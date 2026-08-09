package com.findmejob.service;

import com.findmejob.dto.PreferenceRequest;
import com.findmejob.dto.PreferenceResponse;
import com.findmejob.entity.Skill;
import com.findmejob.entity.User;
import com.findmejob.entity.UserPreference;
import com.findmejob.exception.ResourceNotFoundException;
import com.findmejob.repository.SkillRepository;
import com.findmejob.repository.UserPreferenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PreferenceService {

    private final UserPreferenceRepository userPreferenceRepository;
    private final SkillRepository skillRepository;
    private final CurrentUserService currentUserService;

    @Transactional
    public PreferenceResponse upsertPreferences(PreferenceRequest request) {
        User user = currentUserService.getCurrentUser();

        UserPreference preference = userPreferenceRepository.findByUserId(user.getId())
                .orElseGet(() -> UserPreference.builder().user(user).build());

        preference.setPreferredRoles(request.preferredRoles() != null ? request.preferredRoles() : List.of());
        preference.setPreferredLocations(request.preferredLocations() != null ? request.preferredLocations() : List.of());
        preference.setMinExperience(request.minExperience());
        preference.setSalaryExpectation(request.salaryExpectation());
        userPreferenceRepository.save(preference);

        // Skills are attached to the User (normalized user_skills join table), not the
        // preference row - see UserPreference.getSkills() which delegates to user.getSkills().
        if (request.skills() != null) {
            Set<Skill> resolvedSkills = request.skills().stream()
                    .filter(name -> name != null && !name.isBlank())
                    .map(this::findOrCreateSkill)
                    .collect(Collectors.toCollection(HashSet::new));
            user.setSkills(resolvedSkills);
        }

        return toResponse(preference, user);
    }

    @Transactional(readOnly = true)
    public PreferenceResponse getPreferences() {
        User user = currentUserService.getCurrentUser();
        UserPreference preference = userPreferenceRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("No preferences set for this user yet"));
        return toResponse(preference, user);
    }

    private Skill findOrCreateSkill(String name) {
        return skillRepository.findByNameIgnoreCase(name.trim())
                .orElseGet(() -> skillRepository.save(Skill.builder().name(name.trim()).build()));
    }

    private PreferenceResponse toResponse(UserPreference preference, User user) {
        List<String> skillNames = user.getSkills().stream()
                .map(Skill::getName)
                .sorted()
                .toList();
        return new PreferenceResponse(
                List.copyOf(preference.getPreferredRoles()),
                List.copyOf(preference.getPreferredLocations()),
                preference.getMinExperience(),
                preference.getSalaryExpectation(),
                skillNames
        );
    }
}
