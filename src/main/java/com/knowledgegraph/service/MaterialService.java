package com.knowledgegraph.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.knowledgegraph.entity.Material;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface MaterialService extends IService<Material> {
    Long upload(MultipartFile file, String description, String keywords, Long userId)throws IOException;
}
