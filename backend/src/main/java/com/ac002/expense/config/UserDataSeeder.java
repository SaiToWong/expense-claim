package com.ac002.expense.config;

import com.ac002.expense.entity.UserEntity;
import com.ac002.expense.repo.UserRepository;
import com.ac002.expense.security.UserRole;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;

@Component
public class UserDataSeeder implements ApplicationRunner {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserDataSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (userRepository.count() > 0) {
            return;
        }
        seed("applicant1", "pw123", UserRole.APPLICANT, "Applicant User");
        seed("approver1", "pw123", UserRole.APPROVER, "Approver User");
        seed("accounts1", "pw123", UserRole.ACCOUNTS, "Accounts User");
    }

    private void seed(String username, String rawPassword, UserRole role, String displayName) {
        UserEntity user = new UserEntity();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setRole(role.name());
        user.setDisplayName(displayName);
        user.setCreatedAt(OffsetDateTime.now());
        userRepository.save(user);
    }
}
