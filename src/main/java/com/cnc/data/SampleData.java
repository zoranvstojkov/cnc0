package com.cnc.data;

import com.cnc.model.*;

import java.util.List;

public final class SampleData {

    // Axes
    private static final Axis X = new Axis(1, "X Axis");
    private static final Axis Y = new Axis(2, "Y Axis");
    private static final Axis Z = new Axis(3, "Z Axis");
    private static final Axis SPINDLE = new Axis(4, "Spindle");

    // Functions
    private static final StepFunction LINEAR = new StepFunction(1, "Linear Move");
    private static final StepFunction RAPID = new StepFunction(2, "Rapid Move");
    private static final StepFunction ARC_CW = new StepFunction(3, "Arc CW");

    // Configurations
    private static final List<Configuration> CONFIGURATIONS = List.of(
            new Configuration(1, "3-Axis Mill", List.of(X, Y, Z)),
            new Configuration(2, "3-Axis + Spindle", List.of(X, Y, Z, SPINDLE)),
            new Configuration(3, "2-Axis Plotter", List.of(X, Y))
    );

    // Steps
    private static final Step RAPID_ORIGIN = new Step(1, "Rapid to origin", X, RAPID);
    private static final Step CUT_X = new Step(2, "Cut X pass", X, LINEAR);
    private static final Step CUT_Y = new Step(3, "Cut Y pass", Y, LINEAR);
    private static final Step PLUNGE_Z = new Step(4, "Plunge Z", Z, LINEAR);
    private static final Step ARC_POCKET = new Step(5, "Arc pocket", X, ARC_CW);

    // Workflows
    private static final List<Workflow> WORKFLOWS = List.of(
            new Workflow(1, "Simple X-Y Cut", List.of(RAPID_ORIGIN, CUT_X, CUT_Y)),
            new Workflow(2, "Plunge and Cut", List.of(RAPID_ORIGIN, PLUNGE_Z, CUT_X)),
            new Workflow(3, "Arc Pocket Routine", List.of(RAPID_ORIGIN, PLUNGE_Z, ARC_POCKET))
    );

    private SampleData() {}

    public static List<Configuration> getConfigurations() { return CONFIGURATIONS; }
    public static List<Workflow> getWorkflows() { return WORKFLOWS; }
}
