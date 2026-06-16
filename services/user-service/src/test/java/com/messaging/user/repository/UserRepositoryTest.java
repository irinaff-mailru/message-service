package com.messaging.user.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.messaging.user.domain.User;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class UserRepositoryTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine");

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private UserRepository repository;

    private User newUser(String username) {
        User user = new User();
        user.setUsername(username);
        user.setFirstName("Ann");
        user.setLastName("Smith");
        user.setPasswordHash("hash");
        return user;
    }

    @Test
    void savesAndFindsByUsername() {
        repository.save(newUser("alice"));

        assertThat(repository.findByUsername("alice"))
                .isPresent()
                .hasValueSatisfying(u -> {
                    assertThat(u.getId()).isNotNull();
                    assertThat(u.getFirstName()).isEqualTo("Ann");
                });
        assertThat(repository.findByUsername("nobody")).isEmpty();
    }

    @Test
    void reportsExistenceByUsername() {
        repository.save(newUser("bob"));

        assertThat(repository.existsByUsername("bob")).isTrue();
        assertThat(repository.existsByUsername("charlie")).isFalse();
    }

    @Test
    void enforcesUniqueUsername() {
        repository.saveAndFlush(newUser("dave"));

        assertThatThrownBy(() -> repository.saveAndFlush(newUser("dave")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
