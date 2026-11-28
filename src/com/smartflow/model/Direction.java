package com.smartflow.model;

/**
 * The approach a vehicle arrives from. A vehicle "from NORTH" travels southwards.
 */
public enum Direction {
    NORTH("North", Axis.NORTH_SOUTH),
    SOUTH("South", Axis.NORTH_SOUTH),
    EAST("East", Axis.EAST_WEST),
    WEST("West", Axis.EAST_WEST);

    private final String label;
    private final Axis axis;

    Direction(String label, Axis axis) {
        this.label = label;
        this.axis = axis;
    }

    public String getLabel() {
        return label;
    }

    public Axis getAxis() {
        return axis;
    }

    @Override
    public String toString() {
        return label;
    }
}
