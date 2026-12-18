package com.campus.cats.config;
import com.campus.cats.entity.AppUser;
import com.campus.cats.repository.AppUserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdminInitializer implements CommandLineRunner {
    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final String password;
    public AdminInitializer(AppUserRepository users, PasswordEncoder encoder, @Value("${app.admin.password:}") String password) {
        this.users = users; this.encoder = encoder; this.password = password;
    }
    @Override @Transactional
    public void run(String... args) {
        if (!users.existsByUsernameIgnoreCase("Anna") && !password.isBlank())
            users.save(new AppUser("Anna", encoder.encode(password), "ADMIN"));
    }
}
