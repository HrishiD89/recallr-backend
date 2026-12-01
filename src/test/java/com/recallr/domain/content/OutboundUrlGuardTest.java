package com.recallr.domain.content;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OutboundUrlGuardTest {

    private final OutboundUrlGuard guard = new OutboundUrlGuard();

    // Literal addresses only: no DNS lookups, so the test works offline and in CI.
    @ParameterizedTest
    @ValueSource(strings = {
            "http://127.0.0.1:8080/admin",         // loopback
            "http://localhost/",                   // loopback via hosts file
            "http://0.0.0.0/",                     // any-local
            "http://169.254.169.254/latest/meta-data/", // cloud metadata (link-local)
            "http://10.0.0.5/",                    // site-local
            "http://192.168.1.1/",                 // site-local
            "http://172.16.0.1/",                  // site-local
            "http://100.100.100.200/",             // CGNAT metadata endpoint
            "http://[::1]/",                       // IPv6 loopback
            "http://[fe80::1]/"                    // IPv6 link-local
    })
    void rejectsInternalTargets(String url) {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> guard.validate(url));
        assertEquals(400, ex.getStatusCode().value());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "file:///etc/passwd",
            "gopher://example.com/",
            "jar:http://example.com/a.jar!/",
            "not a url",
            "",
            "http://"
    })
    void rejectsUnsupportedSchemesAndMalformedInput(String url) {
        assertThrows(ResponseStatusException.class, () -> guard.validate(url));
    }

    @Test
    void rejectsNullAndUnresolvableHosts() {
        assertThrows(ResponseStatusException.class, () -> guard.validate(null));
        // .invalid is reserved by RFC 6761 and never resolves
        assertThrows(ResponseStatusException.class, () -> guard.validate("https://recallr.invalid/"));
    }

    @Test
    void allowsPublicAddresses() {
        assertEquals("https", guard.validate("https://93.184.216.34/article").getScheme());
    }
}
