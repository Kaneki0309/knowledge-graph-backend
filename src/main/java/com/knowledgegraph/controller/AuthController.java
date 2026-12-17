package com.knowledgegraph.controller;

import com.knowledgegraph.common.Result;
import com.knowledgegraph.dto.LoginDTO;
import com.knowledgegraph.dto.RegisterDTO;
import com.knowledgegraph.service.UserService;
import com.knowledgegraph.vo.LoginVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
    @RequestMapping("/api/auth")
    public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
            this.userService = userService;
        }
    @PostMapping("/register")
    public Result<Void> register(@Valid @RequestBody RegisterDTO dto) {
        userService.register(dto);
        return Result.success(null);   // 注册成功，无数据返回
    }
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO dto){
        LoginVO vo=userService.login(dto);
        return Result.success(vo);
    }

}
