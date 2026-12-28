package com.nancalastarry.dragonsurvivalvisual.client;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.resources.ResourceKey;

/**
 * Factory for standalone Holder.Reference instances backed by both a real ResourceKey
 * and a direct value (in MC 1.20.1 Holder.Reference's constructor is private).
 */
public final class VisualHolder {
    private static final HolderOwner<Object> DUMMY_OWNER = new HolderOwner<>() {
    };

    private VisualHolder() {
    }

    @SuppressWarnings("unchecked")
    private static <T> HolderOwner<T> dummyOwner() {
        return (HolderOwner<T>) DUMMY_OWNER;
    }

    public static <T> Holder.Reference<T> create(ResourceKey<T> key, T value) {
        Holder.Reference<T> ref = Holder.Reference.createStandAlone(dummyOwner(), key);
        ref.bindValue(value);
        return ref;
    }
}
