package com.mall.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.dto.AIChatResponse;
import com.mall.dto.RecommendationResult;
import com.mall.entity.Product;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AIService {

    private final ProductService productService;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${deepseek.api-key}")
    private String apiKey;

    @Value("${deepseek.model:deepseek-chat}")
    private String model;

    private static final String API_URL = "https://api.deepseek.com/chat/completions";

    public AIService(ProductService productService, RestTemplate restTemplate, ObjectMapper objectMapper) {
        this.productService = productService;
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }

    public AIChatResponse recommend(String userMessage) {
        List<Product> allProducts = productService.findAll();

        String productContext = allProducts.stream()
                .map(p -> String.format(
                        "[ID:%d] 书名：%s | 分类：%s | 价格：%.2f | 好评率：%.1f%% | 标签：%s | 简介：%s",
                        p.getId(), p.getName(), p.getCategory(), p.getPrice(),
                        p.getRating(), p.getTags(), p.getDescription()))
                .collect(Collectors.joining("\n"));

        String systemPrompt = """
                你是一个专业的电商导购助手，以下是店铺中所有可售图书的信息：

                %s

                请根据用户的描述，结合以下规则推荐 2-3 本最合适的书籍：
                1. 匹配度：书的内容和描述与用户需求的相关性
                2. 好评率权重：同等匹配度下，优先推荐好评率更高的书

                请严格按照以下 JSON 格式返回（不要包含 markdown 代码块标记），只返回纯 JSON：
                {
                  "summary": "对用户的一句话总结推荐",
                  "recommendations": [
                    { "productId": 数字, "reason": "专业推荐理由（约 50 字，说明为什么推荐这本书以及它的亮点）" }
                  ]
                }
                """.formatted(productContext);

        Map<String, Object> requestBody = buildDeepSeekRequest(systemPrompt, userMessage);

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(API_URL, request, String.class);

            return parseResponse(response.getBody());
        } catch (Exception e) {
            // 如果 DeepSeek 调用失败，返回本地降级推荐
            return fallbackRecommend(userMessage, allProducts);
        }
    }

    private Map<String, Object> buildDeepSeekRequest(String systemPrompt, String userMessage) {
        List<Map<String, String>> messages = List.of(
                Map.of("role", "system", "content", systemPrompt),
                Map.of("role", "user", "content", userMessage)
        );
        return Map.of(
                "model", model,
                "messages", messages,
                "temperature", 0.7,
                "max_tokens", 2048
        );
    }

    private AIChatResponse parseResponse(String responseBody) throws JsonProcessingException {
        JsonNode root = objectMapper.readTree(responseBody);
        String content = root.get("choices").get(0).get("message").get("content").asText();

        // 清理可能的 markdown 代码块标记
        content = content.replace("```json", "").replace("```", "").trim();

        JsonNode result = objectMapper.readTree(content);
        String summary = result.get("summary").asText();

        List<RecommendationResult> recommendations = new ArrayList<>();
        for (JsonNode rec : result.get("recommendations")) {
            recommendations.add(new RecommendationResult(
                    rec.get("productId").asLong(),
                    null,
                    rec.get("reason").asText()
            ));
        }

        // 填充商品名称
        for (RecommendationResult rec : recommendations) {
            try {
                Product p = productService.findById(rec.getProductId());
                rec.setProductName(p.getName());
            } catch (Exception ignored) {}
        }

        return new AIChatResponse(summary, recommendations);
    }

    /**
     * 本地降级推荐：当 DeepSeek API 不可用时，使用关键字匹配 + 好评率排序
     */
    private AIChatResponse fallbackRecommend(String userMessage, List<Product> allProducts) {
        // 中文停用词表（会在原文中直接移除）
        String[] stopWords = {"推荐", "一本", "的", "书", "我", "想", "看", "找", "本",
                "有", "什么", "哪些", "哪个", "怎么", "如何", "可以", "吗", "啊", "呢", "吧"};

        // 预处理：去标点、移除停用词
        String cleaned = userMessage.toLowerCase();
        for (String sw : stopWords) {
            cleaned = cleaned.replace(sw, " ");
        }
        cleaned = cleaned.replaceAll("[\\p{P}\\p{S}，。、！？；：【】《》（）\\s]+", " ").trim();

        // 提取所有 ≥2 字的片段作为候选关键词
        java.util.Set<String> keywordSet = new java.util.LinkedHashSet<>();
        // 方法 A：空格分词
        for (String token : cleaned.split("\\s+")) {
            if (token.length() >= 2) keywordSet.add(token);
        }
        // 方法 B：2-gram（覆盖"计算机"这种被"书"打断的情况）
        String raw = cleaned.replace(" ", "");
        for (int i = 0; i + 1 < raw.length(); i++) {
            String bigram = raw.substring(i, Math.min(i + 2, raw.length()));
            if (bigram.length() == 2) keywordSet.add(bigram);
        }
        // 方法 C：3-gram
        for (int i = 0; i + 2 < raw.length(); i++) {
            String tri = raw.substring(i, Math.min(i + 3, raw.length()));
            if (tri.length() == 3) keywordSet.add(tri);
        }

        // 兜底：如果关键词池仍为空，用原文本的双字组合
        if (keywordSet.isEmpty()) {
            for (int i = 0; i + 1 < userMessage.length(); i++) {
                String bg = userMessage.substring(i, Math.min(i + 2, userMessage.length())).trim();
                if (bg.length() == 2) keywordSet.add(bg);
            }
        }

        List<Product> matched = allProducts.stream()
                .filter(p -> {
                    String name = p.getName().toLowerCase();
                    String category = p.getCategory().toLowerCase();
                    String tags = p.getTags() != null ? p.getTags().toLowerCase() : "";
                    String desc = p.getDescription() != null ? p.getDescription().toLowerCase() : "";
                    for (String kw : keywordSet) {
                        if (name.contains(kw) || category.contains(kw)
                                || tags.contains(kw) || desc.contains(kw)) {
                            return true;
                        }
                    }
                    return false;
                })
                .sorted((a, b) -> Double.compare(b.getRating(), a.getRating()))
                .limit(3)
                .toList();

        List<RecommendationResult> recommendations = matched.stream()
                .map(p -> new RecommendationResult(
                        p.getId(), p.getName(),
                        "根据您的需求，为您推荐「" + p.getName() + "」，好评率 " + p.getRating() + "%。"))
                .toList();

        String summary = recommendations.isEmpty()
                ? "抱歉，没有找到完全匹配的商品。为您推荐店内好评率最高的几本热门书籍："
                : "为您找到 " + recommendations.size() + " 本相关书籍。";

        // 无匹配时按好评率推荐热门商品
        if (recommendations.isEmpty()) {
            recommendations = allProducts.stream()
                    .sorted((a, b) -> Double.compare(b.getRating(), a.getRating()))
                    .limit(3)
                    .map(p -> new RecommendationResult(
                            p.getId(), p.getName(),
                            "热门推荐：「" + p.getName() + "」，好评率 " + p.getRating() + "%，广受读者好评。"))
                    .toList();
        }

        return new AIChatResponse(summary, recommendations);
    }
}
