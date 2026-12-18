package com.campus.cats.dto;

public class ChatRequest {
    private String message;
    private String conversationId;

    // 无参构造函数
    public ChatRequest() {
    }

    // Getter和Setter
    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getConversationId() {
        return conversationId;
    }

    public void setConversationId(String conversationId) {
        this.conversationId = conversationId;
    }
}