package com.kdt.booklog.book.support;

import java.util.Arrays;
import java.util.Optional;

public final class IsbnParser {

    private IsbnParser() {
    }

    public static Optional<String> extractIsbn13(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        return Arrays.stream(raw.trim().split("\\s+"))
                .filter(value -> value.length() == 13)
                .findFirst();
    }
}