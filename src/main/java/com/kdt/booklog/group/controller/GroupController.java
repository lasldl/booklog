package com.kdt.booklog.group.controller;

import com.kdt.booklog.global.dto.PageResponse;
import com.kdt.booklog.group.domain.ApplicationStatus;
import com.kdt.booklog.group.domain.GroupStatus;
import com.kdt.booklog.group.dto.ApplicationResponse;
import com.kdt.booklog.group.dto.CreateGroupRequest;
import com.kdt.booklog.group.dto.GroupResponse;
import com.kdt.booklog.group.dto.MembershipResponse;
import com.kdt.booklog.group.service.GroupService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/groups")
@RequiredArgsConstructor
public class GroupController {

    private final GroupService groupService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GroupResponse create(@AuthenticationPrincipal Long memberId,
                                @Valid @RequestBody CreateGroupRequest request) {
        return groupService.create(memberId, request);
    }

    @GetMapping
    public PageResponse<GroupResponse> search(
            @RequestParam(required = false) Long bookId,
            @RequestParam(required = false) GroupStatus status,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        return groupService.search(bookId, status, page, size);
    }

    @GetMapping("/{id}")
    public GroupResponse getOne(@PathVariable Long id) {
        return groupService.getOne(id);
    }

    @GetMapping("/{id}/membership")
    public MembershipResponse getMembership(@AuthenticationPrincipal Long memberId,
                                            @PathVariable Long id) {
        return groupService.getMembership(memberId, id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void dissolve(@AuthenticationPrincipal Long memberId,
                         @PathVariable Long id) {
        groupService.dissolve(memberId, id);
    }

    @PatchMapping("/{id}/close")
    public GroupResponse close(@AuthenticationPrincipal Long memberId,
                               @PathVariable Long id) {
        return groupService.close(memberId, id);
    }

    @PatchMapping("/{id}/reopen")
    public GroupResponse reopen(@AuthenticationPrincipal Long memberId,
                                @PathVariable Long id) {
        return groupService.reopen(memberId, id);
    }

    @PostMapping("/{id}/applications")
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationResponse apply(@AuthenticationPrincipal Long memberId,
                                     @PathVariable Long id) {
        return groupService.apply(memberId, id);
    }

    @DeleteMapping("/{id}/applications/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@AuthenticationPrincipal Long memberId,
                       @PathVariable Long id) {
        groupService.cancel(memberId, id);
    }

    @DeleteMapping("/{id}/members/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void leave(@AuthenticationPrincipal Long memberId,
                      @PathVariable Long id) {
        groupService.leave(memberId, id);
    }

    @GetMapping("/{id}/applications")
    public List<ApplicationResponse> getApplications(@AuthenticationPrincipal Long memberId,
                                                     @PathVariable Long id,
                                                     @RequestParam(required = false) ApplicationStatus status) {
        return groupService.getApplications(memberId, id, status);
    }

    @PostMapping("/{id}/applications/{applicationId}/approve")
    public ApplicationResponse approve(@AuthenticationPrincipal Long memberId,
                                       @PathVariable Long id,
                                       @PathVariable Long applicationId) {
        return groupService.approve(memberId, id, applicationId);
    }

    @PostMapping("/{id}/applications/{applicationId}/reject")
    public ApplicationResponse reject(@AuthenticationPrincipal Long memberId,
                                      @PathVariable Long id,
                                      @PathVariable Long applicationId) {
        return groupService.reject(memberId, id, applicationId);
    }

    @PostMapping("/{id}/applications/{applicationId}/kick")
    public ApplicationResponse kick(@AuthenticationPrincipal Long memberId,
                                    @PathVariable Long id,
                                    @PathVariable Long applicationId) {
        return groupService.kick(memberId, id, applicationId);
    }
}