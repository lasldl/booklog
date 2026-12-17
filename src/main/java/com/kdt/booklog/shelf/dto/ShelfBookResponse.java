package com.kdt.booklog.shelf.dto;

/**
 * 서재에 담긴 책을 가볍게 나열할 때 쓴다. 책 검색의 "서재에 있음" 표시,
 * 책 상세의 기록 작성 가능 여부, 모임 만들기의 책 선택 목록에서 사용한다.
 */
public record ShelfBookResponse(
        Long bookId,
        String isbn,
        String title
) {
}