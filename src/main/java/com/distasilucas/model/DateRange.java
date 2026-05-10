package com.distasilucas.model;

/**
 * Represents a predefined time range for retrieving historical balances.
 *
 * <p>Each range defines:
 * <ul>
 *   <li><b>days</b>: how many days to subtract from the current date to determine the start of the range.
 *       {@code null} for {@link #ALL}, which derives the range from the earliest and latest stored entries.</li>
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
 * For ALL (null, 20), the system will return approximately 20 evenly distributed points across all stored history.
 */
public enum DateRange {
    LAST_DAY(1L, 2),
    THREE_DAYS(3L, 3),
    ONE_WEEK(7L, 7),
    ONE_MONTH(30L, 10),
    THREE_MONTHS(90L, 12),
    SIX_MONTHS(180L, 15),
    ONE_YEAR(365L, 20),

    /**
     * Spans from the earliest stored balance to the most recent one, returning up to 20 evenly spaced points.
     */
    ALL(null, 20);

    /**
     * Number of days to look back from today. {@code null} for {@link #ALL}.
     */
    public final Long days;
    public final int targetPoints;

    DateRange(Long days, int targetPoints) {
        this.days = days;
        this.targetPoints = targetPoints;
    }
}