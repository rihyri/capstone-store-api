package com.sparta.store_api.domain.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.sparta.store_api.domain.user.dto.request.SignupRequest;
import com.sparta.store_api.domain.user.dto.response.SignupResponse;
import com.sparta.store_api.domain.user.entity.Role;
import com.sparta.store_api.domain.user.entity.User;
import com.sparta.store_api.domain.user.repository.UserRepository;
import com.sparta.store_api.global.exception.BusinessException;
import com.sparta.store_api.global.exception.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    UserRepository userRepository;

    @Mock
    PasswordEncoder passwordEncoder;

    @InjectMocks
    UserService userService;

    private final SignupRequest request
        = new SignupRequest("test@gmail.com", "Passw0rd!", "Passw0rd!", "테스트", "010-1234-5678");

    @Test
    @DisplayName("가입 성공 : 비밀번호는 암호회되어 저장되고 권한은 USER")
    void signup_success() {

        given(userRepository.existsByEmail(request.email())).willReturn(false);
        given(passwordEncoder.encode("Passw0rd!")).willReturn("encoded");
        given(userRepository.saveAndFlush(any(User.class))).willAnswer(inv -> inv.getArgument(0));

        SignupResponse response = userService.signup(request);

        assertThat(response.email()).isEqualTo("test@gmail.com");
        assertThat(response.role()).isEqualTo(Role.USER);
        verify(passwordEncoder).encode("Passw0rd!");
    }

    @Test
    @DisplayName("이미 가입된 이메일이면 DUPLICATE_EMAIL")
    void signup_duplicate() {

        given(userRepository.existsByEmail(request.email())).willReturn(true);

        assertThatThrownBy(() -> userService.signup(request))
            .isInstanceOf(BusinessException.class)
            .extracting("errorCode").isEqualTo(ErrorCode.DUPLICATE_EMAIL);

        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("동시 가입으로 unique 제약에 걸려도 DUPLICATE_EMAIL")
    void signup_duplicate_race() {

        given(userRepository.existsByEmail(request.email())).willReturn(false);
        given(passwordEncoder.encode(any())).willReturn("encoded");
        given(userRepository.saveAndFlush(any(User.class))).willThrow(new DataIntegrityViolationException("uk_users_email"));

        assertThatThrownBy(() -> userService.signup(request))
            .isInstanceOf(BusinessException.class)
            .extracting("errorCode").isEqualTo(ErrorCode.DUPLICATE_EMAIL);
    }
}