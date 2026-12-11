package org.lolicode.customtextureurl;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.SignatureState;
import com.mojang.authlib.exceptions.AuthenticationException;
import com.mojang.authlib.exceptions.AuthenticationUnavailableException;
import com.mojang.authlib.minecraft.InsecurePublicKeyException;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import com.mojang.authlib.minecraft.MinecraftProfileTextures;
import com.mojang.authlib.minecraft.SessionService;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.services.MinecraftServicesDiscoveryService;
import com.mojang.authlib.services.ProfileResult;
import com.mojang.authlib.services.response.MinecraftTexturesPayload;
import com.mojang.util.UUIDTypeAdapter;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

public final class CustomSessionService implements SessionService {
    private static final Logger LOGGER = LoggerFactory.getLogger(CustomSessionService.class);
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(UUID.class, new UUIDTypeAdapter())
            .create();

    private final SessionService delegate;
    private final MinecraftServicesDiscoveryService discoveryService;

    public CustomSessionService(
            final SessionService delegate,
            final MinecraftServicesDiscoveryService discoveryService
    ) {
        this.delegate = delegate;
        this.discoveryService = discoveryService;
    }

    @Override
    public void joinServer(
            final UUID profileId,
            final String authenticationToken,
            final String serverId
    ) throws AuthenticationException {
        delegate.joinServer(profileId, authenticationToken, serverId);
    }

    @Override
    public @Nullable ProfileResult hasJoinedServer(
            final String profileName,
            final String serverId,
            final @Nullable InetAddress address
    ) throws AuthenticationUnavailableException {
        return delegate.hasJoinedServer(profileName, serverId, address);
    }

    @Override
    public @Nullable Property getPackedTextures(final GameProfile profile) {
        return delegate.getPackedTextures(profile);
    }

    @Override
    public MinecraftProfileTextures unpackTextures(final Property packedTextures) {
        ConfigLoader.Config config = CustomTextureURL.CONFIG;
        if (config == null) {
            return delegate.unpackTextures(packedTextures);
        }

        String value = packedTextures.value();
        SignatureState signatureState = config.skipSignatureCheck()
                ? SignatureState.SIGNED
                : getPropertySignatureState(packedTextures);

        MinecraftTexturesPayload result;
        try {
            String json = new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
            result = GSON.fromJson(json, MinecraftTexturesPayload.class);
        } catch (Exception e) {
            LOGGER.error("Could not decode textures payload", e);
            return MinecraftProfileTextures.EMPTY;
        }

        if (result == null || result.textures() == null || result.textures().isEmpty()) {
            return MinecraftProfileTextures.EMPTY;
        }

        Map<MinecraftProfileTexture.Type, MinecraftProfileTexture> textures = result.textures();
        for (Map.Entry<MinecraftProfileTexture.Type, MinecraftProfileTexture> entry : textures.entrySet()) {
            MinecraftProfileTexture texture = entry.getValue();
            String url = texture != null ? texture.getUrl() : null;
            if (url == null || !TextureUrlValidator.isAllowedTextureDomain(url, config, discoveryService)) {
                LOGGER.error("Textures payload url is invalid: {}", url);
                return MinecraftProfileTextures.EMPTY;
            }
        }

        return new MinecraftProfileTextures(
                textures.get(MinecraftProfileTexture.Type.SKIN),
                textures.get(MinecraftProfileTexture.Type.CAPE),
                textures.get(MinecraftProfileTexture.Type.ELYTRA),
                signatureState
        );
    }

    @Override
    public @Nullable ProfileResult fetchProfile(final UUID profileId, final boolean requireSecure) {
        return delegate.fetchProfile(profileId, requireSecure);
    }

    @Override
    public String getSecurePropertyValue(final Property property) throws InsecurePublicKeyException {
        return delegate.getSecurePropertyValue(property);
    }

    private SignatureState getPropertySignatureState(final Property property) {
        try {
            delegate.getSecurePropertyValue(property);
            return SignatureState.SIGNED;
        } catch (InsecurePublicKeyException.MissingException e) {
            return SignatureState.UNSIGNED;
        } catch (InsecurePublicKeyException e) {
            return SignatureState.INVALID;
        }
    }
}
