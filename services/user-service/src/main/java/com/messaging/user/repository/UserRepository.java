package com.messaging.user.repository;

import java.util.Optional;
import java.util.UUID;

import com.messaging.user.domain.User;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);
}
