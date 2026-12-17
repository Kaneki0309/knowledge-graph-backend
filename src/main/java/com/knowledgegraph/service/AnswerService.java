package com.knowledgegraph.service;

import com.knowledgegraph.entity.StudentAnswer;
import java.util.List;

public interface AnswerService {
    StudentAnswer submit(Long studentId, Long questionId, String answer, Integer timeSpent);
    List<StudentAnswer> listByQuestion(Long questionId);
}
