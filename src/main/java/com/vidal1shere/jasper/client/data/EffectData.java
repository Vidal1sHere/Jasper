package com.vidal1shere.jasper.client.data;

import com.vidal1shere.jasper.client.effect.timeline.EffectHandle;
import com.vidal1shere.jasper.client.effect.timeline.PendingEffect;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.List;

@OnlyIn(Dist.CLIENT)
public final class EffectData {
    private final List<EffectHandle> running = new ArrayList<>();
    private final List<PendingEffect> pending = new ArrayList<>();

    public List<EffectHandle> running() {
        return running;
    }

    public List<PendingEffect> pending() {
        return pending;
    }
}
