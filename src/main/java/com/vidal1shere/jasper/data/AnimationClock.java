package com.vidal1shere.jasper.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vidal1shere.jasper.registry.JasperAttachments;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.attachment.IAttachmentHolder;

// The time of the animations of an entity: the level time minus every tick it spent paused, held while it is paused
public record AnimationClock(long offset, boolean paused, long pausedAt) {
    public static final AnimationClock RUNNING = new AnimationClock(0L, false, 0L);

    public static final Codec<AnimationClock> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.LONG.fieldOf("offset").forGetter(AnimationClock::offset),
            Codec.BOOL.fieldOf("paused").forGetter(AnimationClock::paused),
            Codec.LONG.fieldOf("paused_at").forGetter(AnimationClock::pausedAt)
    ).apply(instance, AnimationClock::new));

    public static final StreamCodec<ByteBuf, AnimationClock> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, AnimationClock::offset,
            ByteBufCodecs.BOOL, AnimationClock::paused,
            ByteBufCodecs.VAR_LONG, AnimationClock::pausedAt,
            AnimationClock::new);

    public static AnimationClock of(IAttachmentHolder holder) {
        AnimationClock clock = holder.getExistingDataOrNull(JasperAttachments.CLOCK);
        return clock == null ? RUNNING : clock;
    }

    public AnimationClock pause(long tick) {
        return paused ? this : new AnimationClock(offset, true, tick);
    }

    public AnimationClock resume(long tick) {
        return paused ? new AnimationClock(offset + tick - pausedAt, false, 0L) : this;
    }

    public double time(double tick) {
        return (paused ? Math.min(tick, pausedAt) : tick) - offset;
    }

    public long time(long tick) {
        return (paused ? Math.min(tick, pausedAt) : tick) - offset;
    }
}
