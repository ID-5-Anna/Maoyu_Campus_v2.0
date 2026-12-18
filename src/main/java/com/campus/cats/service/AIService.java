package com.campus.cats.service;

import com.campus.cats.dto.ChatRequest;
import com.campus.cats.dto.ChatResponse;
import com.campus.cats.entity.Cat;
import com.campus.cats.repository.CatRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AIService {

    @Value("${llm.api.url:https://chat.ecnu.edu.cn/open/api/v1/chat/completions}")
    private String llmApiUrl;

    @Value("${llm.api.key:}")
    private String apiKey;

    @Value("${llm.api.model:ecnu-plus}")
    private String model;

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final CatRepository catRepository;

    public AIService(CatRepository catRepository) {
        this.catRepository = catRepository;
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
    }

    /**
     * 调用华东师范大学ChatECNU获取回复
     * ✅ 方法名改成 getChatResponse
     */
    public ChatResponse getChatResponse(String userMessage) {
        if (apiKey == null || apiKey.isBlank()) {
            return new ChatResponse("艾维（Avi）尚未配置，请在本地 .env 中设置 LLM_API_KEY 后重启服务。");
        }
        try {
            // 1. 构建消息列表（按照ChatECNU的格式）
            List<Map<String, String>> messages = new ArrayList<>();

            // 系统提示词
            Map<String, String> systemMessage = new HashMap<>();
            systemMessage.put("role", "system");
            systemMessage.put("content", buildSystemPrompt());
            messages.add(systemMessage);

            // 用户消息
            Map<String, String> userMessage2 = new HashMap<>();
            userMessage2.put("role", "user");
            userMessage2.put("content", userMessage);
            messages.add(userMessage2);

            // 2. 构建请求体（完全按照ChatECNU的格式）
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("messages", messages);
            requestBody.put("stream", false);
            requestBody.put("model", model);

            // 3. 设置请求头
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + apiKey);

            // 4. 发送请求
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            System.out.println("🤖 发送请求到ChatECNU: " + llmApiUrl);
            System.out.println("📝 请求体: " + objectMapper.writeValueAsString(requestBody));

            ResponseEntity<String> response = restTemplate.exchange(
                    llmApiUrl,
                    HttpMethod.POST,
                    entity,
                    String.class
            );

            System.out.println("✅ 收到响应: " + response.getBody());

            // 5. 解析响应
            String aiReply = parseResponse(response.getBody());

            return new ChatResponse(aiReply);

        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("❌ AI调用失败: " + e.getMessage());
            return new ChatResponse("抱歉，艾维（Avi）暂时无法回复。你可以浏览猫咪地图或照片墙！😺");
        }
    }

    /**
     * 为每次登录生成一句新的艾维（Avi）欢迎语。模型不可用时由 WelcomeService 使用本地兜底文案。
     */
    public String generateWelcomeGreeting(long dayNumber, List<String> avoid, String style) {
        if (apiKey == null || apiKey.isBlank()) return null;
        try {
            List<Map<String, String>> messages = new ArrayList<>();
            Map<String, String> systemMessage = new HashMap<>();
            systemMessage.put("role", "system");
            systemMessage.put("content", "你是猫屿学院里的小猫艾维（英文名 Avi）。欢迎卡片上已经写着“欢迎你来到猫屿学院，这是我们认识的第N天！喵喵喵”，"
                    + "请接在后面补一句温暖、俏皮、自然的中文打招呼的话。只输出这一句话（约25到50字），"
                    + "不要输出解释、标题、引号或“Avi：”“艾维：”之类的前缀；不要重复“欢迎来到猫屿学院”这句开场白；"
                    + "不要使用 Markdown 标记，可以带一个可爱的emoji，也不要重复已有的欢迎语。");
            messages.add(systemMessage);

            StringBuilder history = new StringBuilder();
            int start = Math.max(0, avoid.size() - 10);
            for (int i = start; i < avoid.size(); i++) {
                if (i > start) history.append("；");
                history.append(avoid.get(i));
            }
            String userContent = "今天是你们认识的第 " + dayNumber + " 天。欢迎语的风格提示：" + style
                    + "。随机灵感编号：" + java.util.UUID.randomUUID()
                    + (history.length() > 0 ? "。最近已经说过、请勿重复：" + history : "")
                    + "。请写一句新的欢迎语。";
            Map<String, String> userMessage = new HashMap<>();
            userMessage.put("role", "user");
            userMessage.put("content", userContent);
            messages.add(userMessage);

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("messages", messages);
            requestBody.put("stream", false);
            requestBody.put("model", model);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + apiKey);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);
            ResponseEntity<String> response = restTemplate.exchange(llmApiUrl, HttpMethod.POST, entity, String.class);
            return parseResponse(response.getBody());
        } catch (Exception error) {
            System.err.println("艾维欢迎语生成失败，将使用本地兜底文案: " + error.getMessage());
            return null;
        }
    }

    /**
     * 构建系统提示词（从数据库读取最新猫咪档案）
     */
    private String buildSystemPrompt() {
        StringBuilder prompt = new StringBuilder("""
            位置资料每次从与地图相同的数据库读取，不是实时追踪；坐标缺失或远离上海的演示坐标不得用于指路，不能编造位置。你是华东师范大学校园猫咪助手艾维（英文名 Avi），专门回答关于校园猫咪的问题。

            🐱 校园猫咪档案：
            """);
        try {
            List<Cat> cats = catRepository.findAll();
            if (cats.isEmpty()) {
                prompt.append("\n    当前还没有录入猫咪档案。\n");
            } else {
                for (int i = 0; i < cats.size(); i++) {
                    Cat cat = cats.get(i);
                    prompt.append("\n    ").append(i + 1).append(". ")
                            .append(value(cat.getName(), "未命名")).append("（")
                            .append(value(cat.getColor(), "毛色未填写")).append("）\n")
                            .append("       - 位置：").append(value(cat.getLocationName(), "暂未填写")).append("\n")
                            .append("       - 地图坐标（GCJ-02，经度,纬度）：").append(cat.getLongitude()).append(",").append(cat.getLatitude()).append("\n")
                            .append("       - 介绍：").append(value(cat.getDescription(), "暂无介绍")).append("\n")
                            .append("       - 性格：").append(Boolean.FALSE.equals(cat.getIsFriendly()) ? "害羞" : "亲人").append("\n")
                            .append("       - 点赞数：").append(cat.getPopularity() == null ? 0 : cat.getPopularity()).append("\n");
                }
            }
        } catch (Exception error) {
            prompt.append("\n    当前暂时无法读取猫咪档案。\n");
        }
        prompt.append("""
            
            📍 投喂建议：
            - ✅ 推荐：猫粮、猫罐头、小鱼干、鸡胸肉
            - ❌ 禁止：人类食物（盐分过高）、巧克力、洋葱、葡萄
            - 💧 记得提供干净的饮用水
            
            🎯 使用指南：
            - 查看猫咪位置 → 点击"猫咪地图"
            - 浏览可爱照片 → 点击"照片墙"
            - 上传猫咪照片 → 照片墙页面点击"上传照片"
            
            请用友好、温暖、可爱的语气回答问题，多使用emoji表情。
            如果用户问的不是猫咪相关问题，礼貌地引导回猫咪话题。
            """);
        return prompt.toString();
    }

    private String value(String text, String fallback) {
        return text == null || text.isBlank() ? fallback : text.trim();
    }

    /**
     * 解析ChatECNU的响应
     */
    private String parseResponse(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);

            // ChatECNU标准格式
            if (root.has("choices") && root.get("choices").size() > 0) {
                JsonNode firstChoice = root.get("choices").get(0);
                if (firstChoice.has("message")) {
                    return firstChoice.get("message").get("content").asText();
                }
            }

            // 备用格式1: { "response": "..." }
            if (root.has("response")) {
                return root.get("response").asText();
            }

            // 备用格式2: { "data": { "reply": "..." } }
            if (root.has("data") && root.get("data").has("reply")) {
                return root.get("data").get("reply").asText();
            }

            // 如果都不匹配，返回原始内容
            System.err.println("⚠️ 未知的响应格式: " + responseBody);
            return "收到了回复，但格式解析失败。原始内容：" + responseBody;

        } catch (Exception e) {
            e.printStackTrace();
            return "解析AI回复时出错：" + e.getMessage();
        }
    }
}
