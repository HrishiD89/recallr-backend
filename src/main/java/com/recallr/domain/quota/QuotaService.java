package com.recallr.domain.quota;

import com.recallr.domain.auth.User;

import com.github.f4b6a3.tsid.TsidCreator;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;

@Service
public class QuotaService {

    private static final int BOOKMARK_LIMIT_FREE = 20;
    private static final int RAG_LIMIT_FREE = 10;

    private final UserQuotaRepository quotaRepository;

    public QuotaService(UserQuotaRepository quotaRepository) {
        this.quotaRepository = quotaRepository;
    }

    @Transactional
    public UserQuota getOrCreateTodayQuota(User user) {
        LocalDate today = LocalDate.now();

        return quotaRepository.findByUserAndQuotaDate(user, today)
                .orElseGet(() -> {
                    // Does nothing if a parallel request created it first.
                    quotaRepository.createIfMissing(TsidCreator.getTsid().toLong(), user.getId(), today);
                    return quotaRepository.findByUserAndQuotaDate(user, today).orElseThrow();
                });
    }

    @Transactional
    public void checkAndIncrementBookmarkLimit(User user) {
        if (user.getTier() == UserTier.PRO) {
            return; // Pro users have unlimited bookmark saves
        }

        UserQuota quota = getOrCreateTodayQuota(user);
        if (quotaRepository.useBookmarkSave(quota.getId(), BOOKMARK_LIMIT_FREE) == 0) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Daily bookmark limit reached (" + BOOKMARK_LIMIT_FREE + "/day)"
            );
        }
    }

    @Transactional
    public void checkAndIncrementRagLimit(User user) {
        if (user.getTier() == UserTier.PRO) {
            return; // Pro users have unlimited RAG queries
        }

        UserQuota quota = getOrCreateTodayQuota(user);
        if (quotaRepository.useRagQuery(quota.getId(), RAG_LIMIT_FREE) == 0) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Daily RAG query limit reached (" + RAG_LIMIT_FREE + "/day)"
            );
        }
    }
}