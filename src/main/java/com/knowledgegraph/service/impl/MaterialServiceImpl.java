package com.knowledgegraph.service.impl;

import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.knowledgegraph.entity.Material;
import com.knowledgegraph.mapper.MaterialMapper;
import com.knowledgegraph.service.MaterialService;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.UUID;
@Service
public class MaterialServiceImpl extends ServiceImpl<MaterialMapper, Material> implements MaterialService {
    private final MaterialMapper mapper;
    public MaterialServiceImpl(MaterialMapper mapper){
        this.mapper=mapper;
    }

    @Override
    public Long upload(MultipartFile file, String description, String keywords, Long userId) throws IOException {
        String originalName = file.getOriginalFilename();
        String ext = originalName.substring(originalName.lastIndexOf('.'));   // 含点，如 ".pdf"

        // 2. 扩展名 → fileType 枚举（必须大写！）
        String fileType = switch (ext.toLowerCase()) {
            case ".pdf" -> "PDF";
            case ".doc" -> "DOC";
            case ".docx" -> "DOCX";
            case ".ppt" -> "PPT";
            case ".pptx" -> "PPTX";
            case ".jpg", ".jpeg", ".png", ".gif" -> "IMAGE";
            case ".mp4", ".avi" -> "VIDEO";
            default -> "OTHER";
        };

        // 3. 落盘：项目根/uploads/materials/UUID原名
        String filename = UUID.randomUUID() + ext;
        File dir = new File(System.getProperty("user.dir"), "uploads/materials");
        if (!dir.exists()) dir.mkdirs();
        file.transferTo(new File(dir, filename));

        // 4. 组装实体入库
        Material m = new Material();
        m.setFilePath("uploads/materials/" + filename);
        m.setFilename(filename);
        m.setOriginalName(originalName);
        m.setFileType(fileType);
        m.setFileSize(file.getSize());
        m.setDescription(description);
        m.setKeywords(keywords);
        m.setUserId(userId);
        m.setStatus("COMPLETED");
        m.setApprovalStatus("PENDING");
        m.setUploadTime(LocalDateTime.now());
        this.save(m);
        return m.getId();
    }
}
