package com.kdt.booklog.record.controller;

import com.kdt.booklog.global.dto.PageResponse;
import com.kdt.booklog.record.domain.RecordSort;
import com.kdt.booklog.record.domain.Visibility;
import com.kdt.booklog.record.dto.CreateRecordRequest;
import com.kdt.booklog.record.dto.RecordResponse;
import com.kdt.booklog.record.dto.UpdateRecordRequest;
import com.kdt.booklog.record.service.RecordService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class RecordController {

    private final RecordService recordService;

    @PostMapping("/records")
    @ResponseStatus(HttpStatus.CREATED)
    public RecordResponse create(@AuthenticationPrincipal Long memberId,
                                 @Valid @RequestBody CreateRecordRequest request) {
        return recordService.create(memberId, request);
    }

    @GetMapping("/records/{id}")
    public RecordResponse getOne(@AuthenticationPrincipal Long viewerId,
                                 @PathVariable Long id) {
        return recordService.getOne(viewerId, id);
    }

    @GetMapping("/members/me/records")
    public PageResponse<RecordResponse> getMyRecords(
            @AuthenticationPrincipal Long memberId,
            @RequestParam(required = false) Visibility visibility,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        return recordService.getMyRecords(memberId, visibility, page, size);
    }

    @GetMapping("/books/{bookId}/records")
    public PageResponse<RecordResponse> getPublicRecordsOfBook(
            @PathVariable Long bookId,
            @RequestParam(defaultValue = "LATEST") RecordSort sort,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        return recordService.getPublicRecordsOfBook(bookId, sort, page, size);
    }

    @PatchMapping("/records/{id}")
    public RecordResponse update(@AuthenticationPrincipal Long memberId,
                                 @PathVariable Long id,
                                 @Valid @RequestBody UpdateRecordRequest request) {
        return recordService.update(memberId, id, request);
    }

    @DeleteMapping("/records/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Long memberId,
                       @PathVariable Long id) {
        recordService.delete(memberId, id);
    }
}