package com.peter.peterutils.f7.autoss;
import java.util.ArrayList;
import java.util.List;

/** CC0 Noamm9 SimonSays solution/skip/click rules, translated from Kotlin. */
public final class SimonSequence {
    private final List<Integer> solution = new ArrayList<>();
    private int flashedButtons;
    private boolean skipOver;
    private long lastClick;
    private int stage;
    private int firstClicked = -1;
    private int returnTarget = -1;
    public void flash(int index, boolean ssSkip) {
        int button = 1 << index;
        if ((flashedButtons & button) != 0) return;
        flashedButtons |= button;
        if (ssSkip && solution.size() == 2 && !skipOver) {
            solution.removeFirst();
        }
        solution.add(index);
    }
    public void buttonsRemoved() {
        solution.clear();
        flashedButtons = 0;
        firstClicked = -1;
    }
    public void buttonsReady() { stage = Math.max(stage, solution.size()); skipOver = true; }
    public int expected() { return solution.isEmpty() ? -1 : solution.getFirst(); }
    public int upcoming(int offset) { return offset < solution.size() ? solution.get(offset) : -1; }
    public int stage() { return stage; }
    public int returnTarget() { return returnTarget; }
    public boolean canTrigger(long tick) { return lastClick + 2 < tick; }
    public void observeClick(int index, long tick) {
        if (index >= 0 && index == expected()) click(index, tick, false, false);
    }
    public boolean click(int index, long tick, boolean blockWrong, boolean sneaking) {
        if (solution.isEmpty()) return false;
        if (lastClick == tick) return true;
        lastClick = tick;
        if (index != expected()) {
            if (blockWrong && !sneaking) return true;
            if (solution.size() == 3 && index == solution.get(1)) {
                rememberFirstClick(index);
                solution.remove(1); solution.removeFirst();
            }
        } else {
            rememberFirstClick(index);
            solution.removeFirst();
        }
        if (solution.isEmpty() && firstClicked >= 0) {
            returnTarget = firstClicked;
            firstClicked = -1;
        }
        return false;
    }
    private void rememberFirstClick(int index) {
        if (firstClicked < 0) firstClicked = index;
        returnTarget = -1;
    }
    public void reset() {
        solution.clear(); skipOver = false; flashedButtons = 0; stage = 0; lastClick = 0;
        firstClicked = -1; returnTarget = -1;
    }
}
