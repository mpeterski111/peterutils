package com.peter.peterutils.f7.autoss;

/** Runs without Minecraft: regression scenarios from the upstream solver rules. */
public final class SimonSequenceChecks {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        SimonSequence s = new SimonSequence();
        s.flash(4, false); s.flash(7, false); s.buttonsReady();
        check(s.stage() == 2 && s.expected() == 4, "normal reveal order");
        check(s.upcoming(0) == 4 && s.upcoming(1) == 7 && s.upcoming(2) == -1,
            "solver positions follow reveal order");
        check(!s.click(4, 10, false, false) && s.expected() == 7, "correct click advances");
        check(s.upcoming(0) == 7 && s.upcoming(1) == -1, "solver shifts the remaining positions");
        check(s.click(7, 10, false, false) && s.expected() == 7, "same-tick duplicate blocked");
        check(!s.canTrigger(12) && s.canTrigger(13), "three server ticks between triggers");
        check(!s.click(7, 13, false, false) && s.expected() == -1, "round completed");
        check(s.returnTarget() == 4, "completed round returns aim to its first button without requeueing clicks");
        s.buttonsRemoved(); s.flash(4, false); s.flash(7, false); s.flash(9, false); s.buttonsReady();
        check(s.stage() == 3 && s.expected() == 4, "next round rebuilds its queue");
        check(s.returnTarget() == 4, "return aim survives the next round's reveal");
        check(s.click(9, 16, true, false) && s.expected() == 4, "wrong-click protection");
        check(!s.click(7, 19, true, true) && s.expected() == 9, "sneak override and upstream skip correction");
        check(s.returnTarget() == -1, "next round click ends idle return");
        s.reset(); s.flash(1, true); s.flash(2, true); s.flash(3, true);
        check(s.expected() == 2, "initial SS skip drops first reveal");
        s.buttonsReady(); s.flash(5, true);
        check(s.expected() == 2, "skip stops after buttons appear");
        s.click(2, 30, false, false); s.click(3, 33, false, false); s.click(5, 36, false, false);
        check(s.returnTarget() == 2, "SS skip returns to the actual first clicked button");
        s.reset();
        check(s.expected() == -1 && s.stage() == 0, "world/disable/start reset clears state");
        check(s.returnTarget() == -1, "reset clears the remembered return position");

        s.flash(1, true); s.flash(2, true); s.flash(2, true);
        check(s.expected() == 1 && s.upcoming(1) == 2, "duplicate flash does not trigger SS skip");
        s.buttonsReady();
        s.observeClick(1, 10);
        s.flash(2, false);
        check(s.expected() == 2 && s.upcoming(1) == -1, "duplicate flash does not reinsert a pressed button");
        s.buttonsRemoved();
        check(s.expected() == 2, "Noamm keeps pending clicks when the check button disappears");
        s.reset();
        s.flash(1, false); s.flash(4, false); s.flash(3, false);
        s.buttonsReady();
        s.observeClick(4, 13);
        check(s.expected() == 3 && s.upcoming(1) == -1, "visual solver follows Noamm's second-button skip correction");
        s.observeClick(1, 13);
        check(s.expected() == 3, "same-tick duplicate input does not consume the remaining button");
        s.observeClick(3, 16);
        check(s.expected() == -1, "visual solver finishes the corrected sequence");
        s.buttonsRemoved();
        s.flash(1, false); s.flash(4, false);
        check(s.expected() == 1 && s.upcoming(1) == 4, "a pressed button can appear in the next reveal");
        s.buttonsRemoved();
        check(s.expected() == 1 && s.upcoming(1) == 4, "transient check-button removal never wipes a reveal");
        check(s.upcoming(-1) == -1 && s.upcoming(Integer.MIN_VALUE) == -1, "invalid preview offsets never index the sequence");
        check(s.upcoming(Integer.MAX_VALUE) == -1, "oversized preview offsets are empty");
        System.out.println("AutoSS sequence regression checks passed.");
    }
}
