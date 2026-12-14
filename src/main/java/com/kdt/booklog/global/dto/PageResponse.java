package com.kdt.booklog.global.dto;

import org.springframework.data.domain.Slice;

import java.util.List;
import java.util.function.Function;

public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        boolean hasNext
) {

    public static <E, T> PageResponse<T> of(Slice<E> slice, Function<E, T> mapper) {
        return new PageResponse<>(
                slice.getContent().stream().map(mapper).toList(),
                slice.getNumber() + 1,
                slice.getSize(),
                slice.hasNext()
        );
    }
}