package com.knowledgegraph.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.knowledgegraph.dto.LoginDTO;
import com.knowledgegraph.dto.RegisterDTO;
import com.knowledgegraph.entity.User;
import com.knowledgegraph.vo.LoginVO;

public interface UserService extends IService<User> {
    void register(RegisterDTO dto);
    LoginVO login(LoginDTO dto);
}
