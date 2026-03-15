package com.cnc.model;

import java.util.List;

public class Configuration {
    private final long id;
    private final String name;
    private final List<Axis> axes;

    public Configuration(long id, String name, List<Axis> axes) {
        this.id = id;
        this.name = name;
        this.axes = List.copyOf(axes);
    }

    public long getId() { return id; }
    public String getName() { return name; }
    public List<Axis> getAxes() { return axes; }

    @Override
    public String toString() { return name; }
}
