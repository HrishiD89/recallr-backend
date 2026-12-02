package com.recallr.domain.content;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.Set;

/**
 * Checks a user-supplied URL before the server fetches it.
 * Blocks internal addresses (localhost, private networks, cloud metadata)
 * so a saved bookmark can't be used to reach things the user shouldn't.
 */
@Component
public class OutboundUrlGuard {

    private static final Set<String> ALLOWED_SCHEMES = Set.of("http", "https");

    public URI validate(String rawUrl) {
        URI uri = parse(rawUrl);

        if (!ALLOWED_SCHEMES.contains(uri.getScheme().toLowerCase())) {
            throw reject("Only http(s) URLs are supported");
        }
        if (uri.getHost() == null) {
            throw reject("URL must include a host");
        }

        for (InetAddress ip : resolve(uri.getHost())) {
            if (isInternal(ip)) {
                throw reject("URL host is not allowed");
            }
        }
        return uri;
    }

    private boolean isInternal(InetAddress ip) {
        if (ip.isLoopbackAddress()      // localhost
                || ip.isAnyLocalAddress()   // 0.0.0.0
                || ip.isLinkLocalAddress()  // 169.254.x.x (cloud metadata lives here)
                || ip.isSiteLocalAddress()  // 10.x, 172.16.x, 192.168.x
                || ip.isMulticastAddress()) {
            return true;
        }
        byte[] b = ip.getAddress();
        if (b.length == 4) {
            return (b[0] & 0xff) == 100 && (b[1] & 0xc0) == 64;  // 100.64.0.0/10
        }
        return (b[0] & 0xfe) == 0xfc;                             // IPv6 fc00::/7
    }

    private URI parse(String rawUrl) {
        try {
            if (rawUrl == null || rawUrl.isBlank()) throw reject("URL is required");
            URI uri = new URI(rawUrl.trim());
            if (uri.getScheme() == null) throw reject("Only http(s) URLs are supported");
            return uri;
        } catch (java.net.URISyntaxException e) {
            throw reject("Malformed URL");
        }
    }

    private InetAddress[] resolve(String host) {
        try {
            return InetAddress.getAllByName(host);
        } catch (UnknownHostException e) {
            throw reject("URL host could not be resolved");
        }
    }

    private ResponseStatusException reject(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
