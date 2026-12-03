package com.vidal1shere.jasper.client.effect.timeline;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

// How long an effect holds: as long as it runs by itself, until its animation leaves, or until a time of the animation (seconds from its start outside one)
@OnlyIn(Dist.CLIENT)
public sealed interface Until {
    Until NONE = new None();
    Until END = new End();

    static Until at(float time) {
        return new At(time);
    }

    // Bound effects end with their animation, unbound ones run their course
    default boolean bound() {
        return !(this instanceof None);
    }

    // The same time a cycle later, for a looping animation whose keyframe fired again
    default Until shifted(float offset) {
        return this instanceof At at ? new At(at.time + offset) : this;
    }

    default boolean reached(float elapsed) {
        return this instanceof At at && at.time <= elapsed;
    }

    record None() implements Until {
    }

    record End() implements Until {
    }

    record At(float time) implements Until {
    }
}
