package com.school.party.domain.user.controller;

import com.school.party.domain.user.dto.SchoolRegisterRequest;
import com.school.party.domain.user.dto.SendMailCodeRequest;
import com.school.party.domain.user.dto.VerifyMailCodeRequest;
import com.school.party.domain.user.entity.User;
import com.school.party.domain.user.service.SchoolEmailAuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth/school-email")
@RequiredArgsConstructor
public class SchoolEmailAuthController {

    /**
     * 인증번호를 확인한 브라우저 세션에만 남기는 "인증한 이메일" 표시.
     * 가입은 같은 세션에서만 할 수 있어, 남이 인증한 이메일로 가입을 가로챌 수 없다.
     * 프론트는 모든 요청에 세션 쿠키를 보내므로(credentials: include) 프론트 변경이 필요 없다.
     */
    static final String SIGNUP_VERIFIED_EMAIL = SchoolEmailAuthController.class.getName() + ".signupVerifiedEmail";

    private final SchoolEmailAuthService schoolEmailAuthService;

    /** 인증코드 발송 API */
    @PostMapping("/send-code")
    public ResponseEntity<String> sendCode(@Valid @RequestBody SendMailCodeRequest request) {
        schoolEmailAuthService.sendVerificationCode(request);
        return ResponseEntity.ok("학교 이메일로 인증 코드가 발송되었습니다.");
    }

    /** 인증코드 검증 API */
    @PostMapping("/verify-code")
    public ResponseEntity<String> verifyCode(@Valid @RequestBody VerifyMailCodeRequest request, HttpServletRequest http) {
        String email = schoolEmailAuthService.verifyCode(request);
        http.getSession(true).setAttribute(SIGNUP_VERIFIED_EMAIL, email);
        return ResponseEntity.ok("학교 이메일 인증이 성공적으로 완료되었습니다.");
    }

    /** 최종 회원가입 완료 API */
    @PostMapping("/register")
    public ResponseEntity<Long> register(@Valid @RequestBody SchoolRegisterRequest request, HttpServletRequest http) {
        HttpSession session = http.getSession(false);
        String verifiedInSession = session == null ? null : (String) session.getAttribute(SIGNUP_VERIFIED_EMAIL);
        User registeredUser = schoolEmailAuthService.registerWithSchoolEmail(request, verifiedInSession);
        session.removeAttribute(SIGNUP_VERIFIED_EMAIL);
        return ResponseEntity.ok(registeredUser.getId());
    }
}