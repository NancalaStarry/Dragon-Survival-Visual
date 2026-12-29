package com.nancalastarry.dragonsurvivalvisual.client;

import by.dragonsurvivalteam.dragonsurvival.registry.DSDataMaps;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.resources.ResourceKey;
import net.neoforged.neoforge.registries.datamaps.DataMapType;

/**
 * A Holder.Reference backed by both a real ResourceKey and a direct value.
 * Extending Holder.Reference lets offline visual registries satisfy APIs like
 * DragonSurvival's ResourceHelper.get(...) and ResourceHelper.all(...) on vanilla servers,
 * and serves offline STAGE_RESOURCES / BODY_ICONS DataMaps discovered from addon jars.
 */
public final class VisualHolder<T> extends Holder.Reference<T> {
    private static final HolderOwner<Object> DUMMY_OWNER = new HolderOwner<>() {
    };

    @SuppressWarnings("unchecked")
    private static <T> HolderOwner<T> dummyOwner() {
        return (HolderOwner<T>) DUMMY_OWNER;
    }

    public VisualHolder(ResourceKey<T> key, T value) {
        super(Type.STAND_ALONE, dummyOwner(), key, value);
    }

    @SuppressWarnings("unchecked")
    @Override
    public <A> A getData(DataMapType<T, A> type) {
        if (type == DSDataMaps.STAGE_RESOURCES) {
            return (A) VisualDragonFactory.getStageResourcesMap(key().identifier());
        }
        if (type == DSDataMaps.BODY_ICONS) {
            return (A) VisualDragonFactory.getBodyIconsMap(key().identifier());
        }
        return super.getData(type);
    }

    @Override
    public boolean canSerializeIn(HolderOwner<T> owner) {
        return true;
    }

    @Override
    public boolean is(ResourceKey<T> otherKey) {
        return key().equals(otherKey);
    }

    @Override
    public boolean is(Holder<T> other) {
        if (other == this) {
            return true;
        }
        return other.unwrapKey().map(key()::equals).orElse(false);
    }
}
