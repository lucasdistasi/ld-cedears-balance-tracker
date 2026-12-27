package com.distasilucas.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class Constants {

    public static final String CEDEAR_NOT_FOUND = "Cedear '%s' not found";
    public static final String BROKER_NOT_FOUND = "Broker with id '%s' not found";
    public static final String NO_CEDEAR_HOLDINGS = "No holdings for '%s' were found";
    public static final String TRANSACTION_SERVICE_HISTORICAL_SUMMARIES_ERROR_MESSAGE = "Unable to retrieve historical CEDEAR summaries";

    public static final String FIND_BROKER_BY_ID_CACHE = "find-broker-by-id-cache";
    public static final String FIND_BROKER_MANAGEMENT_BY_ID_CACHE = "find-broker-management-by-id-cache";
    public static final String FIND_ALL_BROKERS_CACHE = "find-all-brokers-cache";

    public static final String CEDEAR_CLIENT_TICKER_CACHE = "cedear-client-ticker-cache";
    public static final String DOLLAR_CCL_CACHE = "dollar-ccl-cache";

    public static final String INSIGHTS_ALL_CEDEARS_CACHE = "insights-all-cedears-cache";
    public static final String INSIGHTS_BALANCE_SUMMARY_CACHE = "insights-balance-summary-cache";
    public static final String INSIGHTS_TOP_GAINER_CACHE = "insights-top-gainer-cache";
    public static final String INSIGHTS_TOP_CEDEARS_CACHE = "insights-top-cedears-cache";
    public static final String INSIGHTS_CEDEAR_DETAILS_CACHE = "insights-cedear-details-cache";
    public static final String INSIGHTS_HISTORICAL_BALANCE_CACHE = "insights-historical-balance-cache";
    public static final String INSIGHTS_BROKERS_CACHE = "insights-brokers-cache";
    public static final String INSIGHTS_BROKER_PORTFOLIO_CACHE = "insights-broker-portfolio-cache";
    public static final String INSIGHTS_CEDEARS_CHANGE_CACHE = "insights-cedears-change-cache";

    public static final String CONSTRAINT_VIOLATION_DETAIL = "Validation failed for request body, request parameters or path variables";

    public static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";
    public static final String HEADER_PREFIX = "Header ";
    public static final String IDEMPOTENCY_KEY_REQUIRED = "Required request header '" + IDEMPOTENCY_KEY_HEADER + "' is not present";
    public static final String IDEMPOTENCY_KEY_INVALID = HEADER_PREFIX + IDEMPOTENCY_KEY_HEADER + " is invalid";
    public static final String IDEMPOTENCY_KEY_NOT_BLANK = HEADER_PREFIX + IDEMPOTENCY_KEY_HEADER + " cannot be null or blank";
    public static final int IDEMPOTENCY_KEY_MAX_LENGTH = 255;
    public static final String IDEMPOTENCY_KEY_SIZE = HEADER_PREFIX + IDEMPOTENCY_KEY_HEADER + " must be at most {max} characters";
    public static final String IDEMPOTENCY_KEY_CONFLICT = HEADER_PREFIX + IDEMPOTENCY_KEY_HEADER + " was already used for a different transaction";
    public static final String IDEMPOTENCY_KEY_IN_PROGRESS = HEADER_PREFIX + IDEMPOTENCY_KEY_HEADER + " is already being processed";

    public static final String DEFAULT_PROBLEM_TYPE = "about:blank";
    public static final String PROBLEM_DETAILS_MEDIA_TYPE = "application/problem+json";
}
