package com.kdt.booklog.board.controller;

import com.kdt.booklog.board.domain.PostCategory;
import com.kdt.booklog.board.dto.CommentRequest;
import com.kdt.booklog.board.dto.CommentResponse;
import com.kdt.booklog.board.dto.PinRequest;
import com.kdt.booklog.board.dto.PostDetailResponse;
import com.kdt.booklog.board.dto.PostRequest;
import com.kdt.booklog.board.dto.PostSummaryResponse;
import com.kdt.booklog.board.service.BoardService;
import com.kdt.booklog.global.dto.PageResponse;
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

@RestController
@RequestMapping("/api/v1/groups/{groupId}/posts")
@RequiredArgsConstructor
public class BoardController {

    private final BoardService boardService;

    @GetMapping
    public PageResponse<PostSummaryResponse> getPosts(@AuthenticationPrincipal Long memberId,
                                                      @PathVariable Long groupId,
                                                      @RequestParam(required = false) PostCategory category,
                                                      @RequestParam(defaultValue = "1") @Min(1) int page,
                                                      @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        return boardService.getPosts(memberId, groupId, category, page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PostDetailResponse create(@AuthenticationPrincipal Long memberId,
                                     @PathVariable Long groupId,
                                     @Valid @RequestBody PostRequest request) {
        return boardService.create(memberId, groupId, request);
    }

    @GetMapping("/{postId}")
    public PostDetailResponse getPost(@AuthenticationPrincipal Long memberId,
                                      @PathVariable Long groupId,
                                      @PathVariable Long postId) {
        return boardService.getPost(memberId, groupId, postId);
    }

    @PatchMapping("/{postId}")
    public PostDetailResponse update(@AuthenticationPrincipal Long memberId,
                                     @PathVariable Long groupId,
                                     @PathVariable Long postId,
                                     @Valid @RequestBody PostRequest request) {
        return boardService.update(memberId, groupId, postId, request);
    }

    @DeleteMapping("/{postId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Long memberId,
                       @PathVariable Long groupId,
                       @PathVariable Long postId) {
        boardService.delete(memberId, groupId, postId);
    }

    @PatchMapping("/{postId}/pin")
    public PostDetailResponse changePinned(@AuthenticationPrincipal Long memberId,
                                           @PathVariable Long groupId,
                                           @PathVariable Long postId,
                                           @Valid @RequestBody PinRequest request) {
        return boardService.changePinned(memberId, groupId, postId, request.pinned());
    }

    @PostMapping("/{postId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse addComment(@AuthenticationPrincipal Long memberId,
                                      @PathVariable Long groupId,
                                      @PathVariable Long postId,
                                      @Valid @RequestBody CommentRequest request) {
        return boardService.addComment(memberId, groupId, postId, request);
    }

    @DeleteMapping("/{postId}/comments/{commentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteComment(@AuthenticationPrincipal Long memberId,
                              @PathVariable Long groupId,
                              @PathVariable Long postId,
                              @PathVariable Long commentId) {
        boardService.deleteComment(memberId, groupId, postId, commentId);
    }
}