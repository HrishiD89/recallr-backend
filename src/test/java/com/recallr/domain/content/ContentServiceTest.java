package com.recallr.domain.content;

import com.recallr.domain.auth.User;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.context.ApplicationEventPublisher;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContentServiceTest {

    @Mock private ContentRepository contents;
    @Mock private com.recallr.domain.quota.QuotaService quota;
    @Mock private ApplicationEventPublisher events;
    @InjectMocks private ContentService service;

    @Test
    void aNewItemHasItsCreationTimeBeforeTheDatabaseWritesIt() {
        when(contents.save(any())).thenAnswer(i -> i.getArgument(0));
        assertNotNull(service.saveNote("Title", "Text", new User()).createdAt());
    }
}
