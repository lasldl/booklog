package com.kdt.booklog.shelf.controller;

import com.kdt.booklog.global.dto.PageResponse;
import com.kdt.booklog.shelf.domain.ReadingStatus;
import com.kdt.booklog.shelf.dto.AddShelfRequest;
import com.kdt.booklog.shelf.dto.ChangeStatusRequest;
import com.kdt.booklog.shelf.dto.ShelfBookResponse;
import com.kdt.booklog.shelf.dto.ShelfItemResponse;
import com.kdt.booklog.shelf.service.ShelfService;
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

import java.util.List;

@RestController
@RequestMapping("/api/v1/shelf")
@RequiredArgsConstructor
public class ShelfController {

    private final ShelfService shelfService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ShelfItemResponse add(@AuthenticationPrincipal Long memberId,
                                 @Valid @RequestBody AddShelfRequest request) {
        return shelfService.add(memberId, request);
    }

    @GetMapping
    public PageResponse<ShelfItemResponse> getMyShelf(
            @AuthenticationPrincipal Long memberId,
            @RequestParam(required = false) ReadingStatus status,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        return shelfService.getMyShelf(memberId, status, page, size);
    }

    @GetMapping("/books")
    public List<ShelfBookResponse> getShelfBooks(@AuthenticationPrincipal Long memberId) {
        return shelfService.getShelfBooks(memberId);
    }

    @PatchMapping("/{id}/status")
    public ShelfItemResponse changeStatus(@AuthenticationPrincipal Long memberId,
                                          @PathVariable Long id,
                                          @Valid @RequestBody ChangeStatusRequest request) {
        return shelfService.changeStatus(memberId, id, request.status());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@AuthenticationPrincipal Long memberId,
                       @PathVariable Long id) {
        shelfService.remove(memberId, id);
    }
}