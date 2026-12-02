package com.vidal1shere.jasper.client.animation.locator;

import net.minecraft.client.model.geom.PartPose;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

// A declared locator: it hangs from a bone or another locator and its keyframes move it
@OnlyIn(Dist.CLIENT)
public record Locator(String parent, PartPose rest) {
    public PartPose rest(boolean mirrored) {
        return mirrored ? PartPose.offset(-rest.x, rest.y, rest.z) : rest;
    }

    // The parent within the declared locators, null when it is a bone
    @Nullable
    public static String parent(Map<String, Locator> locators, String name) {
        Locator locator = locators.get(name);
        return locator == null ? null : locator.parent();
    }
}
