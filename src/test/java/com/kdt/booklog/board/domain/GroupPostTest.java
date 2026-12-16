package com.kdt.booklog.board.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GroupPostTest {

    @Test
    void 새_글은_고정되지_않은_상태로_만들어진다() {
        GroupPost post = new GroupPost(null, null, "1주차 범위", "1장부터 3장까지 읽어요");

        assertThat(post.isPinned()).isFalse();
        assertThat(post.getUpdatedAt()).isEqualTo(post.getCreatedAt());
    }

    @Test
    void 글을_수정하면_제목과_본문과_수정_시각이_바뀐다() throws InterruptedException {
        GroupPost post = new GroupPost(null, null, "1주차 범위", "1장부터 3장까지");
        Thread.sleep(5);

        post.update("1주차 범위 (변경)", "1장부터 4장까지");

        assertThat(post.getTitle()).isEqualTo("1주차 범위 (변경)");
        assertThat(post.getContent()).isEqualTo("1장부터 4장까지");
        assertThat(post.getUpdatedAt()).isAfter(post.getCreatedAt());
    }

    @Test
    void 고정해도_수정_시각은_바뀌지_않는다() {
        GroupPost post = new GroupPost(null, null, "공지", "모임 규칙");

        post.changePinned(true);

        assertThat(post.isPinned()).isTrue();
        assertThat(post.getUpdatedAt()).isEqualTo(post.getCreatedAt());
    }
}