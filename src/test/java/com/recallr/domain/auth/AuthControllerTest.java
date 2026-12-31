package com.recallr.domain.auth;

import com.recallr.common.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthControllerTest {

    private static final String WEAK = "{\"username\":\"reader\",\"password\":\"weak\"}";

    private final AuthenticationManager authManager = mock(AuthenticationManager.class);
    private final UserRepository users = mock(UserRepository.class);
    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new AuthController(users, null, null, authManager, null, null, null))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    @Test
    void signinChecksCredentialsNotPasswordFormat() throws Exception {
        when(authManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));

        mvc.perform(post("/api/v1/signin").contentType(MediaType.APPLICATION_JSON).content(WEAK))
                .andExpect(status().isUnauthorized());
        verify(authManager).authenticate(any());
    }

    @Test
    void signupStillRejectsWeakPassword() throws Exception {
        mvc.perform(post("/api/v1/signup").contentType(MediaType.APPLICATION_JSON).content(WEAK))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(users);
    }
}
