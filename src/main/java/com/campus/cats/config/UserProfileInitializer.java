package com.campus.cats.config;

import com.campus.cats.entity.AppUser;
import com.campus.cats.repository.AppUserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/** Backfills newly added profile columns for accounts created before these fields existed. */
@Component
public class UserProfileInitializer implements CommandLineRunner {
    private final AppUserRepository users;

    public UserProfileInitializer(AppUserRepository users) {
        this.users = users;
    }

    @Override
    @Transactional
    public void run(String... args) {
        for (AppUser user : users.findAll()) {
            boolean changed = false;
            if (user.getJoinedAt() == null) {
                user.setJoinedAt(LocalDate.now());
                changed = true;
            }
            if (user.getLoginDays() == null) {
                user.setLoginDays(0);
                changed = true;
            }
            if (changed) users.save(user);
        }
    }
}
