package com.vidal1shere.jasper.layer;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vidal1shere.jasper.util.EnumNames;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/*
 * The hand only mirrors: an animation written for the right arm plays on the left one when the hand is on that side.
 * Loop makes a play once animation start over at its end; looping and held animations keep what their file says.
 * The first person animation is timed by the played one.
 */
public record PlayOptions(float speed, InteractionHand hand, boolean loop, @Nullable ResourceLocation firstPerson, PlayView view) {
    public static final PlayOptions DEFAULT = new PlayOptions(1.0F, InteractionHand.MAIN_HAND, false);

    // The fields of a saved play; each one left at its default is not written
    public static final MapCodec<PlayOptions> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.FLOAT.optionalFieldOf("speed", DEFAULT.speed).forGetter(PlayOptions::speed),
            EnumNames.codec(InteractionHand.class).optionalFieldOf("hand", DEFAULT.hand).forGetter(PlayOptions::hand),
            Codec.BOOL.optionalFieldOf("loop", DEFAULT.loop).forGetter(PlayOptions::loop),
            ResourceLocation.CODEC.optionalFieldOf("first_person").forGetter(options -> Optional.ofNullable(options.firstPerson())),
            EnumNames.codec(PlayView.class).optionalFieldOf("view", DEFAULT.view).forGetter(PlayOptions::view)
    ).apply(instance, (speed, hand, loop, firstPerson, view) -> new PlayOptions(speed, hand, loop, firstPerson.orElse(null), view)));

    public static final StreamCodec<FriendlyByteBuf, PlayOptions> STREAM_CODEC = StreamCodec.of(PlayOptions::write, PlayOptions::read);

    public PlayOptions(float speed, InteractionHand hand, boolean loop) {
        this(speed, hand, loop, null, PlayView.ALL);
    }

    public PlayOptions withSpeed(float speed) {
        return new PlayOptions(speed, hand, loop, firstPerson, view);
    }

    public PlayOptions withHand(InteractionHand hand) {
        return new PlayOptions(speed, hand, loop, firstPerson, view);
    }

    public PlayOptions withLoop(boolean loop) {
        return new PlayOptions(speed, hand, loop, firstPerson, view);
    }

    public PlayOptions withFirstPerson(@Nullable ResourceLocation firstPerson) {
        return new PlayOptions(speed, hand, loop, firstPerson, view);
    }

    public PlayOptions withView(PlayView view) {
        return new PlayOptions(speed, hand, loop, firstPerson, view);
    }

    private static void write(FriendlyByteBuf buffer, PlayOptions options) {
        buffer.writeFloat(options.speed);
        buffer.writeEnum(options.hand);
        buffer.writeBoolean(options.loop);
        buffer.writeNullable(options.firstPerson, FriendlyByteBuf::writeResourceLocation);
        buffer.writeEnum(options.view);
    }

    private static PlayOptions read(FriendlyByteBuf buffer) {
        return new PlayOptions(buffer.readFloat(), buffer.readEnum(InteractionHand.class), buffer.readBoolean(), buffer.readNullable(FriendlyByteBuf::readResourceLocation), buffer.readEnum(PlayView.class));
    }
}
