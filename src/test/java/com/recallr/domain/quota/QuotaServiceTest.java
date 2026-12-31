package com.recallr.domain.quota;

import com.recallr.domain.auth.User;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class QuotaServiceTest {

    private final UserQuotaRepository quotas = mock(UserQuotaRepository.class);
    private final QuotaService service = new QuotaService(quotas);
    private final User user = new User();

    @Test
    void rejectsWhenTheDatabaseSaysTheLimitIsUsedUp() {
        when(quotas.findByUserAndQuotaDate(eq(user), any())).thenReturn(Optional.of(new UserQuota()));

        when(quotas.useRagQuery(any(), anyInt())).thenReturn(1, 0);
        service.checkAndIncrementRagLimit(user);
        assertEquals(429, assertThrows(ResponseStatusException.class,
                () -> service.checkAndIncrementRagLimit(user)).getStatusCode().value());
    }

    @Test
    void proHasNoLimit() {
        user.setTier(UserTier.PRO);
        service.checkAndIncrementRagLimit(user);
        verifyNoInteractions(quotas);
    }
}
