package com.kdt.booklog.shelf.service;

import com.kdt.booklog.book.domain.Book;
import com.kdt.booklog.book.service.BookService;
import com.kdt.booklog.global.dto.PageResponse;
import com.kdt.booklog.shelf.domain.ReadingStatus;
import com.kdt.booklog.shelf.domain.ShelfItem;
import com.kdt.booklog.shelf.dto.AddShelfRequest;
import com.kdt.booklog.shelf.dto.ShelfBookResponse;
import com.kdt.booklog.shelf.dto.ShelfItemResponse;
import com.kdt.booklog.shelf.exception.DuplicateShelfItemException;
import com.kdt.booklog.shelf.exception.ShelfItemNotFoundException;
import com.kdt.booklog.shelf.repository.ShelfItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ShelfService {

    private final ShelfItemRepository shelfItemRepository;
    private final BookService bookService;

    /**
     * 트랜잭션을 걸지 않는다. 책을 처음 담을 때 카카오 API를 호출하는데,
     * 그 응답을 기다리는 동안 DB 커넥션을 붙잡지 않기 위해서다.
     */
    public ShelfItemResponse add(Long memberId, AddShelfRequest request) {
        Book book = bookService.getOrCreate(request.isbn());

        if (shelfItemRepository.existsByMemberIdAndBookId(memberId, book.getId())) {
            throw new DuplicateShelfItemException();
        }

        try {
            ShelfItem item = shelfItemRepository.save(
                    new ShelfItem(memberId, book, request.status(), LocalDate.now()));
            return ShelfItemResponse.from(item);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateShelfItemException();
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<ShelfItemResponse> getMyShelf(Long memberId, ReadingStatus status, int page, int size) {
        Pageable pageable = PageRequest.of(page - 1, size);
        return PageResponse.of(
                (status == null)
                        ? shelfItemRepository.findByMemberIdOrderByUpdatedAtDescIdDesc(memberId, pageable)
                        : shelfItemRepository.findByMemberIdAndStatusOrderByUpdatedAtDescIdDesc(memberId, status, pageable),
                ShelfItemResponse::from
        );
    }

    @Transactional(readOnly = true)
    public List<ShelfBookResponse> getShelfBooks(Long memberId) {
        return shelfItemRepository.findShelfBooks(memberId);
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