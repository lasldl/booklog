package com.kdt.booklog.stats.service;

import com.kdt.booklog.book.domain.Book;
import com.kdt.booklog.book.repository.BookRepository;
import com.kdt.booklog.member.domain.Member;
import com.kdt.booklog.member.repository.MemberRepository;
import com.kdt.booklog.record.domain.ReadingRecord;
import com.kdt.booklog.record.domain.Visibility;
import com.kdt.booklog.record.repository.ReadingRecordRepository;
import com.kdt.booklog.shelf.domain.ReadingStatus;
import com.kdt.booklog.shelf.domain.ShelfItem;
import com.kdt.booklog.shelf.repository.ShelfItemRepository;
import com.kdt.booklog.stats.dto.MonthlyCount;
import com.kdt.booklog.stats.dto.RatingCount;
import com.kdt.booklog.stats.dto.ReadingStatsResponse;
import com.kdt.booklog.support.IntegrationTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class StatsServiceTest extends IntegrationTestSupport {

    private static final int THIS_YEAR = LocalDate.now().getYear();

    @Autowired
    private StatsService statsService;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private ShelfItemRepository shelfItemRepository;

    @Autowired
    private ReadingRecordRepository recordRepository;

    private Long memberId;

    @BeforeEach
    void setUp() {
        Member member = memberRepository.save(new Member("stats", "encoded", "통계"));
        memberId = member.getId();

        // 올해 3월 완독 2권, 5월 완독 1권, 작년 완독 1권, 읽는 중 1권, 읽을 책 2권
        finished(member, "9780000000001", LocalDate.of(THIS_YEAR, 3, 5));
        finished(member, "9780000000002", LocalDate.of(THIS_YEAR, 3, 20));
        finished(member, "9780000000003", LocalDate.of(THIS_YEAR, 5, 1));
        finished(member, "9780000000004", LocalDate.of(THIS_YEAR - 1, 11, 30));
        shelf(member, "9780000000005", ReadingStatus.READING);
        shelf(member, "9780000000006", ReadingStatus.WANT_TO_READ);
        shelf(member, "9780000000007", ReadingStatus.WANT_TO_READ);

        // 올해 기록 3개: 5점 2개, 3점 1개, 별점 없는 기록 1개
        Book book = bookRepository.findByIsbn("9780000000001").orElseThrow();
        recordRepository.save(new ReadingRecord(member, book, "최고", 5, Visibility.PUBLIC));
        recordRepository.save(new ReadingRecord(member, book, "다시 읽어도 최고", 5, Visibility.PRIVATE));
        recordRepository.save(new ReadingRecord(member, book, "보통", 3, Visibility.PUBLIC));
        recordRepository.save(new ReadingRecord(member, book, "메모만", null, Visibility.PRIVATE));
    }

    @AfterEach
    void tearDown() {
        recordRepository.deleteAllInBatch();
        shelfItemRepository.deleteAllInBatch();
        memberRepository.deleteAllInBatch();
        bookRepository.deleteAllInBatch();
    }

    @Test
    void 올해_월별_완독_수와_요약을_집계한다() {
        ReadingStatsResponse stats = statsService.getStats(memberId, THIS_YEAR);

        assertThat(stats.monthlyFinished()).hasSize(12);
        assertThat(stats.monthlyFinished())
                .extracting(MonthlyCount::count)
                .containsExactly(0L, 0L, 2L, 0L, 1L, 0L, 0L, 0L, 0L, 0L, 0L, 0L);

        assertThat(stats.summary().finished()).isEqualTo(3);
        assertThat(stats.summary().records()).isEqualTo(4);
        assertThat(stats.summary().reading()).isEqualTo(1);
        assertThat(stats.summary().wantToRead()).isEqualTo(2);
    }

    @Test
    void 별점_분포는_5점부터_1점까지_빈_점수를_0으로_채운다() {
        ReadingStatsResponse stats = statsService.getStats(memberId, THIS_YEAR);

        assertThat(stats.ratings())
                .extracting(RatingCount::rating, RatingCount::count)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(5, 2L),
                        org.assertj.core.groups.Tuple.tuple(4, 0L),
                        org.assertj.core.groups.Tuple.tuple(3, 1L),
                        org.assertj.core.groups.Tuple.tuple(2, 0L),
                        org.assertj.core.groups.Tuple.tuple(1, 0L));
    }

    @Test
    void 작년을_고르면_작년_완독만_세고_연도_목록에는_두_해가_모두_있다() {
        ReadingStatsResponse stats = statsService.getStats(memberId, THIS_YEAR - 1);

        assertThat(stats.summary().finished()).isEqualTo(1);
        assertThat(stats.monthlyFinished().get(10).count()).isEqualTo(1L);
        assertThat(stats.summary().records()).isZero();
        assertThat(stats.years()).containsExactly(THIS_YEAR, THIS_YEAR - 1);
    }

    private void finished(Member member, String isbn, LocalDate finishedAt) {
        Book book = bookRepository.save(new Book(isbn, "책 " + isbn, "저자", "출판사", null, null));
        shelfItemRepository.save(new ShelfItem(member.getId(), book, ReadingStatus.FINISHED, finishedAt));
    }

    private void shelf(Member member, String isbn, ReadingStatus status) {
        Book book = bookRepository.save(new Book(isbn, "책 " + isbn, "저자", "출판사", null, null));
        shelfItemRepository.save(new ShelfItem(member.getId(), book, status, LocalDate.now()));
    }
}