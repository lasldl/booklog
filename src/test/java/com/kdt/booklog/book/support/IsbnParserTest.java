package com.kdt.booklog.book.support;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class IsbnParserTest {

    @Test
    void 십자리와_십삼자리가_함께_오면_십삼자리를_고른다() {
        assertThat(IsbnParser.extractIsbn13("8979149719 9788979149715"))
                .contains("9788979149715");
    }

    @Test
    void 십삼자리만_오면_그대로_반환한다() {
        assertThat(IsbnParser.extractIsbn13("9788979149715"))
                .contains("9788979149715");
    }

    @Test
    void 십자리만_오면_빈_값을_반환한다() {
        assertThat(IsbnParser.extractIsbn13("8979149719")).isEmpty();
    }

    @Test
    void 빈_문자열이나_null이면_빈_값을_반환한다() {
        assertThat(IsbnParser.extractIsbn13("")).isEmpty();
        assertThat(IsbnParser.extractIsbn13(null)).isEmpty();
    }

    @Test
    void 앞뒤나_사이에_공백이_여러_개여도_처리한다() {
        assertThat(IsbnParser.extractIsbn13("  8979149719   9788979149715 "))
                .contains("9788979149715");
    }
}