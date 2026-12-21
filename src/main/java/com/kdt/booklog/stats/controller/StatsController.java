package com.kdt.booklog.stats.controller;

import com.kdt.booklog.stats.dto.ReadingStatsResponse;
import com.kdt.booklog.stats.service.StatsService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/members/me/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;

    @GetMapping
    public ReadingStatsResponse getStats(@AuthenticationPrincipal Long memberId,
                                         @RequestParam(required = false) @Min(2000) @Max(2100) Integer year) {
        int targetYear = (year != null) ? year : LocalDate.now().getYear();
        return statsService.getStats(memberId, targetYear);
    }
}