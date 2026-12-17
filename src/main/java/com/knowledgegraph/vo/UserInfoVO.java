package com.knowledgegraph.vo;

public record UserInfoVO (
        Long id,
        String username,
        String role,
        String email,
        String realName,
        String className
){
}
