package com.campus.cats.service;

import com.campus.cats.entity.AppUser;
import com.campus.cats.repository.AppUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Creates a new welcome line for 艾维（Avi） on each login and avoids repeating recent lines. */
@Service
public class WelcomeService {
    public static final String SESSION_KEY = "maoyuWelcomePending";

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final int HISTORY_SIZE = 40;
    private static final List<String> STYLES = List.of(
            "俏皮撒娇，带一点猫爪爪语气",
            "元气满满，像刚睡饱的小猫",
            "温柔治愈，适合校园的傍晚",
            "校园日常，提到晒太阳或散步",
            "文艺清新，短短一句",
            "小机灵鬼，可爱又有点调皮",
            "软软糯糯，像在踩奶",
            "像和熟悉的朋友打招呼，轻松自然"
    );
    private static final List<String> FALLBACKS = List.of(
            "今天也要和校园里的毛茸茸邻居好好打招呼呀～",
            "喵～新的一天，从遇见一只小猫开始。",
            "听到你的脚步声，猫猫们已经竖起耳朵啦。",
            "愿今天的校园转角，也有一份小小的温暖。",
            "先伸个懒腰，再一起去看看今天哪只小猫最悠闲吧！",
            "有你在，猫屿学院又热闹了一点。",
            "今天的阳光和猫毛都很蓬松，适合慢慢走一走。",
            "报告！校园里的猫咪们已经准备好被你发现啦。",
            "风里好像有猫粮的味道，要不要一起去逛逛？",
            "欢迎回来，今天也要记得温柔地和猫咪们相处哦。",
            "一只猫，一片树荫，就是校园里很好的休息时刻。",
            "喵喵！听说今天会有新的小猫故事发生。",
            "希望你在猫屿学院的每一天，都有毛茸茸的好心情。",
            "先把烦恼放下，和我一起去看看猫咪地图吧。",
            "校园很大，慢慢走，总会遇到想遇见的猫咪。",
            "今天的第一次打招呼，就交给窗边那只最悠闲的猫吧。"
    );

    private final AppUserRepository users;
    private final AIService aiService;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Deque<String>> recentByUser = new ConcurrentHashMap<>();

    public WelcomeService(AppUserRepository users, AIService aiService) {
        this.users = users;
        this.aiService = aiService;
    }

    @Transactional
    public Map<String, Object> welcome(String username) {
        AppUser user = users.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "登录状态已失效，请重新登录"));
        long dayNumber = joinedDays(user);
        String key = username.toLowerCase();
        Deque<String> recent = recentByUser.computeIfAbsent(key, ignored -> new ArrayDeque<>());

        synchronized (recent) {
            List<String> avoid = new ArrayList<>(recent);
            if (user.getLastWelcome() != null && !user.getLastWelcome().isBlank()) {
                avoid.add(user.getLastWelcome());
            }
            String greeting = null;
            for (int attempt = 0; attempt < 3 && greeting == null; attempt++) {
                String style = STYLES.get(random.nextInt(STYLES.size()));
                String candidate = clean(aiService.generateWelcomeGreeting(dayNumber, avoid, style));
                if (candidate != null && !avoid.contains(candidate)) {
                    greeting = candidate;
                } else if (candidate != null) {
                    avoid.add(candidate);
                }
            }
            if (greeting == null) {
                greeting = fallback(avoid);
            }
            recent.addLast(greeting);
            while (recent.size() > HISTORY_SIZE) recent.removeFirst();
            user.setLastWelcome(greeting);
            users.save(user);
            return Map.of("greeting", greeting, "dayNumber", dayNumber);
        }
    }

    private long joinedDays(AppUser user) {
        LocalDate today = LocalDate.now(ZONE);
        if (user.getJoinedAt() == null) return 1;
        return Math.max(1, ChronoUnit.DAYS.between(user.getJoinedAt(), today) + 1);
    }

    private String clean(String text) {
        if (text == null) return null;
        String value = text
                .replaceAll("```[\\s\\S]*?```", " ")
                .replaceAll("\\*\\*|__|~~|[*_`#>]", " ")
                .replaceAll("\\s+", " ")
                .trim();
        value = value.replaceAll("^[\"'“”‘’]+|[\"'“”‘’]+$", "").trim();
        value = value.replaceAll("^(?:艾维(?:（Avi）)?|Avi|猫咪知识小助手)\\s*[：:]\\s*", "").trim();
        if (value.isEmpty()) return null;
        if (value.length() > 120) {
            value = value.substring(0, 120).trim();
        }
        return value;
    }

    private String fallback(List<String> avoid) {
        List<String> available = new ArrayList<>(FALLBACKS);
        available.removeAll(avoid);
        if (available.isEmpty()) {
            available = new ArrayList<>(FALLBACKS);
        }
        String choice = available.get(random.nextInt(available.size()));
        if (avoid.contains(choice)) {
            choice = choice + "（新的喵喵问候）";
        }
        return choice;
    }
}
