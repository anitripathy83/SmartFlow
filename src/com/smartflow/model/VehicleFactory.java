package com.smartflow.model;

/**
 * Factory that decides which concrete {@link Vehicle} subclass to create.
 * The caller only works with the abstract type - an example of polymorphism.
 */
public final class VehicleFactory {

    /** Share of non-emergency traffic that is cars, buses and trucks. */
    private static final double CAR_SHARE = 0.74;
    private static final double BUS_SHARE = 0.12;

    private VehicleFactory() {
        // utility class - no instances
    }

    /**
     * @param randomValue          uniform random number in [0,1)
     * @param ambulanceProbability chance that the new vehicle is an ambulance
     */
    public static Vehicle create(double randomValue, double ambulanceProbability,
                                 Direction direction, double time) {
        if (randomValue < ambulanceProbability) {
            return new Ambulance(direction, time);
        }
        // rescale the remaining range back to [0,1)
        double r = (randomValue - ambulanceProbability) / (1.0 - ambulanceProbability);
        if (r < CAR_SHARE) {
            return new Car(direction, time);
        } else if (r < CAR_SHARE + BUS_SHARE) {
            return new Bus(direction, time);
        } else {
            return new Truck(direction, time);
        }
    }
}
