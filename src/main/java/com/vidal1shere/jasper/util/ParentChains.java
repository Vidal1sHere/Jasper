package com.vidal1shere.jasper.util;

import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;

// Names whose parent can be another name of the same set, like locators and model attachments, the parent function gives null where the chain leaves the set
public final class ParentChains {
    // The first name whose chain comes back to a name it passed, or null when every chain ends
    @Nullable
    public static String loop(Collection<String> names, Function<String, @Nullable String> parent) {
        for (String name : names) {
            Set<String> seen = new HashSet<>();
            for (String current = name; current != null; current = parent.apply(current)) {
                if (!seen.add(current)) {
                    return name;
                }
            }
        }
        return null;
    }
}
