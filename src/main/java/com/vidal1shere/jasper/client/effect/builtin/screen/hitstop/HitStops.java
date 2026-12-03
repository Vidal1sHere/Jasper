package com.vidal1shere.jasper.client.effect.builtin.screen.hitstop;

import com.vidal1shere.jasper.client.JasperClientConfig;
import com.vidal1shere.jasper.client.effect.timeline.ClientEffects;
import net.minecraft.Util;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

// The whole client freezes like a lag spike, then the timer catches up the frozen ticks, so it is never behind the server
@OnlyIn(Dist.CLIENT)
public final class HitStops {
    private static long frozenUntil;

    static {
        ClientEffects.clearOnLogout(() -> frozenUntil = 0L);
    }

    static void start(float duration) {
        long length = Math.round(duration * JasperClientConfig.HIT_STOP_SCALE.get());
        if (length > 0L) {
            frozenUntil = Math.max(frozenUntil, Util.getMillis() + length);
        }
    }

    public static boolean isFrozen() {
        return Util.getMillis() < frozenUntil;
    }
}
