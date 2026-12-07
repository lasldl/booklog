package com.kdt.booklog.group.dto;

import com.kdt.booklog.group.domain.ApplicationStatus;
import com.kdt.booklog.group.domain.GroupApplication;

import java.time.LocalDateTime;

public record ApplicationResponse(
        Long id,
        String memberNickname,
        ApplicationStatus status,
        LocalDateTime requestedAt,
        LocalDateTime decidedAt
) {

    public static ApplicationResponse from(GroupApplication application) {
        return new ApplicationResponse(
                application.getId(),
                application.getMember().getNickname(),
                application.getStatus(),
                application.getRequestedAt(),
                application.getDecidedAt()
        );
    }
}