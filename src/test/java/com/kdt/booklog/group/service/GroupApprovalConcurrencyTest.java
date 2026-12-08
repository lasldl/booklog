package com.kdt.booklog.group.service;

import com.kdt.booklog.book.domain.Book;
import com.kdt.booklog.book.repository.BookRepository;
import com.kdt.booklog.group.domain.ApplicationStatus;
import com.kdt.booklog.group.domain.GroupApplication;
import com.kdt.booklog.group.domain.ReadingGroup;
import com.kdt.booklog.group.repository.GroupApplicationRepository;
import com.kdt.booklog.group.repository.ReadingGroupRepository;
import com.kdt.booklog.member.domain.Member;
import com.kdt.booklog.member.repository.MemberRepository;
import com.kdt.booklog.support.IntegrationTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class GroupApprovalConcurrencyTest extends IntegrationTestSupport {

    private static final int CAPACITY = 3;
    private static final int APPLICANTS = 10;

    @Autowired
    private GroupService groupService;

    @Autowired
    private ReadingGroupRepository groupRepository;

    @Autowired
    private GroupApplicationRepository applicationRepository;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private BookRepository bookRepository;

    private Long leaderId;
    private Long groupId;
    private List<Long> applicationIds;

    @BeforeEach
    void setUp() {
        Member leader = memberRepository.save(new Member("leader", "encoded", "모임장"));
        Book book = bookRepository.save(
                new Book("9788979149715", "리팩토링", "마틴 파울러", "한빛미디어", null, null));
        ReadingGroup group = groupRepository.save(
                new ReadingGroup(leader, book, "동시성 테스트 모임", null, CAPACITY));
        applicationRepository.save(GroupApplication.leaderOf(group, leader, LocalDateTime.now()));

        applicationIds = new ArrayList<>();
        for (int i = 0; i < APPLICANTS; i++) {
            Member member = memberRepository.save(new Member("member" + i, "encoded", "참가자" + i));
            GroupApplication application = applicationRepository.save(
                    GroupApplication.pending(group, member, LocalDateTime.now()));
            applicationIds.add(application.getId());
        }

        leaderId = leader.getId();
        groupId = group.getId();
    }

    @AfterEach
    void tearDown() {
        applicationRepository.deleteAllInBatch();
        groupRepository.deleteAllInBatch();
        memberRepository.deleteAllInBatch();
        bookRepository.deleteAllInBatch();
    }

    @Test
    void 여러_신청을_동시에_승인해도_정원을_넘지_않는다() throws InterruptedException {
        int success = approveConcurrently(applicationIds);

        ReadingGroup group = groupRepository.findById(groupId).orElseThrow();
        int approvedMembers = countApprovedMembers();

        System.out.printf("[여러 신청] 승인 성공 %d건 / current_count=%d, 실제 승인 인원=%d (정원 %d)%n",
                success, group.getCurrentCount(), approvedMembers, CAPACITY);

        assertThat(success).isEqualTo(CAPACITY - 1);
        assertThat(approvedMembers).isEqualTo(CAPACITY);
        assertThat(group.getCurrentCount()).isEqualTo(CAPACITY);
    }

    @Test
    void 같은_신청을_동시에_여러_번_승인해도_인원은_한_번만_늘어난다() throws InterruptedException {
        Long sameApplicationId = applicationIds.get(0);
        int success = approveConcurrently(Collections.nCopies(APPLICANTS, sameApplicationId));

        ReadingGroup group = groupRepository.findById(groupId).orElseThrow();
        int approvedMembers = countApprovedMembers();

        System.out.printf("[같은 신청] 승인 성공 %d건 / current_count=%d, 실제 승인 인원=%d%n",
                success, group.getCurrentCount(), approvedMembers);

        assertThat(success).isEqualTo(1);
        assertThat(approvedMembers).isEqualTo(2);
        assertThat(group.getCurrentCount()).isEqualTo(2);
    }

    private int approveConcurrently(List<Long> targetApplicationIds) throws InterruptedException {
        int threadCount = targetApplicationIds.size();
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch ready = new CountDownLatch(threadCount);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threadCount);
        AtomicInteger success = new AtomicInteger();

        for (Long applicationId : targetApplicationIds) {
            executor.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    groupService.approve(leaderId, groupId, applicationId);
                    success.incrementAndGet();
                } catch (Exception ignored) {
                    // 정원 초과, 이미 처리된 신청 등 실패는 성공 횟수로만 판단해요.
                } finally {
                    done.countDown();
                }
            });
        }

        ready.await();
        start.countDown();
        done.await(30, TimeUnit.SECONDS);
        executor.shutdown();

        return success.get();
    }

    private int countApprovedMembers() {
        return applicationRepository
                .findByGroupIdAndStatusOrderByRequestedAtAsc(groupId, ApplicationStatus.APPROVED)
                .size();
    }
}