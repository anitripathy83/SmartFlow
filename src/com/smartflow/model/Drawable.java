package com.smartflow.model;

import java.awt.Graphics2D;

/**
 * Anything that can paint itself on the intersection view.
 * <p>
 * Implementations draw in <b>local coordinates</b>: the object faces the +x
 * direction, its front is at x = 0 and it is centred on y = 0. The caller
 * translates and rotates the graphics context beforehand.
 */
public interface Drawable {

    /**
     * @param g     graphics context already positioned at the object's front
     * @param frame animation frame counter (used for blinking lights etc.)
     */
    void draw(Graphics2D g, long frame);
}
