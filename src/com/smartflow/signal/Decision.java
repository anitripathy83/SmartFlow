package com.smartflow.signal;

/** What a signal strategy wants the controller to do in the current time step. */
public enum Decision {
    /** keep the current green */
    HOLD,
    /** end the current green normally (yellow, then all-red, then other axis) */
    SWITCH,
    /** end the current green because an emergency vehicle is waiting on the red axis */
    EMERGENCY_SWITCH
}
