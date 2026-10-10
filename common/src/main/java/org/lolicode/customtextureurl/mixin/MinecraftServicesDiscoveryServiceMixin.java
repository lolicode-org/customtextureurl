package org.lolicode.customtextureurl.mixin;

import com.mojang.authlib.services.MinecraftServicesDiscoveryService;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.net.IDN;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Collection;
import java.util.Locale;

import static org.lolicode.customtextureurl.CustomTextureURL.CONFIG;

@Mixin(value = MinecraftServicesDiscoveryService.class)
public class MinecraftServicesDiscoveryServiceMixin {

    @Inject(method = "isAllowedTextureDomain", at = @At("HEAD"), cancellable = true)
    private void onIsAllowedTextureDomain(String url, CallbackInfoReturnable<Boolean> cir) {
        if (CONFIG == null) {
            return;
        }

        URI uri;
        try {
            uri = new URI(url).normalize();
        } catch (URISyntaxException e) {
            cir.setReturnValue(false);
            return;
        }

        String scheme = uri.getScheme();
        if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
            cir.setReturnValue(false);
            return;
        }

        String host = uri.getHost();
        if (host == null) {
            cir.setReturnValue(false);
            return;
        }

        String domain;
        try {
            domain = IDN.toUnicode(host).toLowerCase(Locale.ROOT);
        } catch (IllegalArgumentException e) {
            cir.setReturnValue(false);
            return;
        }

        if (CONFIG.blockedDomains() != null && isDomainOnList(domain, CONFIG.blockedDomains())) {
            cir.setReturnValue(false);
            return;
        }

        if (CONFIG.allowAnyDomain()) {
            cir.setReturnValue(true);
            return;
        }

        if (CONFIG.allowedDomains() != null && isDomainOnList(domain, CONFIG.allowedDomains())) {
            cir.setReturnValue(true);
            return;
        }

        // Otherwise fall through to default check in MinecraftServicesDiscoveryService
    }

    @Unique
    private static boolean isDomainOnList(final String domain, final Collection<String> list) {
        for (String entry : list) {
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
