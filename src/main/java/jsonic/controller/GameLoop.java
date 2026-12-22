package jsonic.controller;

import jsonic.utils.GameConstants;

/**
 * Calls onTick() 60 times per second on its own thread. If a frame is late,
 * the missing ticks are run right after, up to MAX_CATCH_UP_TICKS.
 */
public class GameLoop implements Runnable {

    public interface TickListener {
        void onTick(); // GameEngine
    }

    private static final double NANOS_PER_TICK = 1_000_000_000.0 / GameConstants.FPS;
    private static final int MAX_CATCH_UP_TICKS = 5;

    private final TickListener listener;
    private Thread gameThread;
    private volatile boolean running = false;
    private volatile int currentFPS = 0; // updated every second

    public GameLoop(TickListener listener) {
        this.listener = listener;
    }

    public void start() {
        if (running) return;
        running = true;
        gameThread = new Thread(this, "GameLoop");
        gameThread.start();
    }

    public void stop() {
        running = false;
        if (gameThread != null) {
            try { gameThread.join(1000); }
            catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }
    }

    @Override
    public void run() {
        double delta = 0.0;
        long lastTime = System.nanoTime();
        long fpsTimer = 0L;
        int tickCount = 0;

        while (running) {
            long currentTime = System.nanoTime();
            long elapsed = currentTime - lastTime;
            lastTime = currentTime;

            delta += elapsed / NANOS_PER_TICK;
            fpsTimer += elapsed;

            int catchUpCap = 0;
            while (delta >= 1.0 && catchUpCap < MAX_CATCH_UP_TICKS) {
                listener.onTick();
                delta--;
                catchUpCap++;
                tickCount++;
            }
            if (delta >= 1.0) delta = 0.0; // the rest of the delay is dropped

            if (fpsTimer >= 1_000_000_000L) {
                currentFPS = tickCount;
                tickCount = 0;
                fpsTimer -= 1_000_000_000L;
            }

            // sleep until the next tick
            long remainingMillis = (long) ((1.0 - delta) * NANOS_PER_TICK) / 1_000_000L;
            if (remainingMillis > 0) {
                try {
                    Thread.sleep(remainingMillis);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            } else {
                Thread.yield();
            }
        }
    }

    public int getCurrentFPS() { return currentFPS; }
}
