package com.distasilucas.model;

/**
 * Represents a predefined time range for retrieving historical balances.
 *
 * <p>Each range defines:
 * <ul>
 *   <li><b>days</b>: how many days to subtract from the current date to determine the start of the range</li>
 *   <li><b>targetPoints</b>: the target (maximum) number of data points to return after downsampling</li>
 * </ul>
 *
 * <p>The system does NOT return one entry per day. Instead, it samples the data
 * uniformly across the range to limit the number of points returned for chart visualization.
 *
 * <p>Note:
 * The actual number of returned points is not guaranteed and depends on available data.
 *
 * <p>Example:
 * For ONE_YEAR (365, 20), the system will return approximately 20 evenly distributed points across the last 365 days.
 */
public enum DateRange {
    LAST_DAY(1, 2),
    THREE_DAYS(3, 3),
    ONE_WEEK(7, 7),
    ONE_MONTH(30, 10),
    THREE_MONTHS(90, 12),
    SIX_MONTHS(180, 15),
    ONE_YEAR(365, 20);

    public final long days;
    public final int targetPoints;

    DateRange(long days, int targetPoints) {
        this.days = days;
        this.targetPoints = targetPoints;
    }
}