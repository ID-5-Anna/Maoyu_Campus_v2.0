package com.campus.cats.service;

import com.campus.cats.entity.AppUser;
import com.campus.cats.repository.AppUserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class UserProfileService {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final long MAX_AVATAR_BYTES = 5L * 1024 * 1024;
    private static final Map<String, String> AVATAR_TYPES = Map.of(
            "image/jpeg", "jpg",
            "image/jpg", "jpg",
            "image/png", "png",
            "image/webp", "webp",
            "image/gif", "gif"
    );

    private final AppUserRepository users;

    @Value("${file.upload.path:uploads/}")
    private String uploadPath;

    public UserProfileService(AppUserRepository users) {
        this.users = users;
    }

    @Transactional
    public void recordLogin(String username) {
        users.findByUsernameIgnoreCase(username).ifPresent(user -> {
            LocalDate today = LocalDate.now(ZONE);
            if (user.getJoinedAt() == null) user.setJoinedAt(today);
            if (user.getLoginDays() == null) user.setLoginDays(0);
            if (user.getLastLoginDate() == null || !user.getLastLoginDate().equals(today)) {
                user.setLoginDays(user.getLoginDays() + 1);
                user.setLastLoginDate(today);
            }
            users.save(user);
        });
    }

    @Transactional
    public AppUser updateProfile(String username, String birthdayText, String bioText, MultipartFile avatar) throws IOException {
        AppUser user = users.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "登录状态已失效，请重新登录"));

        if (bioText != null) {
            String bio = bioText.trim();
            if (bio.length() > 200) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "个性签名最多 200 个字符");
            }
            user.setBio(bio.isEmpty() ? null : bio);
        }

        if (birthdayText != null) {
            String value = birthdayText.trim();
            if (value.isEmpty()) {
                user.setBirthday(null);
            } else {
                try {
                    LocalDate birthday = LocalDate.parse(value);
                    if (birthday.isAfter(LocalDate.now(ZONE)) || birthday.isBefore(LocalDate.of(1900, 1, 1))) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请填写合理的生日日期");
                    }
                    user.setBirthday(birthday);
                } catch (DateTimeParseException error) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "生日格式应为 yyyy-MM-dd");
                }
            }
        }

        String oldAvatar = user.getAvatarUrl();
        if (avatar != null && !avatar.isEmpty()) {
            user.setAvatarUrl(storeAvatar(avatar));
        }
        AppUser saved = users.save(user);
        if (oldAvatar != null && !oldAvatar.equals(saved.getAvatarUrl())) {
            runAfterCommit(() -> deleteLocalAvatar(oldAvatar));
        }
        return saved;
    }

    private String storeAvatar(MultipartFile avatar) throws IOException {
        if (avatar.getSize() > MAX_AVATAR_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "头像文件不能超过 5MB");
        }
        String contentType = avatar.getContentType() == null ? "" : avatar.getContentType().toLowerCase(Locale.ROOT);
        String extension = AVATAR_TYPES.get(contentType);
        if (extension == null && (contentType.isEmpty() || contentType.equals("application/octet-stream"))) {
            String original = avatar.getOriginalFilename();
            if (original != null) {
                int dot = original.lastIndexOf('.');
                String suffix = dot >= 0 ? original.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
                if (suffix.equals("jpeg")) suffix = "jpg";
                if (suffix.equals("jpg") || suffix.equals("png") || suffix.equals("webp") || suffix.equals("gif")) {
                    extension = suffix;
                }
            }
        }
        if (extension == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "头像仅支持 JPG、PNG、WebP 或 GIF 图片");
        }
        Path avatarDir = Paths.get(uploadPath).toAbsolutePath().normalize().resolve("avatars").normalize();
        Files.createDirectories(avatarDir);
        String filename = UUID.randomUUID() + "." + extension;
        Path target = avatarDir.resolve(filename).normalize();
        if (!target.getParent().equals(avatarDir)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "头像保存路径无效");
        }
        Files.write(target, avatar.getBytes());
        return "/uploads/avatars/" + filename;
    }

    private void runAfterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { action.run(); }
            });
        } else {
            action.run();
        }
    }

    private void deleteLocalAvatar(String url) {
        if (url == null || !url.matches("/uploads/avatars/[a-fA-F0-9-]{36}\\.[a-zA-Z0-9]+")) return;
        Path avatarDir = Paths.get(uploadPath).toAbsolutePath().normalize().resolve("avatars").normalize();
        Path file = avatarDir.resolve(url.substring("/uploads/avatars/".length())).normalize();
        if (!file.getParent().equals(avatarDir)) return;
        try {
            Files.deleteIfExists(file);
        } catch (IOException error) {
            org.slf4j.LoggerFactory.getLogger(UserProfileService.class)
                    .warn("Avatar record updated but old local file cleanup failed; manual cleanup may be needed");
        }
    }
}
