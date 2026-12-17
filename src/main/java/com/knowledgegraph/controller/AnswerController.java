package com.knowledgegraph.controller;

import com.knowledgegraph.entity.StudentAnswer;
import com.knowledgegraph.service.AnswerService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/answers")
public class AnswerController {

    private final AnswerService answerService;

    public AnswerController(AnswerService answerService) {
        this.answerService = answerService;
    }

    @PostMapping("/submit")
    public StudentAnswer submit(@RequestBody SubmitRequest req, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId"); // 拦截器塞进去的，Long 强转
        return answerService.submit(userId, req.questionId, req.answer, req.timeSpent);
    }

    @GetMapping("/question/{questionId}")
    public List<StudentAnswer> listByQuestion(@PathVariable Long questionId) {
        return answerService.listByQuestion(questionId);
    }

    public static class SubmitRequest {
        public Long questionId;
        public String answer;
        public Integer timeSpent;
    }
}