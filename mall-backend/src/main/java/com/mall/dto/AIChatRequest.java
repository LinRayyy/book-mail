package com.mall.dto;

import jakarta.validation.constraints.NotBlank;

public class AIChatRequest {

    @NotBlank(message = "描述内容不能为空")
    private String message;

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
