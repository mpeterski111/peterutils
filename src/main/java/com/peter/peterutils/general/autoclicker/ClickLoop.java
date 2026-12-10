package com.peter.peterutils.general.autoclicker;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/** Cancellable millisecond timer. Input checks and clicks run only on the client executor. */
public final class ClickLoop {
    public interface Pending { void cancel(); }
    public interface Timer { Pending after(long milliseconds, Runnable task); }

    private final Consumer<Runnable> client;
    private final Timer timer;
    private final BooleanSupplier allowed;
    private final BooleanSupplier mining;
    private final Runnable click;
    private final LongSupplier delay;
    private Pending pending;
    private long generation;
    private boolean running;

    public ClickLoop(Consumer<Runnable> client, Timer timer, BooleanSupplier allowed,
                     BooleanSupplier mining, Runnable click, LongSupplier delay) {
        this.client = client;
        this.timer = timer;
        this.allowed = allowed;
        this.mining = mining;
        this.click = click;
        this.delay = delay;
    }

    public boolean running() { return running; }

    public void start() {
        if (running) return;
        running = true;
        step(++generation);
    }

    public void stop() {
        running = false;
        generation++;
        if (pending != null) pending.cancel();
        pending = null;
    }

    private void step(long token) {
        if (!running || token != generation) return;
        if (!allowed.getAsBoolean()) { stop(); return; }
        try {
            if (!mining.getAsBoolean()) click.run();
            pending = timer.after(Math.clamp(delay.getAsLong(), 1, 1000), () -> client.accept(() -> step(token)));
        } catch (RuntimeException error) {
            stop();
            throw error;
        }
    }
}
