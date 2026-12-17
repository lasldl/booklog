package com.kdt.booklog.group.dto;

import com.kdt.booklog.group.domain.ApplicationStatus;

/**
 * 모임 상세 화면에서 "이 모임에서 나는 누구인가"를 알려 준다.
 * 신청 기록이 없으면 myStatus는 null이다.
 */
public record MembershipResponse(
        boolean leader,
        ApplicationStatus myStatus
) {
}