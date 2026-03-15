package com.cnc.model;

public class Step {
    private final long id;
    private final String name;
    private final Axis axis;
    private final StepFunction function;

    public Step(long id, String name, Axis axis, StepFunction function) {
        this.id = id;
        this.name = name;
        this.axis = axis;
        this.function = function;
    }

    public long getId() { return id; }
    public String getName() { return name; }
    public Axis getAxis() { return axis; }
    public StepFunction getFunction() { return function; }

    @Override
    public String toString() { return name; }
}
