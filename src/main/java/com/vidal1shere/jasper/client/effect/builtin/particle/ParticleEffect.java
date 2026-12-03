package com.vidal1shere.jasper.client.effect.builtin.particle;

import com.vidal1shere.jasper.client.molang.MolangContext;
import com.vidal1shere.jasper.client.molang.MolangVector;
import com.vidal1shere.jasper.client.effect.EffectNumber;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vidal1shere.jasper.client.effect.AnimationEffect;
import com.vidal1shere.jasper.client.effect.EffectContext;
import com.vidal1shere.jasper.client.effect.PlayingEffect;
import com.vidal1shere.jasper.client.effect.EffectCodecs;
import com.vidal1shere.jasper.client.effect.spec.ParticleShape;
import com.vidal1shere.jasper.util.ClientView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

@OnlyIn(Dist.CLIENT)
public record ParticleEffect(ParticleOptions particle, EffectNumber count, MolangVector spread, EffectNumber speed, MolangVector velocity, Optional<EffectNumber> lifetime, EffectNumber interval,
                             ParticleShape shape) implements AnimationEffect {
    private static final double MAX_DISTANCE_SQUARED = 32.0 * 32.0;

    public static final MapCodec<ParticleEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ParticleTypes.CODEC.fieldOf("particle").forGetter(ParticleEffect::particle),
            EffectCodecs.integer(1, Integer.MAX_VALUE).optionalFieldOf("count", EffectNumber.of(1.0F)).forGetter(ParticleEffect::count),
            EffectCodecs.vector().optionalFieldOf("spread", MolangVector.ZERO).forGetter(ParticleEffect::spread),
            EffectCodecs.number(0.0F, Float.MAX_VALUE).optionalFieldOf("speed", EffectNumber.of(0.0F)).forGetter(ParticleEffect::speed),
            EffectCodecs.vector().optionalFieldOf("velocity", MolangVector.ZERO).forGetter(ParticleEffect::velocity),
            EffectCodecs.integer(1, Integer.MAX_VALUE).optionalFieldOf("lifetime").forGetter(ParticleEffect::lifetime),
            EffectCodecs.integer(1, Integer.MAX_VALUE).optionalFieldOf("interval", EffectNumber.of(1.0F)).forGetter(ParticleEffect::interval),
            ParticleShape.CODEC.optionalFieldOf("shape", ParticleShape.GAUSSIAN).forGetter(ParticleEffect::shape)
    ).apply(instance, ParticleEffect::new));

    public ParticleEffect(ParticleOptions particle, int count, Vec3 spread, float speed, Vec3 velocity, Optional<Integer> lifetime, int interval, ParticleShape shape) {
        this(particle, EffectNumber.of(count), MolangVector.constant(spread), EffectNumber.of(speed), MolangVector.constant(velocity), lifetime.map(EffectNumber::of), EffectNumber.of(interval), shape);
    }

    @Override
    @Nullable
    public PlayingEffect start(EffectContext context) {
        Burst burst = burst(context.molang());
        if (!context.follow() && context.persist()) {
            spawn(burst, context.position(), context.entity(), null);
            return null;
        }
        PlayingParticles playing = new PlayingParticles(this, burst, context);
        playing.spawn(context);
        return playing;
    }

    Burst burst(MolangContext context) {
        return new Burst(count.round(context), spread.get(context), speed.get(context), velocity.get(context), lifetime.map(value -> value.round(context)));
    }

    // The particle engine returns the particles so they can be removed, but skips the checks of addParticle: the particles option and the camera distance
    void spawn(Burst burst, Vec3 at, Entity entity, @Nullable List<Particle> spawned) {
        Vec3 spread = burst.spread;
        Vec3 velocity = burst.velocity;
        float speed = burst.speed;
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return;
        }
        boolean force = particle.getType().getOverrideLimiter();
        if (!force && ClientView.camera().distanceToSqr(at) > MAX_DISTANCE_SQUARED) {
            return;
        }
        ParticleStatus status = minecraft.options.particles().get();
        RandomSource random = level.random;
        for (int i = 0; i < burst.count; i++) {
            if (!force && (status == ParticleStatus.MINIMAL || status == ParticleStatus.DECREASED && random.nextInt(3) == 0)) {
                continue;
            }
            Particle created;
            if (shape == ParticleShape.ENTITY) {
                double x = random.nextFloat() * 2.0F - 1.0F;
                double y = random.nextFloat() * 2.0F - 1.0F;
                double z = random.nextFloat() * 2.0F - 1.0F;
                if (x * x + y * y + z * z > 1.0) {
                    continue;
                }
                created = minecraft.particleEngine.createParticle(particle,
                        at.x + x * spread.x * entity.getBbWidth(), at.y + y * spread.y * entity.getBbHeight(), at.z + z * spread.z * entity.getBbWidth(),
                        velocity.x + x * speed, velocity.y + y * speed, velocity.z + z * speed);
            } else {
                created = minecraft.particleEngine.createParticle(particle,
                        at.x + random.nextGaussian() * spread.x, at.y + random.nextGaussian() * spread.y, at.z + random.nextGaussian() * spread.z,
                        velocity.x + random.nextGaussian() * speed, velocity.y + random.nextGaussian() * speed, velocity.z + random.nextGaussian() * speed);
            }
            if (created == null) {
                continue;
            }
            burst.lifetime.ifPresent(created::setLifetime);
            if (spawned != null) {
                spawned.add(created);
            }
        }
    }

    record Burst(int count, Vec3 spread, float speed, Vec3 velocity, Optional<Integer> lifetime) {
    }
}
