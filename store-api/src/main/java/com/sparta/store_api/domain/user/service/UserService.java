package com.sparta.store_api.domain.user.service;

import com.sparta.store_api.domain.user.dto.request.SignupRequest;
import com.sparta.store_api.domain.user.dto.response.RoleUpdateResponse;
import com.sparta.store_api.domain.user.dto.response.SignupResponse;
import com.sparta.store_api.domain.user.entity.Role;
import com.sparta.store_api.domain.user.entity.User;
import com.sparta.store_api.domain.user.repository.UserRepository;
import com.sparta.store_api.global.exception.BusinessException;
import com.sparta.store_api.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public boolean isEmailAvailable(String email) {
        return !userRepository.existsByEmail(email);
    }

    @Transactional
    public SignupResponse signup(SignupRequest request) {

        if (userRepository.existsByEmail(request.email())) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }

        User user = User.create(
            request.email(),
            passwordEncoder.encode(request.password()),
            request.name(),
            request.phone()
        );

        try {
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }

        return SignupResponse.from(user);
    }

    @Transactional
    public RoleUpdateResponse changeRole(Long adminId, Long targetUserId, Role role) {

        if (adminId.equals(targetUserId)) {
            throw new BusinessException(ErrorCode.CANNOT_CHANGE_OWN_ROLE);
        }

        User user = userRepository.findById(targetUserId)
            .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND_USER));

        user.changeRole(role);
        return RoleUpdateResponse.from(user);
    }
}
