package com.kdt.booklog.shelf.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class ShelfItemTest {

    private static final LocalDate DAY1 = LocalDate.of(2026, 12, 1);
    private static final LocalDate DAY2 = LocalDate.of(2026, 12, 5);
    private static final LocalDate DAY3 = LocalDate.of(2026, 12, 10);

    @Test
    void 읽을_책으로_담으면_날짜가_비어있다() {
        ShelfItem item = new ShelfItem(1L, null, ReadingStatus.WANT_TO_READ, DAY1);

        assertThat(item.getStartedAt()).isNull();
        assertThat(item.getFinishedAt()).isNull();
    }

    @Test
    void 읽기_시작하면_시작일이_기록되고_완독하면_완독일이_기록된다() {
        ShelfItem item = new ShelfItem(1L, null, ReadingStatus.WANT_TO_READ, DAY1);

        item.changeStatus(ReadingStatus.READING, DAY2);
        item.changeStatus(ReadingStatus.FINISHED, DAY3);

        assertThat(item.getStartedAt()).isEqualTo(DAY2);
        assertThat(item.getFinishedAt()).isEqualTo(DAY3);
    }

    @Test
    void 바로_완독으로_담으면_시작일과_완독일이_같다() {
        ShelfItem item = new ShelfItem(1L, null, ReadingStatus.FINISHED, DAY1);

        assertThat(item.getStartedAt()).isEqualTo(DAY1);
        assertThat(item.getFinishedAt()).isEqualTo(DAY1);
    }

    @Test
    void 완독에서_다시_읽는_중으로_바꾸면_완독일은_지워지고_시작일은_유지된다() {
        ShelfItem item = new ShelfItem(1L, null, ReadingStatus.READING, DAY1);
        item.changeStatus(ReadingStatus.FINISHED, DAY2);

        item.changeStatus(ReadingStatus.READING, DAY3);

        assertThat(item.getStartedAt()).isEqualTo(DAY1);
        assertThat(item.getFinishedAt()).isNull();
    }

    @Test
    void 읽을_책으로_되돌리면_날짜가_모두_지워진다() {
        ShelfItem item = new ShelfItem(1L, null, ReadingStatus.FINISHED, DAY1);

        item.changeStatus(ReadingStatus.WANT_TO_READ, DAY2);

        assertThat(item.getStartedAt()).isNull();
        assertThat(item.getFinishedAt()).isNull();
    }
}