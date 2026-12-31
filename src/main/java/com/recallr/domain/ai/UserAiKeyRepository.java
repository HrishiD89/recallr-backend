package com.recallr.domain.ai;

import com.recallr.domain.auth.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserAiKeyRepository extends JpaRepository<UserAiKey, Long> {
    List<UserAiKey> findByUser(User user);
    Optional<UserAiKey> findByUserAndProvider(User user, String provider);
}
