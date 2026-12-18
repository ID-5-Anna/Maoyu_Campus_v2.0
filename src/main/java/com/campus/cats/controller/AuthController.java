package com.campus.cats.controller;

import com.campus.cats.entity.AppUser;
import com.campus.cats.repository.AppUserRepository;
import com.campus.cats.service.UserProfileService;
import com.campus.cats.service.WelcomeService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DataIntegrityViolationException;

import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final UserProfileService profiles;

    public AuthController(AppUserRepository users, PasswordEncoder encoder, UserProfileService profiles) {
        this.users = users;
        this.encoder = encoder;
        this.profiles = profiles;
    }

    public record Registration(String username, String password) {}

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) { return Map.of("token", token.getToken(), "headerName", token.getHeaderName()); }

    @GetMapping("/me")
    public Map<String, Object> me(Authentication authentication, HttpServletRequest request) {
        if (authentication == null || authentication instanceof AnonymousAuthenticationToken) return Map.of("authenticated", false);
        AppUser user = users.findByUsernameIgnoreCase(authentication.getName()).orElse(null);
        if (user == null) {
            return Map.of("authenticated", true, "username", authentication.getName(), "admin", isAdmin(authentication));
        }
        Map<String, Object> view = profileView(user, isAdmin(authentication));
        jakarta.servlet.http.HttpSession session = request.getSession(false);
        view.put("welcomePending", session != null && Boolean.TRUE.equals(session.getAttribute(WelcomeService.SESSION_KEY)));
        return view;
    }

    @PostMapping(value = "/profile", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> updateProfile(
            Authentication authentication,
            @RequestParam(value = "birthday", required = false) String birthday,
            @RequestParam(value = "bio", required = false) String bio,
            @RequestParam(value = "avatar", required = false) MultipartFile avatar) throws IOException {
        AppUser updated = profiles.updateProfile(authentication.getName(), birthday, bio, avatar);
        return profileView(updated, isAdmin(authentication));
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> register(@RequestBody Registration input) {
        String username = input.username() == null ? "" : input.username().trim();
        if (!username.matches("[\\p{L}\\p{N}_-]{2,32}") || input.password() == null || input.password().length() < 6
                || input.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "用户名需2–32位文字、数字、下划线或短横线；密码至少6位，最多72字节");
        }
        if (username.equalsIgnoreCase("Anna") || users.existsByUsernameIgnoreCase(username))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "用户名已被使用");
        try { users.saveAndFlush(new AppUser(username, encoder.encode(input.password()), "USER")); }
        catch (DataIntegrityViolationException error) { throw new ResponseStatusException(HttpStatus.CONFLICT, "用户名已被使用"); }
        return Map.of("message", "注册成功，请登录");
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    private Map<String, Object> profileView(AppUser user, boolean admin) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("authenticated", true);
        view.put("username", user.getUsername());
        view.put("admin", admin);
        view.put("avatarUrl", user.getAvatarUrl());
        view.put("bio", user.getBio());
        view.put("birthday", user.getBirthday() == null ? null : user.getBirthday().toString());
        view.put("loginDays", user.getLoginDays() == null ? 0 : user.getLoginDays());
        LocalDate joinedAt = user.getJoinedAt();
        view.put("joinedAt", joinedAt == null ? null : joinedAt.toString());
        view.put("joinedDays", joinedAt == null ? 0 : Math.max(1, ChronoUnit.DAYS.between(joinedAt, LocalDate.now(ZONE)) + 1));
        return view;
    }
}
