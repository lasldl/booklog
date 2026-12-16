package com.kdt.booklog.group.dto;

import com.kdt.booklog.group.domain.ApplicationStatus;
import com.kdt.booklog.group.domain.GroupApplication;

public record MyGroupResponse(
        GroupResponse group,
        boolean leader,
        ApplicationStatus myStatus
) {

    public static MyGroupResponse from(GroupApplication application, Long memberId) {
        return new MyGroupResponse(
                GroupResponse.from(application.getGroup()),
                application.getGroup().isLeader(memberId),
                application.getStatus()
        );
    }
}