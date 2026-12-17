package com.knowledgegraph.controller;

import com.knowledgegraph.common.Result;
import com.knowledgegraph.service.MaterialService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/materials")
public class MaterialController {
    private final MaterialService materialService;
    public MaterialController (MaterialService materialService){
        this.materialService=materialService;
    }
    @PostMapping("/upload")
    public Result<Long> upload(@RequestParam("file") MultipartFile file,
                               @RequestParam(required = false) String description,
                               @RequestParam(required = false) String keywords,
                               HttpServletRequest request) throws IOException {
        Long id= materialService.upload(file,description,keywords, (Long) request.getAttribute("userId"));
        return Result.success(id);
    }
}
