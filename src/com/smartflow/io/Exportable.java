package com.smartflow.io;

/** Objects that can be written as one row of a CSV report. */
public interface Exportable {

    /** @return column names, in the same order as {@link #toCsvRow()} */
    String[] getCsvHeader();

    /** @return the values of this object as text */
    String[] toCsvRow();
}
