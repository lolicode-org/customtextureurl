package org.lolicode.customtextureurl;

import com.mojang.authlib.services.MinecraftServicesDiscoveryService;

import java.net.IDN;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Collection;
import java.util.Locale;

public final class TextureUrlValidator {
    private TextureUrlValidator() {
    }

    public static boolean isAllowedTextureDomain(
            final String url,
            final ConfigLoader.Config config,
            final MinecraftServicesDiscoveryService discoveryService
    ) {
        if (url == null) {
            return false;
        }
        if (config == null) {
            return discoveryService != null && discoveryService.isAllowedTextureDomain(url);
        }

        URI uri;
        try {
            uri = new URI(url).normalize();
        } catch (URISyntaxException e) {
            return false;
        }

        String scheme = uri.getScheme();
        if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
            return false;
        }

        String host = uri.getHost();
        if (host == null) {
            return false;
        }

        String domain;
        try {
            domain = IDN.toUnicode(host).toLowerCase(Locale.ROOT);
        } catch (IllegalArgumentException e) {
            return false;
        }

        if (config.blockedDomains() != null && isDomainOnList(domain, config.blockedDomains())) {
            return false;
        }

        if (config.allowAnyDomain()) {
            return true;
        }

        if (config.allowedDomains() != null && isDomainOnList(domain, config.allowedDomains())) {
            return true;
        }

        // Otherwise fall through to default check in MinecraftServicesDiscoveryService
        return discoveryService != null && discoveryService.isAllowedTextureDomain(url);
    }

    static boolean isDomainOnList(final String domain, final Collection<String> list) {
        for (String entry : list) {
            if (entry == null) {
                continue;
            }
            String lower = entry.toLowerCase(Locale.ROOT);
            if (lower.startsWith("*")) {
                if (domain.endsWith(lower.substring(1))) {
                    return true;
                }
            } else if (lower.startsWith(".")) {
                if (domain.endsWith(lower)) {
                    return true;
                }
            } else {
                if (domain.equals(lower)) {
                    return true;
                }
            }
        }
        return false;
    }
}
