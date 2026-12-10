package com.peter.peterutils.general.slotlocking;

import java.io.StringReader;

public final class SlotLockingChecks {
    public static void main(String[] args) throws Exception {
        var config = new SlotLockingConfig();
        config.lockItem = false;
        config.bindSlot = false;
        var instance = SlotLockingConfig.class.getDeclaredField("instance");
        instance.setAccessible(true);
        Object previous = instance.get(null);
        try {
            instance.set(null, config);
            // Disabled callbacks must not access a screen, slot, player, or renderer.
            SlotLocking.renderSlot(null, null, null);
            SlotLocking.renderBindings(null, null, 0, 0);
        } finally {
            instance.set(null, previous);
        }
        var restored = SlotLockingConfig.read(new StringReader(
            "{\"lockedUuids\":null,\"boundSlots\":[null,{\"hotbar\":1,\"inventory\":12},"
                + "{\"hotbar\":99,\"inventory\":12}]}"));
        check(restored.lockedUuids != null, "null UUID lists recover");
        check(restored.boundSlots.size() == 1, "null and invalid bindings do not reach rendering or clicks");
        check(restored.boundSlots.getFirst().hotbar() == 1 && restored.boundSlots.getFirst().inventory() == 12,
            "valid saved bindings are retained");
        System.out.println("Disabled slot callbacks and saved binding validation checks passed.");
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
