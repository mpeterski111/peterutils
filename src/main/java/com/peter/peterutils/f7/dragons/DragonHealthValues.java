package com.peter.peterutils.f7.dragons;

import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;

import java.util.HashMap;
import java.util.Map;

/** Noamm's health metadata handling, retaining values while a dragon is unloaded. */
final class DragonHealthValues {
    private final Map<Integer, Float> health = new HashMap<>();

    void spawned(int id) {
        health.compute(id, (key, previous) -> previous == null || previous <= 0 ? 1_000_000_000f : previous);
    }

    void loaded(int id, float currentHealth) {
        health.putIfAbsent(id, currentHealth);
    }

    void update(ClientboundSetEntityDataPacket packet) {
        if (!health.containsKey(packet.id())) return;
        for (var item : packet.packedItems()) {
            if (item.id() == 9 && item.value() instanceof Float value && Float.isFinite(value)) {
                health.put(packet.id(), value);
                return;
            }
        }
    }

    float get(int id) {
        return health.getOrDefault(id, 0f);
    }

    void clear() {
        health.clear();
    }
}
