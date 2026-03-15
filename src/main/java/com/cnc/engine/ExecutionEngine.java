package com.cnc.engine;

import com.cnc.model.*;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

public class ExecutionEngine implements Runnable {

    public enum State { IDLE, RUNNING, PAUSED, STOPPED, FINISHED }

    private final Configuration configuration;
    private final Workflow workflow;
    private final AtomicReference<State> state = new AtomicReference<>(State.IDLE);
    private final Map<String, Double> positions = new LinkedHashMap<>();
    private volatile int currentStepIndex = 0;
    private volatile double stepProgress = 0.0;
    private Thread thread;

    public ExecutionEngine(Configuration configuration, Workflow workflow) {
        this.configuration = configuration;
        this.workflow = workflow;
        for (Axis a : configuration.getAxes()) {
            positions.put(a.getName(), 0.0);
        }
    }

    public synchronized void start() {
        if (state.get() != State.IDLE) return;
        state.set(State.RUNNING);
        thread = new Thread(this, "cnc-engine");
        thread.setDaemon(true);
        thread.start();
    }

    public void pause() {
        state.compareAndSet(State.RUNNING, State.PAUSED);
    }

    public synchronized void resume() {
        if (state.compareAndSet(State.PAUSED, State.RUNNING)) {
            notify();
        }
    }

    public void stop() {
        state.set(State.STOPPED);
        synchronized (this) { notify(); }
    }

    public State getState() { return state.get(); }
    public int getCurrentStepIndex() { return currentStepIndex; }
    public double getStepProgress() { return stepProgress; }
    public Workflow getWorkflow() { return workflow; }
    public Configuration getConfiguration() { return configuration; }

    public synchronized Map<String, Double> getPositions() {
        return new LinkedHashMap<>(positions);
    }

    @Override
    public void run() {
        var steps = workflow.getSteps();
        for (int i = 0; i < steps.size(); i++) {
            currentStepIndex = i;
            Step step = steps.get(i);
            String axisName = step.getAxis().getName();

            // Simulate 100 ticks per step
            for (int tick = 0; tick <= 100; tick++) {
                synchronized (this) {
                    while (state.get() == State.PAUSED) {
                        try { wait(); } catch (InterruptedException e) { return; }
                    }
                    if (state.get() == State.STOPPED) return;
                }

                stepProgress = tick / 100.0;

                // Simulate position change based on function type
                double delta = simulateDelta(step.getFunction().getName(), tick);
                if (positions.containsKey(axisName)) {
                    positions.put(axisName, delta);
                }

                try { Thread.sleep(50); } catch (InterruptedException e) { return; }
            }
        }
        state.set(State.FINISHED);
    }

    private double simulateDelta(String functionName, int tick) {
        double t = tick / 100.0;
        return switch (functionName) {
            case "Linear Move" -> t * 100.0;
            case "Rapid Move" -> t * 200.0;
            case "Arc CW" -> Math.sin(t * Math.PI) * 50.0;
            default -> t * 100.0;
        };
    }
}
