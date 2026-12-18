package com.kdt.booklog.record.controller;

import com.kdt.booklog.record.dto.LikeResponse;
import com.kdt.booklog.record.service.RecordLikeService;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class RecordLikeController {

    private final RecordLikeService likeService;

    @PostMapping("/records/{id}/likes")
    public LikeResponse like(@AuthenticationPrincipal Long memberId,
                             @PathVariable Long id) {
        return likeService.like(memberId, id);
    }

    @DeleteMapping("/records/{id}/likes")
    public LikeResponse unlike(@AuthenticationPrincipal Long memberId,
                               @PathVariable Long id) {
        return likeService.unlike(memberId, id);
    }

    /**
     * 화면에 보이는 기록들 중 내가 좋아요를 누른 기록의 id만 돌려준다. 예: ?recordIds=1,2,3
     */
    @GetMapping("/members/me/likes")
    public List<Long> getLikedRecordIds(@AuthenticationPrincipal Long memberId,
                                        @RequestParam @Size(max = 50) List<Long> recordIds) {
        return likeService.getLikedRecordIds(memberId, recordIds);
    }
}