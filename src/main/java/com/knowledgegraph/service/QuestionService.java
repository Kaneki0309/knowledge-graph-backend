package com.knowledgegraph.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.knowledgegraph.entity.Question;

import java.io.IOException;
import java.util.List;

public interface QuestionService extends IService<Question> {
    List<Long> generate(Long materialId, Long creatorId) throws IOException;
    List<Question> listByMaterialId(Long materialId);
}
