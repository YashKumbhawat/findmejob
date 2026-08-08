package com.findmejob.controller;

import com.findmejob.dto.ResumeSkillsResponse;
import com.findmejob.service.ResumeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/resume")
@RequiredArgsConstructor
public class ResumeController {

    private final ResumeService resumeService;

    @PostMapping
    public ResumeSkillsResponse upload(@RequestParam("file") MultipartFile file) {
        return resumeService.extractSuggestedSkills(file);
    }
}
