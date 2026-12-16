package com.sparta.store_api.domain.user.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignupRequest (

    @NotBlank(message = "이메일은 피리수입니다.")
    @Email(message = "이메일 형식이 올바르지 않습니다.")
    @Size(max = 100)
    String email,

    @NotBlank(message = "비밀번호는 필수입니다.")
    @Size(min = 8, max = 64, message = "비밀번호는 8자 이상 64자 이하입니다.")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[^A-Za-z\\d]).+$",
        message = "비밀번호는 영문, 숫자, 특수문자를 모두 포함해야 합니다.")
    String password,

    @NotBlank(message = "비밀번호 확인은 필수입니다.")
    String passwordConfirm,

    @NotBlank(message = "이름은 필수입니다.")
    @Size(max = 20, message = "이름은 20자 이하입니다.")
    String name,

    @NotBlank(message = "휴대폰 번호는 필수입니다.")
    @Pattern(regexp = "^010-\\d{4}-\\d{4}$", message = "휴대폰 번호는 010-0000-0000 형식입니다.")
    String phone
) {
    @JsonIgnore
    @AssertTrue(message = "비밀번호와 비밀번호 확인이 일치하지 않습니다.")
    public boolean isPasswordConfirmed() {
        return password == null || password.equals(passwordConfirm);
    }

    @Override
    public String toString() {
        return "SignupRequest[email=" + email + ", name=" + name + "]";
    }
}
