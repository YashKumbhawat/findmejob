package com.findmejob.controller;

import com.findmejob.dto.MatchDto;
import com.findmejob.dto.MatchStatusUpdateRequest;
import com.findmejob.dto.PagedResponse;
import com.findmejob.service.matching.MatchService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/matches")
@RequiredArgsConstructor
public class MatchController {

    private final MatchService matchService;

    @GetMapping
    public PagedResponse<MatchDto> getMatches(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return matchService.getRankedMatches(page, size);
    }

    @PutMapping("/{jobId}/status")
    public MatchDto updateStatus(@PathVariable Long jobId, @Valid @RequestBody MatchStatusUpdateRequest request) {
        return matchService.updateStatus(jobId, request.status());
    }
}
