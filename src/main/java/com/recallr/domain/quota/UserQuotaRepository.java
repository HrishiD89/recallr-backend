package com.recallr.domain.quota;

import com.recallr.domain.auth.User;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface UserQuotaRepository extends JpaRepository<UserQuota, Long> {
    Optional<UserQuota> findByUserAndQuotaDate(User user, LocalDate quotaDate);

    @Modifying
    @Query(value = """
            INSERT INTO user_quotas (id, user_id, quota_date) VALUES (:id, :userId, :date)
            ON CONFLICT (user_id, quota_date) DO NOTHING
            """, nativeQuery = true)
    void createIfMissing(@Param("id") Long id, @Param("userId") Long userId, @Param("date") LocalDate date);

    // Check and add in one statement, so parallel requests cannot all pass the same check.
    @Modifying
    @Query("""
            UPDATE UserQuota q SET q.bookmarkSavesUsed = q.bookmarkSavesUsed + 1
            WHERE q.id = :id AND q.bookmarkSavesUsed < :limit
            """)
    int useBookmarkSave(@Param("id") Long id, @Param("limit") int limit);

    @Modifying
    @Query("""
            UPDATE UserQuota q SET q.ragQueriesUsed = q.ragQueriesUsed + 1
            WHERE q.id = :id AND q.ragQueriesUsed < :limit
            """)
    int useRagQuery(@Param("id") Long id, @Param("limit") int limit);

    @Query("SELECT COALESCE(SUM(q.ragQueriesUsed), 0) FROM UserQuota q WHERE q.user = :user")
    long sumRagQueriesByUser(@Param("user") User user);
}
