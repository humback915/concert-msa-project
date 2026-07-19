package com.concert.msa.project.domain.user.service;

import com.concert.msa.project.domain.user.dto.request.LoginRequest;
import com.concert.msa.project.domain.user.dto.request.SignUpRequest;
import com.concert.msa.project.domain.user.dto.response.LoginResponse;
import com.concert.msa.project.domain.user.entity.User;
import com.concert.msa.project.domain.user.mapper.UserMapper;
import com.concert.msa.project.global.enums.UserRole;
import com.concert.msa.project.global.enums.UserStatus;
import com.concert.msa.project.domain.user.repository.UserRepository;
import com.concert.msa.project.global.exception.DomainException;
import com.concert.msa.project.global.exception.DomainExceptionCode;
import com.concert.msa.project.global.security.CustomUserDetails;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;

    @Transactional
    public void signUp(SignUpRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DomainException(DomainExceptionCode.EXISTS_EMAIL);
        }

        userRepository.save(User.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .name(request.getName())
                .gender(request.getGender())
                .birthDate(request.getBirthDate())
                .phone(request.getPhone())
                .role(UserRole.USER)
                .status(UserStatus.ACTIVE)
                .build());
    }

    @Transactional
    public LoginResponse login(LoginRequest loginRequest, HttpServletRequest request,
            HttpServletResponse response, HttpSession session) {

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        loginRequest.getEmail(),
                        loginRequest.getPassword()
                )
        );

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);

        securityContextRepository.saveContext(context, request, response);

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();

        session.setAttribute("userId", userDetails.getUserId());
        session.setAttribute("email", userDetails.getEmail());

        User user = userRepository.findById(userDetails.getUserId())
                .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_USER));

        return userMapper.toLoginResponse(user);
    }

    public void logout(HttpServletRequest request) {
        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }

    @Transactional(readOnly = true)
    public LoginResponse getMyInfo(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            throw new DomainException(DomainExceptionCode.NOT_FOUND_USER_SESSION);
        }

        Long userId = (Long) session.getAttribute("userId");
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_USER));

        return userMapper.toLoginResponse(user);
    }
}
