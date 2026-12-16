package com.kdt.booklog.board.dto;

import com.kdt.booklog.board.domain.GroupPost;
import com.kdt.booklog.board.domain.PostCategory;
import com.kdt.booklog.board.domain.PostComment;

import java.time.LocalDateTime;
import java.util.List;

public record PostDetailResponse(
        Long id,
        PostCategory category,
        String title,
        String content,
        String authorNickname,
        boolean pinned,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        boolean editable,
        boolean deletable,
        boolean canWriteNotice,
        List<CommentResponse> comments
) {

    public static PostDetailResponse of(GroupPost post, List<PostComment> comments,
                                        Long viewerId, boolean viewerIsLeader) {
        boolean mine = post.isAuthor(viewerId);
        return new PostDetailResponse(
                post.getId(),
                post.getCategory(),
                post.getTitle(),
                post.getContent(),
                post.getAuthor().getNickname(),
                post.isPinned(),
                post.getCreatedAt(),
                post.getUpdatedAt(),
                mine,
                mine || viewerIsLeader,
                viewerIsLeader,
                comments.stream()
                        .map(comment -> CommentResponse.of(comment, viewerId, viewerIsLeader))
                        .toList()
        );
    }
}