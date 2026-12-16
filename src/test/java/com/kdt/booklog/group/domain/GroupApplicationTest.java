package com.kdt.booklog.group.domain;

import com.kdt.booklog.group.exception.AlreadyAppliedException;
import com.kdt.booklog.group.exception.ApplicationAlreadyDecidedException;
import com.kdt.booklog.group.exception.KickedFromGroupException;
import com.kdt.booklog.group.exception.NotGroupMemberException;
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

    @Test
    void 참여_중인_멤버가_탈퇴하면_LEFT가_된다() {
        GroupApplication application = approved();

        application.leave(NOW.plusDays(1));

        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.LEFT);
        assertThat(application.getDecidedAt()).isEqualTo(NOW.plusDays(1));
    }

    @Test
    void 대기_중인_신청은_탈퇴나_추방을_할_수_없다() {
        GroupApplication application = GroupApplication.pending(null, null, NOW);

        assertThatThrownBy(() -> application.leave(NOW))
                .isInstanceOf(NotGroupMemberException.class);
        assertThatThrownBy(() -> application.kick(NOW))
                .isInstanceOf(NotGroupMemberException.class);
    }

    @Test
    void 탈퇴한_멤버가_다시_신청하면_새_신청_시각으로_대기_상태가_된다() {
        GroupApplication application = approved();
        application.leave(NOW.plusDays(1));

        application.reapply(NOW.plusDays(2));

        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.PENDING);
        assertThat(application.getRequestedAt()).isEqualTo(NOW.plusDays(2));
        assertThat(application.getDecidedAt()).isNull();
    }

    @Test
    void 추방된_멤버는_다시_신청할_수_없다() {
        GroupApplication application = approved();
        application.kick(NOW.plusDays(1));

        assertThatThrownBy(() -> application.reapply(NOW.plusDays(2)))
                .isInstanceOf(KickedFromGroupException.class);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.KICKED);
    }

    @Test
    void 대기_중이거나_참여_중인_신청은_다시_신청할_수_없다() {
        GroupApplication pending = GroupApplication.pending(null, null, NOW);
        GroupApplication approved = approved();

        assertThatThrownBy(() -> pending.reapply(NOW))
                .isInstanceOf(AlreadyAppliedException.class);
        assertThatThrownBy(() -> approved.reapply(NOW))
                .isInstanceOf(AlreadyAppliedException.class);
    }

    private GroupApplication approved() {
        GroupApplication application = GroupApplication.pending(null, null, NOW);
        application.approve(NOW);
        return application;
    }
}