package com.smartflow.model;

/**
 * The two movement axes of a four-way intersection.
 * Directions on the same axis get green at the same time.
 */
public enum Axis {
    NORTH_SOUTH("North-South"),
    EAST_WEST("East-West");

    private final String label;

    Axis(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** @return the conflicting axis */
    public Axis other() {
        return this == NORTH_SOUTH ? EAST_WEST : NORTH_SOUTH;
    }

    @Override
    public String toString() {
        return label;
    }
}
