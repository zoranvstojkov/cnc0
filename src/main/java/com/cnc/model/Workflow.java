package com.cnc.model;

import java.util.List;

public class Workflow {
    private final long id;
    private final String name;
    private final List<Step> steps;

    public Workflow(long id, String name, List<Step> steps) {
        this.id = id;
        this.name = name;
        this.steps = List.copyOf(steps);
    }

    public long getId() { return id; }
    public String getName() { return name; }
    public List<Step> getSteps() { return steps; }

    @Override
    public String toString() { return name; }
}
