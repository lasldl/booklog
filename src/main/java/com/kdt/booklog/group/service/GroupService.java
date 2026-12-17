package com.kdt.booklog.group.service;

import com.kdt.booklog.board.repository.GroupPostRepository;
import com.kdt.booklog.board.repository.PostCommentRepository;
import com.kdt.booklog.book.domain.Book;
import com.kdt.booklog.book.repository.BookRepository;
import com.kdt.booklog.global.dto.PageResponse;
import com.kdt.booklog.group.domain.ApplicationStatus;
import com.kdt.booklog.group.domain.GroupApplication;
import com.kdt.booklog.group.domain.GroupStatus;
import com.kdt.booklog.group.domain.ReadingGroup;
import com.kdt.booklog.group.dto.ApplicationResponse;
import com.kdt.booklog.group.dto.CreateGroupRequest;
import com.kdt.booklog.group.dto.GroupResponse;
import com.kdt.booklog.group.dto.MembershipResponse;
import com.kdt.booklog.group.dto.MyGroupResponse;
import com.kdt.booklog.group.exception.ApplicationNotFoundException;
import com.kdt.booklog.group.exception.GroupBookNotOnShelfException;
import com.kdt.booklog.group.exception.GroupNotFoundException;
import com.kdt.booklog.group.exception.LeaderCannotLeaveException;
import com.kdt.booklog.group.exception.NotGroupLeaderException;
import com.kdt.booklog.group.repository.GroupApplicationRepository;
import com.kdt.booklog.group.repository.ReadingGroupRepository;
import com.kdt.booklog.member.domain.Member;
import com.kdt.booklog.member.repository.MemberRepository;
import com.kdt.booklog.shelf.repository.ShelfItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class GroupService {

    private final ReadingGroupRepository groupRepository;
    private final GroupApplicationRepository applicationRepository;
    private final GroupPostRepository postRepository;
    private final PostCommentRepository commentRepository;
    private final ShelfItemRepository shelfItemRepository;
    private final MemberRepository memberRepository;
    private final BookRepository bookRepository;

    @Transactional
    public GroupResponse create(Long memberId, CreateGroupRequest request) {
        if (!shelfItemRepository.existsByMemberIdAndBookId(memberId, request.bookId())) {
            throw new GroupBookNotOnShelfException();
        }

        Member leader = memberRepository.getReferenceById(memberId);
        Book book = bookRepository.getReferenceById(request.bookId());

        ReadingGroup group = groupRepository.save(new ReadingGroup(
                leader, book, request.title(), request.description(), request.capacity()));
        applicationRepository.save(GroupApplication.leaderOf(group, leader, LocalDateTime.now()));

        return GroupResponse.from(group);
    }

    @Transactional(readOnly = true)
    public PageResponse<GroupResponse> search(Long bookId, GroupStatus status, int page, int size) {
        return PageResponse.of(
                groupRepository.search(bookId, status, PageRequest.of(page - 1, size)),
                GroupResponse::from
        );
    }

    @Transactional(readOnly = true)
    public GroupResponse getOne(Long groupId) {
        return GroupResponse.from(findGroup(groupId));
    }

    @Transactional(readOnly = true)
    public PageResponse<MyGroupResponse> getMyGroups(Long memberId, int page, int size) {
        return PageResponse.of(
                applicationRepository.findMineWithGroup(memberId, PageRequest.of(page - 1, size)),
                application -> MyGroupResponse.from(application, memberId)
        );
    }

    @Transactional(readOnly = true)
    public MembershipResponse getMembership(Long memberId, Long groupId) {
        ReadingGroup group = findGroup(groupId);
        ApplicationStatus myStatus = applicationRepository.findByGroupIdAndMemberId(groupId, memberId)
                .map(GroupApplication::getStatus)
                .orElse(null);
        return new MembershipResponse(group.isLeader(memberId), myStatus);
    }

    @Transactional
    public GroupResponse close(Long memberId, Long groupId) {
        ReadingGroup group = findGroupAsLeader(memberId, groupId);
        group.close();
        return GroupResponse.from(group);
    }

    @Transactional
    public GroupResponse reopen(Long memberId, Long groupId) {
        ReadingGroup group = findGroupAsLeader(memberId, groupId);
        group.reopen();
        return GroupResponse.from(group);
    }

    /**
     * 외래 키 방향의 반대 순서로 지운다: 댓글 → 글 → 신청 → 모임.
     */
    @Transactional
    public void dissolve(Long memberId, Long groupId) {
        ReadingGroup group = findGroupForUpdate(groupId);
        if (!group.isLeader(memberId)) {
            throw new NotGroupLeaderException();
        }
        commentRepository.bulkDeleteByGroupId(groupId);
        postRepository.bulkDeleteByGroupId(groupId);
        applicationRepository.bulkDeleteByGroupId(groupId);
        groupRepository.delete(group);
    }

    @Transactional
    public ApplicationResponse apply(Long memberId, Long groupId) {
        ReadingGroup group = findGroup(groupId);
        GroupApplication existing = applicationRepository.findByGroupIdAndMemberId(groupId, memberId)
                .orElse(null);

        // 추방 여부는 모집 상태보다 먼저 알려 준다.
        if (existing != null) {
            existing.validateReapplicable();
        }
        group.validateRecruiting();

        LocalDateTime now = LocalDateTime.now();
        if (existing != null) {
            existing.reapply(now);
            return ApplicationResponse.from(existing);
        }

        Member member = memberRepository.getReferenceById(memberId);
        GroupApplication application = applicationRepository.save(
                GroupApplication.pending(group, member, now));
        return ApplicationResponse.from(application);
    }

    @Transactional
    public void cancel(Long memberId, Long groupId) {
        GroupApplication application = applicationRepository.findByGroupIdAndMemberId(groupId, memberId)
                .orElseThrow(ApplicationNotFoundException::new);
        application.validatePending();
        applicationRepository.delete(application);
    }

    @Transactional
    public void leave(Long memberId, Long groupId) {
        ReadingGroup group = findGroupForUpdate(groupId);
        if (group.isLeader(memberId)) {
            throw new LeaderCannotLeaveException();
        }

        GroupApplication application = applicationRepository.findByGroupIdAndMemberId(groupId, memberId)
                .orElseThrow(ApplicationNotFoundException::new);

        application.leave(LocalDateTime.now());
        group.decreaseCount();
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> getApplications(Long memberId, Long groupId,
                                                     ApplicationStatus status) {
        findGroupAsLeader(memberId, groupId);
        List<GroupApplication> applications = (status == null)
                ? applicationRepository.findByGroupIdOrderByRequestedAtAsc(groupId)
                : applicationRepository.findByGroupIdAndStatusOrderByRequestedAtAsc(groupId, status);
        return applications.stream()
                .map(ApplicationResponse::from)
                .toList();
    }

    @Transactional
    public ApplicationResponse approve(Long memberId, Long groupId, Long applicationId) {
        ReadingGroup group = findGroupForUpdate(groupId);
        if (!group.isLeader(memberId)) {
            throw new NotGroupLeaderException();
        }

        GroupApplication application = findApplication(groupId, applicationId);

        application.approve(LocalDateTime.now());
        group.increaseCount();

        return ApplicationResponse.from(application);
    }

    @Transactional
    public ApplicationResponse reject(Long memberId, Long groupId, Long applicationId) {
        findGroupAsLeader(memberId, groupId);
        GroupApplication application = findApplication(groupId, applicationId);

        application.reject(LocalDateTime.now());

        return ApplicationResponse.from(application);
    }

    @Transactional
    public ApplicationResponse kick(Long memberId, Long groupId, Long applicationId) {
        ReadingGroup group = findGroupForUpdate(groupId);
        if (!group.isLeader(memberId)) {
            throw new NotGroupLeaderException();
        }

        GroupApplication application = findApplication(groupId, applicationId);
        if (group.isLeader(application.getMember().getId())) {
            throw new LeaderCannotLeaveException();
        }

        application.kick(LocalDateTime.now());
        group.decreaseCount();

        return ApplicationResponse.from(application);
    }

    private ReadingGroup findGroup(Long groupId) {
        return groupRepository.findWithLeaderAndBookById(groupId)
                .orElseThrow(GroupNotFoundException::new);
    }

    /**
     * 인원 수(currentCount)를 바꾸거나 모임을 지우는 작업은 같은 모임 행에 비관적 락을 잡고 한 줄로 처리한다.
     */
    private ReadingGroup findGroupForUpdate(Long groupId) {
        return groupRepository.findByIdForUpdate(groupId)
                .orElseThrow(GroupNotFoundException::new);
    }

    private ReadingGroup findGroupAsLeader(Long memberId, Long groupId) {
        ReadingGroup group = findGroup(groupId);
        if (!group.isLeader(memberId)) {
            throw new NotGroupLeaderException();
        }
        return group;
    }

    private GroupApplication findApplication(Long groupId, Long applicationId) {
        return applicationRepository.findByIdAndGroupId(applicationId, groupId)
                .orElseThrow(ApplicationNotFoundException::new);
    }
}