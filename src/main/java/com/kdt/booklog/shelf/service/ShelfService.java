package com.kdt.booklog.shelf.service;

import com.kdt.booklog.book.domain.Book;
import com.kdt.booklog.book.service.BookService;
import com.kdt.booklog.shelf.domain.ReadingStatus;
import com.kdt.booklog.shelf.domain.ShelfItem;
import com.kdt.booklog.shelf.dto.AddShelfRequest;
import com.kdt.booklog.shelf.dto.ShelfItemResponse;
import com.kdt.booklog.shelf.exception.DuplicateShelfItemException;
import com.kdt.booklog.shelf.exception.ShelfItemNotFoundException;
import com.kdt.booklog.shelf.repository.ShelfItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ShelfService {

    private final ShelfItemRepository shelfItemRepository;
    private final BookService bookService;

    @Transactional
    public ShelfItemResponse add(Long memberId, AddShelfRequest request) {
        Book book = bookService.getOrCreate(request.isbn());

        if (shelfItemRepository.existsByMemberIdAndBookId(memberId, book.getId())) {
            throw new DuplicateShelfItemException();
        }

        ShelfItem item = shelfItemRepository.save(
                new ShelfItem(memberId, book, request.status(), LocalDate.now()));
        return ShelfItemResponse.from(item);
    }

    @Transactional(readOnly = true)
    public List<ShelfItemResponse> getMyShelf(Long memberId, ReadingStatus status) {
        List<ShelfItem> items = (status == null)
                ? shelfItemRepository.findByMemberIdOrderByUpdatedAtDesc(memberId)
                : shelfItemRepository.findByMemberIdAndStatusOrderByUpdatedAtDesc(memberId, status);
        return items.stream()
                .map(ShelfItemResponse::from)
                .toList();
    }

    @Transactional
    public ShelfItemResponse changeStatus(Long memberId, Long itemId, ReadingStatus status) {
        ShelfItem item = findOwnedItem(memberId, itemId);
        item.changeStatus(status, LocalDate.now());
        return ShelfItemResponse.from(item);
    }

    @Transactional
    public void remove(Long memberId, Long itemId) {
        ShelfItem item = findOwnedItem(memberId, itemId);
        shelfItemRepository.delete(item);
    }

    private ShelfItem findOwnedItem(Long memberId, Long itemId) {
        return shelfItemRepository.findByIdAndMemberId(itemId, memberId)
                .orElseThrow(ShelfItemNotFoundException::new);
    }
}