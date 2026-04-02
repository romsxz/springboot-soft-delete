package com.example.softdelete.config;

import com.example.softdelete.entity.User;
import com.example.softdelete.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Seeds the H2 in-memory database with sample users on startup.
 * Excluded from the "test" profile to avoid interfering with unit tests.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Profile("!test")
public class DataLoader implements ApplicationRunner {

    private final UserRepository userRepository;

    @Override
    public void run(ApplicationArguments args) {
        log.info("Seeding sample data into H2 database...");

        userRepository.save(User.builder()
            .name("Alice Johnson")
            .email("alice.johnson@example.com")
            .department("Engineering")
            .role("Senior Software Engineer")
            .build());

        userRepository.save(User.builder()
            .name("Bob Smith")
            .email("bob.smith@example.com")
            .department("Product")
            .role("Product Manager")
            .build());

        userRepository.save(User.builder()
            .name("Carol Williams")
            .email("carol.williams@example.com")
            .department("Design")
            .role("UX Designer")
            .build());

        userRepository.save(User.builder()
            .name("David Brown")
            .email("david.brown@example.com")
            .department("Engineering")
            .role("DevOps Engineer")
            .build());

        userRepository.save(User.builder()
            .name("Eve Davis")
            .email("eve.davis@example.com")
            .department("HR")
            .role("HR Manager")
            .build());

        log.info("Sample data loaded: {} active users available for testing", userRepository.count());
        log.info("Swagger UI: http://localhost:8080/swagger-ui.html");
        log.info("H2 Console:  http://localhost:8080/h2-console  (JDBC URL: jdbc:h2:mem:softdeletedb)");
    }
}
