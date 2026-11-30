package com.kdt.booklog.member.service;

import com.kdt.booklog.global.security.JwtProvider;
import com.kdt.booklog.member.domain.Member;
import com.kdt.booklog.member.dto.LoginRequest;
import com.kdt.booklog.member.dto.MemberResponse;
import com.kdt.booklog.member.dto.SignupRequest;
import com.kdt.booklog.member.dto.TokenResponse;
import com.kdt.booklog.member.exception.DuplicateLoginIdException;
import com.kdt.booklog.member.exception.LoginFailedException;
import com.kdt.booklog.member.exception.MemberNotFoundException;
import com.kdt.booklog.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MemberService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;

    @Transactional
    public MemberResponse signup(SignupRequest request) {
        if (memberRepository.existsByLoginId(request.loginId())) {
            throw new DuplicateLoginIdException();
        }
        Member member = memberRepository.save(new Member(
                request.loginId(),
                passwordEncoder.encode(request.password()),
                request.nickname()
        ));
        return MemberResponse.from(member);
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest request) {
        Member member = memberRepository.findByLoginId(request.loginId())
                .filter(found -> passwordEncoder.matches(request.password(), found.getPassword()))
                .orElseThrow(LoginFailedException::new);
        return new TokenResponse(jwtProvider.createAccessToken(member.getId()));
    }

    @Transactional(readOnly = true)
    public MemberResponse getMe(Long memberId) {
        return memberRepository.findById(memberId)
                .map(MemberResponse::from)
                .orElseThrow(MemberNotFoundException::new);
    }
}