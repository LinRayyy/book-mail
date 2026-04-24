package com.mall.dto;

import java.util.List;

public class AIChatResponse {

    private String summary;
    private List<RecommendationResult> recommendations;

    public AIChatResponse() {}

    public AIChatResponse(String summary, List<RecommendationResult> recommendations) {
        this.summary = summary;
        this.recommendations = recommendations;
    }

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    public List<RecommendationResult> getRecommendations() { return recommendations; }
    public void setRecommendations(List<RecommendationResult> recommendations) {
        this.recommendations = recommendations;
    }
}
