package com.recallr.domain.content;

import com.recallr.domain.auth.User;
import com.recallr.domain.auth.UserRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class ShareControllerTest {

    @Test
    void publicLinkLeavesOutNotes() {
        UserRepository users = mock(UserRepository.class);
        ContentService contents = mock(ContentService.class);
        User owner = new User();
        when(users.findByShareToken("t")).thenReturn(Optional.of(owner));
        when(contents.findAll(owner)).thenReturn(List.of(item(1L, ContentType.NOTE), item(2L, ContentType.ARTICLE)));

        var shared = new ShareController(users, contents).view("t").getBody();

        assertEquals(List.of(2L), shared.stream().map(ContentResponse::id).toList());
    }

    private ContentResponse item(Long id, ContentType type) {
        return new ContentResponse(id, null, null, "t", null, type, null, false, null, null, null, null);
    }
}
