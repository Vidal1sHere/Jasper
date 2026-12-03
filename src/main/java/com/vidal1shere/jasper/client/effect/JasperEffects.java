package com.vidal1shere.jasper.client.effect;

import com.vidal1shere.jasper.Jasper;
import com.vidal1shere.jasper.client.effect.builtin.afterimage.AfterimageEffect;
import com.vidal1shere.jasper.client.effect.builtin.particle.ParticleEffect;
import com.vidal1shere.jasper.client.effect.builtin.screen.shake.CameraShakeEffect;
import com.vidal1shere.jasper.client.effect.builtin.screen.flash.FlashEffect;
import com.vidal1shere.jasper.client.effect.builtin.screen.fov.FovEffect;
import com.vidal1shere.jasper.client.effect.builtin.screen.hitstop.HitStopEffect;
import com.vidal1shere.jasper.client.effect.builtin.sound.SoundEffect;
import com.vidal1shere.jasper.client.effect.builtin.trail.TrailEffect;
import com.vidal1shere.jasper.util.TypeRegistry;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

// The built-in types register when the class first loads; mods register theirs in the client mod constructor, before the first resource load reads the animation files
@OnlyIn(Dist.CLIENT)
public final class JasperEffects {
    public static final TypeRegistry<AnimationEffect> TYPES = new TypeRegistry<>("Effect");

    public static final ResourceLocation SOUND = TYPES.register(Jasper.id("sound"), SoundEffect.CODEC);
    public static final ResourceLocation PARTICLE = TYPES.register(Jasper.id("particle"), ParticleEffect.CODEC);
    public static final ResourceLocation FLASH = TYPES.register(Jasper.id("flash"), FlashEffect.CODEC);
    public static final ResourceLocation FOV = TYPES.register(Jasper.id("fov"), FovEffect.CODEC);
    public static final ResourceLocation HIT_STOP = TYPES.register(Jasper.id("hit_stop"), HitStopEffect.CODEC);
    public static final ResourceLocation CAMERA_SHAKE = TYPES.register(Jasper.id("camera_shake"), CameraShakeEffect.CODEC);
    public static final ResourceLocation TRAIL = TYPES.register(Jasper.id("trail"), TrailEffect.CODEC);
    public static final ResourceLocation AFTERIMAGE = TYPES.register(Jasper.id("afterimage"), AfterimageEffect.CODEC);
}
