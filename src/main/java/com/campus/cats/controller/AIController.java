package com.campus.cats.controller;

import com.campus.cats.dto.ChatRequest;
import com.campus.cats.dto.ChatResponse;
import com.campus.cats.service.AIService;
import com.campus.cats.service.WelcomeService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AIController {

    @Autowired
    private AIService aiService;

    @Autowired
    private WelcomeService welcomeService;

    /** 每次登录后生成一句新的艾维（Avi）欢迎语。 */
    @PostMapping("/welcome")
    public ResponseEntity<Map<String, Object>> welcome(Authentication authentication, HttpServletRequest request) {
        ResponseEntity<Map<String, Object>> response = ResponseEntity.ok(welcomeService.welcome(authentication.getName()));
        jakarta.servlet.http.HttpSession session = request.getSession(false);
        if (session != null) session.removeAttribute(WelcomeService.SESSION_KEY);
        return response;
    }

    /**
     * AI聊天接口
     * POST /api/ai/chat
     */
    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> chat(@RequestBody ChatRequest request) {

        // 验证输入
        if (request.getMessage() == null || request.getMessage().trim().isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(new ChatResponse("请输入问题"));
        }

        // 调用AI服务
        ChatResponse response = aiService.getChatResponse(request.getMessage());

        return ResponseEntity.ok(response);
    }

    /**
     * 健康检查接口
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("AI服务运行正常 🤖");
    }
}