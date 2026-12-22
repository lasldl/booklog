package com.kdt.booklog.member.oauth;

public record NaverProfileResponse(String resultcode, String message, Profile response) {

    public record Profile(String id, String nickname) {
    }
}