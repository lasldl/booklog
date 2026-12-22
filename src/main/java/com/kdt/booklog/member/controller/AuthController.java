package com.kdt.booklog.member.controller;

import com.kdt.booklog.member.dto.AuthorizeUrlResponse;
import com.kdt.booklog.member.dto.LoginRequest;
import com.kdt.booklog.member.dto.MemberResponse;
import com.kdt.booklog.member.dto.NaverLoginRequest;
import com.kdt.booklog.member.dto.RefreshTokenRequest;
import com.kdt.booklog.member.dto.SignupRequest;
import com.kdt.booklog.member.dto.TokenResponse;
import com.kdt.booklog.member.service.MemberService;
import com.kdt.booklog.member.service.NaverLoginService;
import com.kdt.booklog.member.service.TokenService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final MemberService memberService;
    private final TokenService tokenService;
    private final NaverLoginService naverLoginService;

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public MemberResponse signup(@Valid @RequestBody SignupRequest request) {
        return memberService.signup(request);
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return memberService.login(request);
    }

    @GetMapping("/naver/authorize-url")
    public AuthorizeUrlResponse naverAuthorizeUrl(
            @RequestParam @NotBlank @Size(max = 100) String state) {
        return naverLoginService.getAuthorizeUrl(state);
    }

    @PostMapping("/naver/login")
    public TokenResponse naverLogin(@Valid @RequestBody NaverLoginRequest request) {
        return naverLoginService.login(request.code(), request.state());
    }

    @PostMapping("/token/refresh")
    public TokenResponse refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return tokenService.refresh(request.refreshToken());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshTokenRequest request) {
        tokenService.logout(request.refreshToken());
    }
}