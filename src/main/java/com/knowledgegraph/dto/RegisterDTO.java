package com.knowledgegraph.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record RegisterDTO (
        @NotBlank(message = "姓名不为空")
        String username,
        @NotBlank(message = "密码不为空")
        String password,
        @Email
        String email,
        String realName,
        String className,
        String role
){

}
