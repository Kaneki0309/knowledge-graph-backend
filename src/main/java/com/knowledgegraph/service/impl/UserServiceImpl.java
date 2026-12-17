package com.knowledgegraph.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.knowledgegraph.common.ResultCode;
import com.knowledgegraph.dto.LoginDTO;
import com.knowledgegraph.dto.RegisterDTO;
import com.knowledgegraph.entity.User;
import com.knowledgegraph.exception.BusinessException;
import com.knowledgegraph.mapper.UserMapper;
import com.knowledgegraph.service.UserService;
import com.knowledgegraph.util.JwtUtil;
import com.knowledgegraph.util.PasswordUtil;
import com.knowledgegraph.vo.LoginVO;
import com.knowledgegraph.vo.UserInfoVO;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {
    private final PasswordUtil passwordUtil;
    private final JwtUtil jwtUtil;

    // 构造器注入（推荐，比 @Autowired 字段注入更利于测试）
    public UserServiceImpl(PasswordUtil passwordUtil, JwtUtil jwtUtil) {
        this.passwordUtil = passwordUtil;
        this.jwtUtil = jwtUtil;
    }

    @Override
    public void register(RegisterDTO dto) {
        // 1. 查重：username 是否已存在
        QueryWrapper<User> qw = new QueryWrapper<>();
        qw.eq("username", dto.username());
        User exist = this.getOne(qw);
        if (exist != null) {
            throw new BusinessException(ResultCode.USER_EXIST);
        }

        // 2. 组装新用户
        User user = new User();
        user.setUsername(dto.username());
        user.setPassword(passwordUtil.encode(dto.password())); // BCrypt 加密
        user.setEmail(dto.email());
        user.setRealName(dto.realName());
        user.setClassName(dto.className());
        // role 空就给默认 "student"，绝不信前端直接塞 admin
        user.setRole(dto.role() != null && !dto.role().isBlank() ? dto.role() : "student");
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());

        // 3. 入库
        this.save(user);
    }

    @Override
    public LoginVO login(LoginDTO dto) {
        // 1. 按 username 查用户
        QueryWrapper<User> qw = new QueryWrapper<>();
        qw.eq("username", dto.username());
        User user = this.getOne(qw);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST);
        }

        // 2. 比对密码
        if (!passwordUtil.matches(dto.password(), user.getPassword())) {
            throw new BusinessException(ResultCode.PASSWORD_ERROR);
        }

        // 3. 生成 token
        String token = jwtUtil.generateToken(user.getUsername(),user.getId());

        // 4. 组装 VO 返回（User -> UserInfoVO -> LoginVO）
        UserInfoVO info = new UserInfoVO(
                user.getId(),
                user.getUsername(),
                user.getRole(),
                user.getEmail(),
                user.getRealName(),
                user.getClassName()
        );
        return new LoginVO(token, info);
    }
}
