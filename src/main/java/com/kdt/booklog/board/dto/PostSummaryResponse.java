package com.kdt.booklog.board.dto;

import com.kdt.booklog.board.domain.PostCategory;

import java.time.LocalDateTime;

/**
 * 글 목록 한 줄. 리포지토리 쿼리에서 바로 이 생성자로 만든다(댓글 수까지 쿼리 한 번).
 * 본문 전체 대신 앞부분(contentPreview)만 담는다.
 */
public record PostSummaryResponse(
        Long id,
        PostCategory category,
        String title,
        String contentPreview,
        String authorNickname,
        boolean pinned,
        Long commentCount,
        LocalDateTime createdAt
) {
}