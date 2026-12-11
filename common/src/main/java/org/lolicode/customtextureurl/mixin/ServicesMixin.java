package org.lolicode.customtextureurl.mixin;

import com.mojang.authlib.minecraft.SessionService;
import com.mojang.authlib.services.MinecraftServicesDiscoveryService;
import net.minecraft.server.Services;
import org.lolicode.customtextureurl.CustomSessionService;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.io.File;

@Mixin(Services.class)
public abstract class ServicesMixin {
    @ModifyVariable(
            method = "create",
            at = @At(value = "STORE", ordinal = 0),
            ordinal = 0
    )
    private static SessionService customtextureurl$wrapSessionService(
            SessionService sessionService,
            MinecraftServicesDiscoveryService discoveryService,
            File gameDir
    ) {
        return new CustomSessionService(sessionService, discoveryService);
    }
}
