package com.vidal1shere.jasper.client.data;

import com.vidal1shere.jasper.layer.AnimationTarget;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

// The last capture of each locator name, whatever animation drew it, for effects played from outside an animation
@OnlyIn(Dist.CLIENT)
public final class LocatorData {
    private final Map<AnimationTarget, Map<String, CapturedLocator>> captured = new EnumMap<>(AnimationTarget.class);

    public void put(AnimationTarget target, String locator, CapturedLocator capture) {
        captured.computeIfAbsent(target, key -> new HashMap<>()).put(locator, capture);
    }

    @Nullable
    public CapturedLocator get(AnimationTarget target, String locator) {
        Map<String, CapturedLocator> locators = captured.get(target);
        return locators == null ? null : locators.get(locator);
    }
}
