package com.mall.controller;

import com.mall.dto.AIChatRequest;
import com.mall.dto.AIChatResponse;
import com.mall.service.AIService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
public class AIController {

    private final AIService aiService;

    public AIController(AIService aiService) {
        this.aiService = aiService;
    }

    @PostMapping("/chat")
    public AIChatResponse chat(@Valid @RequestBody AIChatRequest request) {
        return aiService.recommend(request.getMessage());
    }
}
