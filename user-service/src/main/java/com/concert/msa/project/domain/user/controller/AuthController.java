package com.concert.msa.project.domain.user.controller;

import com.concert.msa.project.domain.user.dto.request.LoginRequest;
import com.concert.msa.project.domain.user.dto.request.SignUpRequest;
import com.concert.msa.project.domain.user.dto.response.LoginResponse;
import com.concert.msa.project.domain.user.service.AuthService;
import com.concert.msa.project.global.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "회원가입", description = "이메일 중복검사 후 회원을 등록합니다.")
    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Void> signUp(@Valid @RequestBody SignUpRequest request) {
        authService.signUp(request);
        return ApiResponse.ok();
    }

    @Operation(summary = "로그인", description = "이메일/비밀번호로 인증 후 Redis Session을 발급합니다.")
    @PostMapping("/login")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request,
            HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse,
            HttpSession httpSession) {
        LoginResponse loginResponse = authService.login(request, httpServletRequest,
                httpServletResponse, httpSession);
        return ApiResponse.ok(loginResponse);
    }

    @Operation(summary = "로그아웃", description = "세션을 무효화하고 로그아웃합니다.")
    @GetMapping("/logout")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<Void> logout(HttpServletRequest request) {
        authService.logout(request);
        return ApiResponse.ok();
    }

    @Operation(summary = "내 정보 조회", description = "세션 기반으로 로그인된 사용자의 정보를 조회합니다.")
    @GetMapping("/me")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<LoginResponse> getMyInfo(HttpServletRequest request) {
        LoginResponse loginResponse = authService.getMyInfo(request);
        return ApiResponse.ok(loginResponse);
    }
}
