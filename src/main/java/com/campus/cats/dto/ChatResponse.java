package com.campus.cats.dto;

public class ChatResponse {
    private String reply;
    private String conversationId;
    private Long timestamp;

    // 无参构造函数
    public ChatResponse() {
    }

    // 全参构造函数
    public ChatResponse(String reply, String conversationId, Long timestamp) {
        this.reply = reply;
        this.conversationId = conversationId;
        this.timestamp = timestamp;
    }

    // 单参构造函数
    public ChatResponse(String reply) {
        this.reply = reply;
        this.timestamp = System.currentTimeMillis();
    }

    // Getter和Setter
    public String getReply() {
        return reply;
    }

    public void setReply(String reply) {
        this.reply = reply;
    }

    public String getConversationId() {
        return conversationId;
    }

    public void setConversationId(String conversationId) {
        this.conversationId = conversationId;
    }

    public Long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Long timestamp) {
        this.timestamp = timestamp;
    }
}