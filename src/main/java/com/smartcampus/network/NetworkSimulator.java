package com.smartcampus.network;

import com.smartcampus.model.NetworkLog;
import com.smartcampus.service.NetworkService;
import com.smartcampus.utils.AppLogger;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * NetworkSimulator - programmatic simulation engine that can run on a schedule.
 * Used by NetworkController via JavaFX Timeline; this class provides the
 * background scheduling API for non-UI use cases.
 *
 * @author Smart Campus Team
 */
public class NetworkSimulator {

    private static final AppLogger logger = AppLogger.getInstance();
    private final NetworkService networkService;
    private ScheduledExecutorService scheduler;
    private ScheduledFuture<?> task;
    private Consumer<NetworkLog> eventCallback;

    public NetworkSimulator(NetworkService networkService) {
        this.networkService = networkService;
    }

    /**
     * Starts the simulation scheduler.
     *
     * @param intervalSeconds interval between events
     * @param callback        called with each generated log (on scheduler thread)
     */
    public void start(int intervalSeconds, Consumer<NetworkLog> callback) {
        if (scheduler != null && !scheduler.isShutdown()) {
            logger.warn("NETWORK_SIM", "Simulator already running.");
            return;
        }
        this.eventCallback = callback;
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "NetworkSimulator");
            t.setDaemon(true);
            return t;
        });
        task = scheduler.scheduleAtFixedRate(this::tick, 0, intervalSeconds, TimeUnit.SECONDS);
        logger.info("NETWORK_SIM", "Simulation started (interval=" + intervalSeconds + "s)");
    }

    /** Stops the simulation. */
    public void stop() {
        if (task != null) task.cancel(false);
        if (scheduler != null) scheduler.shutdownNow();
        logger.info("NETWORK_SIM", "Simulation stopped.");
    }

    /** Single simulation tick - generates one event. */
    private void tick() {
        try {
            NetworkLog log = networkService.simulateNetworkEvent();
            if (eventCallback != null) eventCallback.accept(log);
        } catch (Exception e) {
            logger.error("NETWORK_SIM", "Tick error: " + e.getMessage());
        }
    }

    /** Generates a burst of events synchronously. */
    public List<NetworkLog> burst(int count) {
        return networkService.simulateBatch(count);
    }

    public boolean isRunning() {
        return scheduler != null && !scheduler.isShutdown() && task != null && !task.isDone();
    }
}
