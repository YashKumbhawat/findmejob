package com.findmejob.controller;

import com.findmejob.dto.PreferenceRequest;
import com.findmejob.dto.PreferenceResponse;
import com.findmejob.service.PreferenceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/preferences")
@RequiredArgsConstructor
public class PreferenceController {

    private final PreferenceService preferenceService;

    @PutMapping
    public PreferenceResponse upsert(@Valid @RequestBody PreferenceRequest request) {
        return preferenceService.upsertPreferences(request);
    }

    @GetMapping
    public PreferenceResponse get() {
        return preferenceService.getPreferences();
    }
}
