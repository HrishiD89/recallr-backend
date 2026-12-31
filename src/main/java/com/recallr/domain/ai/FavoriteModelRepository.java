package com.recallr.domain.ai;

import com.recallr.domain.auth.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FavoriteModelRepository extends JpaRepository<FavoriteModel, Long> {
    /** Oldest first: ids are time-ordered. */
    List<FavoriteModel> findByUserOrderById(User user);
    Optional<FavoriteModel> findByIdAndUser(Long id, User user);
    void deleteByUserAndProvider(User user, String provider);
}
