package com.kdt.booklog.group.domain;

import com.kdt.booklog.group.exception.GroupFullException;
import com.kdt.booklog.group.exception.GroupNotRecruitingException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReadingGroupTest {

    @Test
    void 모임을_만들면_모임장_포함_1명으로_모집을_시작한다() {
        ReadingGroup group = groupWithCapacity(3);

        assertThat(group.getCurrentCount()).isEqualTo(1);
        assertThat(group.getStatus()).isEqualTo(GroupStatus.RECRUITING);
    }

    @Test
    void 정원까지_승인하면_모집이_자동으로_마감된다() {
        ReadingGroup group = groupWithCapacity(3);

        group.increaseCount();
        group.increaseCount();

        assertThat(group.getCurrentCount()).isEqualTo(3);
        assertThat(group.getStatus()).isEqualTo(GroupStatus.CLOSED);
    }

    @Test
    void 정원이_찬_모임에_승인하면_예외가_발생하고_인원은_그대로다() {
        ReadingGroup group = groupWithCapacity(2);
        group.increaseCount();

        assertThatThrownBy(group::increaseCount)
                .isInstanceOf(GroupFullException.class);
        assertThat(group.getCurrentCount()).isEqualTo(2);
    }

    @Test
    void 마감된_모임은_신청을_받지_않는다() {
        ReadingGroup group = groupWithCapacity(5);
        group.close();

        assertThatThrownBy(group::validateRecruiting)
                .isInstanceOf(GroupNotRecruitingException.class);
    }

    @Test
    void 인원이_줄어도_마감된_모임이_자동으로_다시_열리지_않는다() {
        ReadingGroup group = groupWithCapacity(2);
        group.increaseCount();

        group.decreaseCount();

        assertThat(group.getCurrentCount()).isEqualTo(1);
        assertThat(group.getStatus()).isEqualTo(GroupStatus.CLOSED);
    }

    @Test
    void 자리가_있으면_마감된_모임을_다시_열_수_있다() {
        ReadingGroup group = groupWithCapacity(3);
        group.close();

        group.reopen();

        assertThat(group.getStatus()).isEqualTo(GroupStatus.RECRUITING);
    }

    @Test
    void 정원이_찬_모임은_다시_열_수_없다() {
        ReadingGroup group = groupWithCapacity(2);
        group.increaseCount();

        assertThatThrownBy(group::reopen)
                .isInstanceOf(GroupFullException.class);
        assertThat(group.getStatus()).isEqualTo(GroupStatus.CLOSED);
    }

    @Test
    void 모임장만_남은_모임은_인원을_더_줄일_수_없다() {
        ReadingGroup group = groupWithCapacity(3);

        assertThatThrownBy(group::decreaseCount)
                .isInstanceOf(IllegalStateException.class);
        assertThat(group.getCurrentCount()).isEqualTo(1);
    }

    private ReadingGroup groupWithCapacity(int capacity) {
        return new ReadingGroup(null, null, "리팩토링 같이 읽기", null, capacity);
    }
}