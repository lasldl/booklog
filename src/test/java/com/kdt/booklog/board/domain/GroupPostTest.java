package com.kdt.booklog.board.domain;

import com.kdt.booklog.board.exception.PostNotPinnableException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GroupPostTest {

    @Test
    void 새_글은_고정되지_않은_상태로_만들어진다() {
        GroupPost post = post(PostCategory.FREE);

        assertThat(post.isPinned()).isFalse();
        assertThat(post.getUpdatedAt()).isEqualTo(post.getCreatedAt());
    }

    @Test
    void 글을_수정하면_말머리_제목_본문과_수정_시각이_바뀐다() throws InterruptedException {
        GroupPost post = post(PostCategory.FREE);
        Thread.sleep(5);

        post.update(PostCategory.DISCUSSION, "3장 토론 질문", "주인공의 선택에 동의하나요?");

        assertThat(post.getCategory()).isEqualTo(PostCategory.DISCUSSION);
        assertThat(post.getTitle()).isEqualTo("3장 토론 질문");
        assertThat(post.getContent()).isEqualTo("주인공의 선택에 동의하나요?");
        assertThat(post.getUpdatedAt()).isAfter(post.getCreatedAt());
    }

    @Test
    void 공지는_고정할_수_있고_고정해도_수정_시각은_바뀌지_않는다() {
        GroupPost post = post(PostCategory.NOTICE);

        post.changePinned(true);

        assertThat(post.isPinned()).isTrue();
        assertThat(post.getUpdatedAt()).isEqualTo(post.getCreatedAt());
    }

    @Test
    void 공지가_아닌_글은_고정할_수_없다() {
        GroupPost post = post(PostCategory.INTRO);

        assertThatThrownBy(() -> post.changePinned(true))
                .isInstanceOf(PostNotPinnableException.class);
        assertThat(post.isPinned()).isFalse();
    }

    @Test
    void 고정된_공지를_다른_말머리로_바꾸면_고정이_풀린다() {
        GroupPost post = post(PostCategory.NOTICE);
        post.changePinned(true);

        post.update(PostCategory.FREE, "이제 자유 글", "내용");

        assertThat(post.isPinned()).isFalse();
    }

    @Test
    void 고정된_공지를_공지로_수정하면_고정이_유지된다() {
        GroupPost post = post(PostCategory.NOTICE);
        post.changePinned(true);

        post.update(PostCategory.NOTICE, "모임 규칙 (수정)", "내용");

        assertThat(post.isPinned()).isTrue();
    }

    private GroupPost post(PostCategory category) {
        return new GroupPost(null, null, category, "제목", "본문");
    }
}