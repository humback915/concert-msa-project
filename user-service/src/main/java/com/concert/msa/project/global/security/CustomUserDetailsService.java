package com.concert.msa.project.global.security;

import com.concert.msa.project.domain.user.entity.User;
import com.concert.msa.project.global.enums.UserStatus;
import com.concert.msa.project.domain.user.repository.UserRepository;
import com.concert.msa.project.global.exception.DomainException;
import com.concert.msa.project.global.exception.DomainExceptionCode;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + email));

        if (user.getStatus() == UserStatus.DELETED) {
            throw new DomainException(DomainExceptionCode.DELETED_USER);
        }

        return CustomUserDetails.from(user);
    }
}
