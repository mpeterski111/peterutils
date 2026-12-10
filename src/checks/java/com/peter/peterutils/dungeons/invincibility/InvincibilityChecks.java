package com.peter.peterutils.dungeons.invincibility;

public final class InvincibilityChecks {
    public static void main(String[] args) {
        for (String[] order : new String[][]{
            {"SPIRIT", "BONZO", "PHOENIX"}, {"SPIRIT", "PHOENIX", "BONZO"},
            {"BONZO", "SPIRIT", "PHOENIX"}, {"BONZO", "PHOENIX", "SPIRIT"},
            {"PHOENIX", "SPIRIT", "BONZO"}, {"PHOENIX", "BONZO", "SPIRIT"}
        }) {
            var sequence = new InvincibilityProcSequence();
            for (int index = 0; index < order.length; index++) {
                check(sequence.proc(order[index]) == index + 1, "activation order, not mask identity, determines the count");
            }
            sequence.ready(order[0]);
            check(sequence.proc(order[1]) == 1, "a used source becoming ready resets the chain");
            check(sequence.proc(order[1]) == 1, "a repeated source starts a new cycle");
            sequence.reset();
            check(sequence.proc(order[2]) == 1, "disconnect/run resets clear the count");
        }
        var sequence = new InvincibilityProcSequence();
        sequence.proc("SPIRIT");
        sequence.ready("PHOENIX");
        check(sequence.proc("BONZO") == 2, "an unused source becoming ready does not reset active masks");
        System.out.println("All mask/pet activation orders, cooldown and reset checks passed.");
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
