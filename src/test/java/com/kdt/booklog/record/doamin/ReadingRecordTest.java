package com.kdt.booklog.record.domain;

import com.kdt.booklog.member.domain.Member;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

class ReadingRecordTest {

    private static final Long OWNER_ID = 1L;
    private static final Long OTHER_ID = 2L;

    @Test
    void 공개_기록은_누구나_볼_수_있다() {
        ReadingRecord record = recordWith(Visibility.PUBLIC);

        assertThat(record.isVisibleTo(OWNER_ID)).isTrue();
        assertThat(record.isVisibleTo(OTHER_ID)).isTrue();
        assertThat(record.isVisibleTo(null)).isTrue();
    }

    @Test
    void 비공개_기록은_작성자만_볼_수_있다() {
        ReadingRecord record = recordWith(Visibility.PRIVATE);

        assertThat(record.isVisibleTo(OWNER_ID)).isTrue();
        assertThat(record.isVisibleTo(OTHER_ID)).isFalse();
    }

    @Test
    void 비공개_기록은_로그인하지_않은_사람이_볼_수_없다() {
        ReadingRecord record = recordWith(Visibility.PRIVATE);

        assertThat(record.isVisibleTo(null)).isFalse();
    }

    private ReadingRecord recordWith(Visibility visibility) {
        Member owner = new Member("owner01", "encoded", "작성자");
        ReflectionTestUtils.setField(owner, "id", OWNER_ID);
        return new ReadingRecord(owner, null, "감상", 5, visibility);
    }
}