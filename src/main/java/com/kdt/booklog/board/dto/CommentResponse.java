package com.kdt.booklog.board.dto;

import com.kdt.booklog.board.domain.PostComment;

import java.time.LocalDateTime;

public record CommentResponse(
        Long id,
        String content,
        String authorNickname,
        LocalDateTime createdAt,
        boolean deletable
) {

    public static CommentResponse of(PostComment comment, Long viewerId, boolean viewerIsLeader) {
        return new CommentResponse(
                comment.getId(),
                comment.getContent(),
                comment.getAuthor().getNickname(),
                comment.getCreatedAt(),
                comment.isAuthor(viewerId) || viewerIsLeader
        );
    }
}