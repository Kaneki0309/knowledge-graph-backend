package com.knowledgegraph.controller;

import com.knowledgegraph.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class PingController {
    @Autowired
    private UserMapper userMapper;
    @GetMapping("/ping")
    public long ping(){
    return userMapper.selectCount(null);
}
}
