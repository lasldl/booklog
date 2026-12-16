package com.kdt.booklog.board.service;

import com.kdt.booklog.board.domain.GroupPost;
import com.kdt.booklog.board.domain.PostCategory;
import com.kdt.booklog.board.domain.PostComment;
import com.kdt.booklog.board.dto.CommentRequest;
import com.kdt.booklog.board.dto.CommentResponse;
import com.kdt.booklog.board.dto.PostDetailResponse;
import com.kdt.booklog.board.dto.PostRequest;
import com.kdt.booklog.board.dto.PostSummaryResponse;
import com.kdt.booklog.board.exception.CommentNotFoundException;
import com.kdt.booklog.board.exception.NotAuthorException;
import com.kdt.booklog.board.exception.PostNotFoundException;
import com.kdt.booklog.board.repository.GroupPostRepository;
import com.kdt.booklog.board.repository.PostCommentRepository;
import com.kdt.booklog.global.dto.PageResponse;
import com.kdt.booklog.group.domain.ApplicationStatus;
import com.kdt.booklog.group.domain.ReadingGroup;
import com.kdt.booklog.group.exception.GroupNotFoundException;
import com.kdt.booklog.group.exception.NotGroupLeaderException;
import com.kdt.booklog.group.exception.NotGroupMemberException;
import com.kdt.booklog.group.repository.GroupApplicationRepository;
import com.kdt.booklog.group.repository.ReadingGroupRepository;
import com.kdt.booklog.member.domain.Member;
import com.kdt.booklog.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BoardService {

    private final GroupPostRepository postRepository;
    private final PostCommentRepository commentRepository;
    private final ReadingGroupRepository groupRepository;
    private final GroupApplicationRepository applicationRepository;
    private final MemberRepository memberRepository;

    @Transactional(readOnly = true)
    public PageResponse<PostSummaryResponse> getPosts(Long memberId, Long groupId, PostCategory category,
                                                      int page, int size) {
        findGroupAsMember(memberId, groupId);
        return PageResponse.of(
                postRepository.findSummaries(groupId, category, PageRequest.of(page - 1, size)),
                summary -> summary
        );
    }

    @Transactional
    public PostDetailResponse create(Long memberId, Long groupId, PostRequest request) {
        ReadingGroup group = findGroupAsMember(memberId, groupId);
        validateCategory(request.category(), group, memberId);
        Member author = memberRepository.getReferenceById(memberId);

        GroupPost post = postRepository.save(new GroupPost(
                group, author, request.category(), request.title().trim(), request.content().trim()));
        return PostDetailResponse.of(post, List.of(), memberId, group.isLeader(memberId));
    }

    @Transactional(readOnly = true)
    public PostDetailResponse getPost(Long memberId, Long groupId, Long postId) {
        ReadingGroup group = findGroupAsMember(memberId, groupId);
        GroupPost post = findPost(groupId, postId);
        return toDetail(post, memberId, group);
    }

    @Transactional
    public PostDetailResponse update(Long memberId, Long groupId, Long postId, PostRequest request) {
        ReadingGroup group = findGroupAsMember(memberId, groupId);
        GroupPost post = findPost(groupId, postId);
        if (!post.isAuthor(memberId)) {
            throw new NotAuthorException();
        }
        validateCategory(request.category(), group, memberId);
        post.update(request.category(), request.title().trim(), request.content().trim());
        return toDetail(post, memberId, group);
    }

    @Transactional
    public void delete(Long memberId, Long groupId, Long postId) {
        ReadingGroup group = findGroupAsMember(memberId, groupId);
        GroupPost post = findPost(groupId, postId);
        if (!post.isAuthor(memberId) && !group.isLeader(memberId)) {
            throw new NotAuthorException();
        }
        commentRepository.bulkDeleteByPostId(postId);
        postRepository.delete(post);
    }

    @Transactional
    public PostDetailResponse changePinned(Long memberId, Long groupId, Long postId, boolean pinned) {
        ReadingGroup group = findGroupAsMember(memberId, groupId);
        if (!group.isLeader(memberId)) {
            throw new NotGroupLeaderException();
        }
        GroupPost post = findPost(groupId, postId);
        post.changePinned(pinned);
        return toDetail(post, memberId, group);
    }

    @Transactional
    public CommentResponse addComment(Long memberId, Long groupId, Long postId, CommentRequest request) {
        ReadingGroup group = findGroupAsMember(memberId, groupId);
        GroupPost post = findPost(groupId, postId);
        Member author = memberRepository.getReferenceById(memberId);

        PostComment comment = commentRepository.save(
                new PostComment(post, author, request.content().trim()));
        return CommentResponse.of(comment, memberId, group.isLeader(memberId));
    }

    @Transactional
    public void deleteComment(Long memberId, Long groupId, Long postId, Long commentId) {
        ReadingGroup group = findGroupAsMember(memberId, groupId);
        findPost(groupId, postId);
        PostComment comment = commentRepository.findByIdAndPostId(commentId, postId)
                .orElseThrow(CommentNotFoundException::new);
        if (!comment.isAuthor(memberId) && !group.isLeader(memberId)) {
            throw new NotAuthorException();
        }
        commentRepository.delete(comment);
    }

    /**
     * 게시판의 모든 기능은 이 검사로 시작한다. 모임이 없으면 404, 참여 중(APPROVED)이 아니면 403.
     * 모임장도 APPROVED 신청을 가지고 있으므로 같은 검사로 통과한다.
     */
    private ReadingGroup findGroupAsMember(Long memberId, Long groupId) {
        ReadingGroup group = groupRepository.findById(groupId)
                .orElseThrow(GroupNotFoundException::new);
        boolean member = applicationRepository.existsByGroupIdAndMemberIdAndStatus(
                groupId, memberId, ApplicationStatus.APPROVED);
        if (!member) {
            throw new NotGroupMemberException();
        }
        return group;
    }

    /**
     * 공지 말머리는 모임장만 쓸 수 있다.
     */
    private void validateCategory(PostCategory category, ReadingGroup group, Long memberId) {
        if (category == PostCategory.NOTICE && !group.isLeader(memberId)) {
            throw new NotGroupLeaderException();
        }
    }

    private GroupPost findPost(Long groupId, Long postId) {
        return postRepository.findByIdAndGroupId(postId, groupId)
                .orElseThrow(PostNotFoundException::new);
    }

    private PostDetailResponse toDetail(GroupPost post, Long memberId, ReadingGroup group) {
        List<PostComment> comments = commentRepository.findByPostIdOrderByCreatedAtAscIdAsc(post.getId());
        return PostDetailResponse.of(post, comments, memberId, group.isLeader(memberId));
    }
}