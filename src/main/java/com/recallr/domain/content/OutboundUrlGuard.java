package com.recallr.domain.content;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.util.Locale;
import java.util.Set;

/**
 * Validates user-supplied URLs before the backend fetches them.
 *
 * Without this, a saved URL like http://169.254.169.254/latest/meta-data/ or
 * http://localhost:5433 turns the extraction pipeline into a confused deputy:
 * the server can reach hosts the user cannot, and the response text is stored
 * back into the bookmark.
 *
 * Note: this resolves the host and then the caller connects again, so a
 * determined attacker could still win a DNS-rebinding race. The durable fix is
 * to fetch through a proxy instead of from the app process.
 */
@Component
public class OutboundUrlGuard {

    private static final Set<String> ALLOWED_SCHEMES = Set.of("http", "https");

    private static final Set<String> BLOCKED_HOSTS = Set.of(
            "169.254.169.254",        // AWS / GCP / Azure instance metadata
            "100.100.100.200",        // Alibaba Cloud metadata
            "metadata",
            "metadata.google.internal"
    );

    /**
     * @return the parsed URI, safe to fetch
     * @throws ResponseStatusException with 400 when the URL must not be fetched
     */
    public URI validate(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw badRequest("URL is required");
        }

        URI uri;
        try {
            uri = new URI(rawUrl.trim());
        } catch (URISyntaxException e) {
            throw badRequest("Malformed URL");
        }

        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!ALLOWED_SCHEMES.contains(scheme)) {
            throw badRequest("Only http(s) URLs are supported");
        }

        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw badRequest("URL must include a host");
        }
        if (BLOCKED_HOSTS.contains(host.toLowerCase(Locale.ROOT))) {
            throw badRequest("URL host is not allowed");
        }

        try {
            for (InetAddress address : InetAddress.getAllByName(host)) {
                if (isForbidden(address)) {
                    throw badRequest("URL host is not allowed");
                }
            }
        } catch (UnknownHostException e) {
            throw badRequest("URL host could not be resolved");
        }

        return uri;
    }

    private boolean isForbidden(InetAddress address) {
        if (address.isLoopbackAddress()
                || address.isAnyLocalAddress()
                || address.isLinkLocalAddress()
                || address.isSiteLocalAddress()
                || address.isMulticastAddress()) {
            return true;
        }

        byte[] raw = address.getAddress();
        if (raw.length == 4) {
            int first = raw[0] & 0xff;
            int second = raw[1] & 0xff;
            // 100.64.0.0/10 — carrier-grade NAT, home of some cloud metadata endpoints
            return first == 100 && second >= 64 && second <= 127;
        }
        // fc00::/7 — IPv6 unique local addresses (isSiteLocalAddress only covers fec0::/10)
        return (raw[0] & 0xfe) == 0xfc;
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
