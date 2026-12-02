package com.vidal1shere.jasper.client.effect;

import com.vidal1shere.jasper.client.molang.MolangContext;
import com.vidal1shere.jasper.client.animation.AnimationTrack;
import com.vidal1shere.jasper.client.data.CapturedLocator;
import com.vidal1shere.jasper.client.data.LocatorData;
import com.vidal1shere.jasper.client.registry.ClientAttachments;
import com.vidal1shere.jasper.layer.AnimationTarget;
import com.vidal1shere.jasper.util.ClientView;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

@OnlyIn(Dist.CLIENT)
public final class EffectContext {
    public static final long FRESH_TICKS = 2L;

    private final Entity entity;
    private final AnimationTarget target;
    @Nullable
    private final String locator;
    private final boolean follow;
    private final boolean persist;
    private final boolean bound;
    private final Supplier<Vec3> fallback;
    @Nullable
    private final AnimationTrack.Fade fade;
    private final MolangContext molang;
    private Vec3 position;

    public EffectContext(Entity entity, AnimationTarget target, @Nullable String locator, boolean follow, boolean persist, boolean bound) {
        this(entity, target, locator, follow, persist, bound, entity::position, null, new MolangContext());
    }

    /*
     * The fallback stands in while the locator is not rendered, or always without one; the fade that fired the effect owns its locators.
     * The molang context holds the queries of when the effect fired, for the numbers of the effect.
     */
    public EffectContext(Entity entity, AnimationTarget target, @Nullable String locator, boolean follow, boolean persist, boolean bound, Supplier<Vec3> fallback,
                         @Nullable AnimationTrack.Fade fade, MolangContext molang) {
        this.entity = entity;
        this.target = target;
        this.locator = locator;
        this.follow = follow;
        this.persist = persist;
        this.bound = bound;
        this.fallback = fallback;
        this.fade = fade;
        this.molang = molang;
        Vec3 located = locator == null ? null : located(locator);
        this.position = located != null ? located : fallback.get();
    }

    public Entity entity() {
        return entity;
    }

    public AnimationTarget target() {
        return target;
    }

    public boolean follow() {
        return follow;
    }

    public boolean persist() {
        return persist;
    }

    public boolean bound() {
        return bound;
    }

    public MolangContext molang() {
        return molang;
    }

    // A hand or armor target seen from its own eyes is recorded and drawn in the hand pass, armor only fires there on the arm
    public boolean inHandPass() {
        return target != AnimationTarget.MODEL && ClientView.isFirstPerson(entity);
    }

    // A following effect falls back to the entity while its locator is not rendered (first person, off screen)
    public Vec3 position() {
        if (follow && !entity.isRemoved()) {
            Vec3 located = locator == null ? null : located(locator);
            position = located != null ? located : fallback.get();
        }
        return position;
    }

    // Drawn in the last ticks by the animation that fired the effect, or by any animation of the target for an effect played from outside one
    @Nullable
    public Vec3 located(String name) {
        CapturedLocator captured = captured(name);
        return captured == null || captured.tick() < entity.level().getGameTime() - FRESH_TICKS ? null : captured.position();
    }

    @Nullable
    public Vec3 inFrame(String name, long frame) {
        CapturedLocator captured = captured(name);
        return captured == null || captured.frame() != frame ? null : captured.position();
    }

    @Nullable
    private CapturedLocator captured(String name) {
        if (fade != null) {
            return fade.locator(name);
        }
        LocatorData data = entity.getExistingDataOrNull(ClientAttachments.LOCATORS);
        return data == null ? null : data.get(target, name);
    }
}
