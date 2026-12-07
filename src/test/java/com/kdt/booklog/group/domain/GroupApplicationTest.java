package com.kdt.booklog.group.domain;

import com.kdt.booklog.group.exception.ApplicationAlreadyDecidedException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GroupApplicationTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 7, 10, 0);

    @Test
    void 대기_중인_신청을_승인하면_승인_시각이_기록된다() {
        GroupApplication application = GroupApplication.pending(null, null, NOW);

        application.approve(NOW.plusHours(1));

        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.APPROVED);
        assertThat(application.getDecidedAt()).isEqualTo(NOW.plusHours(1));
    }

    @Test
    void 이미_처리된_신청은_다시_승인하거나_거절할_수_없다() {
        GroupApplication application = GroupApplication.pending(null, null, NOW);
        application.reject(NOW);

        assertThatThrownBy(() -> application.approve(NOW))
                .isInstanceOf(ApplicationAlreadyDecidedException.class);
        assertThatThrownBy(() -> application.reject(NOW))
                .isInstanceOf(ApplicationAlreadyDecidedException.class);
    }

    @Test
    void 모임장의_신청은_처음부터_승인_상태다() {
        GroupApplication application = GroupApplication.leaderOf(null, null, NOW);

        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.APPROVED);
        assertThat(application.getDecidedAt()).isEqualTo(NOW);
    }
}