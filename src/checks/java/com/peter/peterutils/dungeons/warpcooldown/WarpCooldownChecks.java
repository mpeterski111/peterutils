package com.peter.peterutils.dungeons.warpcooldown;

import com.peter.peterutils.dungeons.DungeonEntryMessages;

public final class WarpCooldownChecks {
    public static void main(String[] args) {
        expect(true, "FnLover entered The Catacombs, Floor VII!");
        expect(true, "[MVP++] FnLover entered The Catacombs, Floor VII!");
        expect(true, "§b[MVP§c++§b] FnLover§r entered §cThe Catacombs, Floor VII!");
        expect(true, "--------------------\n  [MVP+] FnLover entered The Catacombs, Floor VII!\n--------------------");
        expect(true, "------ [MVP+] FnLover entered The Catacombs, Floor VI! ------");
        expect(true, "[MVP+] FnLover entered The Catacombs (M7)!");
        expect(true, "FnLover entered Catacombs (F7)!");
        expect(false, "Party > [MVP+] FnLover: FnLover entered The Catacombs, Floor VII!");
        expect(false, "[MVP+] FnLover: entered The Catacombs, Floor VII!");
        expect(false, "[BOSS] Maxor: FnLover entered The Catacombs, Floor VII!");
        expect(false, "You have joined a party!");
        expect(false, "FnLover entered the hub!");
        expect(false, "");
        expect(false, null);
        System.out.println("Warp Cooldown trigger checks passed.");
    }

    private static void expect(boolean expected, String message) {
        if (DungeonEntryMessages.matches(message) != expected)
            throw new AssertionError("Unexpected dungeon-entry match: " + message);
    }
}
