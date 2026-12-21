package com.kdt.booklog.book.controller;

import com.kdt.booklog.book.dto.BookResponse;
import com.kdt.booklog.book.dto.BookSearchResponse;
import com.kdt.booklog.book.dto.ResolveBookRequest;
import com.kdt.booklog.book.service.BookSearchService;
import com.kdt.booklog.book.service.BookService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/books")
@RequiredArgsConstructor
public class BookController {

    private final BookSearchService bookSearchService;
    private final BookService bookService;

    @GetMapping("/search")
    public BookSearchResponse search(
            @RequestParam @NotBlank String query,
            @RequestParam(defaultValue = "1") @Min(1) @Max(50) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size
    ) {
        return bookSearchService.search(query, page, size);
    }

    /**
     * ISBN에 해당하는 우리 DB의 책을 돌려준다. 없으면 카카오에서 조회해 저장한다.
     */
    @PostMapping
    public BookResponse resolve(@Valid @RequestBody ResolveBookRequest request) {
        return bookService.resolve(request.isbn());
    }

    @GetMapping("/{bookId}")
    public BookResponse getBook(@PathVariable Long bookId) {
        return bookService.getBook(bookId);
    }
}