package com.scriptedsmp;

import java.util.ArrayDeque;

/** Big block jobs are spread over ticks so the server never freezes. */
final class Work {
    private static final ArrayDeque<Runnable> QUEUE = new ArrayDeque<>();
    private static final long BUDGET = 8_000_000L; // 8 ms of each tick

    static void add(Runnable job) { QUEUE.add(job); }
    static boolean idle() { return QUEUE.isEmpty(); }

    static void tick() {
        long end = System.nanoTime() + BUDGET;
        while (!QUEUE.isEmpty() && System.nanoTime() < end) run();
    }

    static void flush() {
        while (!QUEUE.isEmpty()) run();
    }

    private static void run() {
        try { QUEUE.poll().run(); } catch (Throwable t) { t.printStackTrace(); }
    }
}
