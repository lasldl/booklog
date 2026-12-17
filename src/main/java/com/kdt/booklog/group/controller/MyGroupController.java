package com.kdt.booklog.group.controller;

import com.kdt.booklog.global.dto.PageResponse;
import com.kdt.booklog.group.dto.MyGroupResponse;
import com.kdt.booklog.group.service.GroupService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/members/me/groups")
@RequiredArgsConstructor
public class MyGroupController {

    private final GroupService groupService;

    @GetMapping
    public PageResponse<MyGroupResponse> getMyGroups(
            @AuthenticationPrincipal Long memberId,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        return groupService.getMyGroups(memberId, page, size);
    }
}