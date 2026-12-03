package com.vidal1shere.jasper.client.effect.builtin.screen;

import com.vidal1shere.jasper.client.effect.timeline.ClientEffects;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;

// The running fades of one kind of screen effect, each with the values it started with; its client option off drops them all
@OnlyIn(Dist.CLIENT)
public final class ScreenEffects<V> {
    private final BooleanSupplier enabled;
    private final List<Running<V>> active = new ArrayList<>();

    public ScreenEffects(BooleanSupplier enabled) {
        this.enabled = enabled;
        ClientEffects.clearOnLogout(active::clear);
    }

    public ScreenFade start(V value, ScreenFade fade) {
        active.add(new Running<>(fade, value));
        return fade;
    }

    // The ones still running at now, after the finished ones are dropped
    public void forEach(double now, BiConsumer<ScreenFade, V> action) {
        if (active.isEmpty()) {
            return;
        }
        if (!enabled.getAsBoolean()) {
            active.clear();
            return;
        }
        active.removeIf(running -> running.fade.over(now));
        for (Running<V> running : active) {
            action.accept(running.fade, running.value);
        }
    }

    private record Running<V>(ScreenFade fade, V value) {
    }
}
