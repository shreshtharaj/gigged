package com.gigged.identity.repository;

import com.gigged.identity.model.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<UserAccount, UUID> {
    boolean existsByEmail(String email);

    boolean existsByPhoneNumber(String phoneNumber);

    Optional<UserAccount> findByEmail(String email);

    Optional<UserAccount> findByPhoneNumber(String phoneNumber);
}