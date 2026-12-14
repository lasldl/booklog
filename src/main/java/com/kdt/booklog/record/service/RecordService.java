package com.kdt.booklog.record.service;

import com.kdt.booklog.book.domain.Book;
import com.kdt.booklog.book.repository.BookRepository;
import com.kdt.booklog.global.dto.PageResponse;
import com.kdt.booklog.member.domain.Member;
import com.kdt.booklog.member.repository.MemberRepository;
import com.kdt.booklog.record.domain.ReadingRecord;
import com.kdt.booklog.record.domain.Visibility;
import com.kdt.booklog.record.dto.CreateRecordRequest;
import com.kdt.booklog.record.dto.RecordResponse;
import com.kdt.booklog.record.dto.UpdateRecordRequest;
import com.kdt.booklog.record.exception.BookNotOnShelfException;
import com.kdt.booklog.record.exception.RecordNotFoundException;
import com.kdt.booklog.record.repository.ReadingRecordRepository;
import com.kdt.booklog.shelf.repository.ShelfItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RecordService {

    private final ReadingRecordRepository recordRepository;
    private final ShelfItemRepository shelfItemRepository;
    private final BookRepository bookRepository;
    private final MemberRepository memberRepository;

    @Transactional
    public RecordResponse create(Long memberId, CreateRecordRequest request) {
        if (!shelfItemRepository.existsByMemberIdAndBookId(memberId, request.bookId())) {
            throw new BookNotOnShelfException();
        }

        Member member = memberRepository.getReferenceById(memberId);
        Book book = bookRepository.getReferenceById(request.bookId());

        ReadingRecord record = recordRepository.save(new ReadingRecord(
                member, book, request.content(), request.rating(), request.visibility()));
        return RecordResponse.from(record);
    }

    @Transactional(readOnly = true)
    public RecordResponse getOne(Long viewerId, Long recordId) {
        return recordRepository.findWithBookAndMemberById(recordId)
                .filter(record -> record.isVisibleTo(viewerId))
                .map(RecordResponse::from)
                .orElseThrow(RecordNotFoundException::new);
    }

    @Transactional(readOnly = true)
    public List<RecordResponse> getMyRecords(Long memberId) {
        return recordRepository.findByMemberIdOrderByCreatedAtDesc(memberId).stream()
                .map(RecordResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<RecordResponse> getPublicRecordsOfBook(Long bookId, int page, int size) {
        return PageResponse.of(
                recordRepository.findByBookIdAndVisibilityOrderByCreatedAtDescIdDesc(
                        bookId, Visibility.PUBLIC, PageRequest.of(page - 1, size)),
                RecordResponse::from
        );
    }

    @Transactional
    public RecordResponse update(Long memberId, Long recordId, UpdateRecordRequest request) {
        ReadingRecord record = findOwnedRecord(memberId, recordId);
        record.update(request.content(), request.rating(), request.visibility());
        return RecordResponse.from(record);
    }

    @Transactional
    public void delete(Long memberId, Long recordId) {
        recordRepository.delete(findOwnedRecord(memberId, recordId));
    }

    private ReadingRecord findOwnedRecord(Long memberId, Long recordId) {
        return recordRepository.findByIdAndMemberId(recordId, memberId)
                .orElseThrow(RecordNotFoundException::new);
    }
}