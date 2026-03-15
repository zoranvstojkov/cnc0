package com.cnc.model;

public class StepFunction {
    private final long id;
    private final String name;

    public StepFunction(long id, String name) {
        this.id = id;
        this.name = name;
    }

    public long getId() { return id; }
    public String getName() { return name; }

    @Override
    public String toString() { return name; }
}
