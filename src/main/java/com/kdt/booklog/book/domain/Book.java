package com.kdt.booklog.book.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Book {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 13)
    private String isbn;

    @Column(nullable = false)
    private String title;

    private String authors;        // "저자1, 저자2"
    private String publisher;
    private String thumbnailUrl;
    private LocalDate publishedDate;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public Book(String isbn, String title, String authors, String publisher,
                String thumbnailUrl, LocalDate publishedDate) {
        this.isbn = isbn;
        this.title = title;
        this.authors = authors;
        this.publisher = publisher;
        this.thumbnailUrl = thumbnailUrl;
        this.publishedDate = publishedDate;
        this.createdAt = LocalDateTime.now();
    }
}