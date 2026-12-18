package com.kdt.booklog.record.service;

import com.kdt.booklog.book.domain.Book;
import com.kdt.booklog.book.repository.BookRepository;
import com.kdt.booklog.member.domain.Member;
import com.kdt.booklog.member.repository.MemberRepository;
import com.kdt.booklog.record.domain.ReadingRecord;
import com.kdt.booklog.record.domain.Visibility;
import com.kdt.booklog.record.repository.ReadingRecordRepository;
import com.kdt.booklog.record.repository.RecordLikeRepository;
import com.kdt.booklog.support.IntegrationTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class RecordLikeConcurrencyTest extends IntegrationTestSupport {

    private static final int USERS = 20;

    @Autowired
    private RecordLikeService likeService;

    @Autowired
    private ReadingRecordRepository recordRepository;

    @Autowired
    private RecordLikeRepository likeRepository;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private BookRepository bookRepository;

    private Long recordId;
    private List<Long> memberIds;

    @BeforeEach
    void setUp() {
        Member writer = memberRepository.save(new Member("writer", "encoded", "작성자"));
        Book book = bookRepository.save(
                new Book("9788979149715", "리팩토링", "마틴 파울러", "한빛미디어", null, null));
        ReadingRecord record = recordRepository.save(
                new ReadingRecord(writer, book, "좋은 책이에요", 5, Visibility.PUBLIC));
        recordId = record.getId();

        memberIds = new ArrayList<>();
        for (int i = 0; i < USERS; i++) {
            memberIds.add(memberRepository.save(new Member("reader" + i, "encoded", "독자" + i)).getId());
        }
    }

    @AfterEach
    void tearDown() {
        likeRepository.deleteAllInBatch();
        recordRepository.deleteAllInBatch();
        memberRepository.deleteAllInBatch();
        bookRepository.deleteAllInBatch();
    }

    @Test
    void 여러_사람이_동시에_좋아요를_눌러도_수가_정확하다() throws InterruptedException {
        int success = likeConcurrently(memberIds);

        int likeCount = recordRepository.findById(recordId).orElseThrow().getLikeCount();
        long likeRows = likeRepository.countByRecordId(recordId);

        System.out.printf("[여러 사람] 성공 %d건 / like_count=%d, 좋아요 행=%d%n", success, likeCount, likeRows);

        assertThat(success).isEqualTo(USERS);
        assertThat(likeRows).isEqualTo(USERS);
        assertThat(likeCount).isEqualTo(USERS);
    }

    @Test
    void 같은_사람이_동시에_여러_번_눌러도_좋아요는_한_번만_반영된다() throws InterruptedException {
        Long sameMemberId = memberIds.get(0);
        int success = likeConcurrently(Collections.nCopies(10, sameMemberId));

        int likeCount = recordRepository.findById(recordId).orElseThrow().getLikeCount();
        long likeRows = likeRepository.countByRecordId(recordId);

        System.out.printf("[같은 사람] 성공 %d건 / like_count=%d, 좋아요 행=%d%n", success, likeCount, likeRows);

        assertThat(success).isEqualTo(10);
        assertThat(likeRows).isEqualTo(1);
        assertThat(likeCount).isEqualTo(1);
    }

    private int likeConcurrently(List<Long> likerIds) throws InterruptedException {
        int threadCount = likerIds.size();
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch ready = new CountDownLatch(threadCount);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threadCount);
        AtomicInteger success = new AtomicInteger();

        for (Long likerId : likerIds) {
            executor.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    likeService.like(likerId, recordId);
                    success.incrementAndGet();
                } catch (Exception e) {
                    System.out.println("좋아요 실패: " + e);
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
}