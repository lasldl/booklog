package com.kdt.booklog.group.controller;

import com.kdt.booklog.group.dto.MyGroupResponse;
import com.kdt.booklog.group.service.GroupService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/members/me/groups")
@RequiredArgsConstructor
public class MyGroupController {

    private final GroupService groupService;

    @GetMapping
    public List<MyGroupResponse> getMyGroups(@AuthenticationPrincipal Long memberId) {
        return groupService.getMyGroups(memberId);
    }
}