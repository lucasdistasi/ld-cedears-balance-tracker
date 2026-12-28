package com.distasilucas.resource.api;

import com.distasilucas.model.external.CedearTopGainerResponse;
import com.distasilucas.model.Currency;
import com.distasilucas.model.response.BalanceSummaryResponse;
import com.distasilucas.model.response.ErrorResponse;
import com.distasilucas.model.response.insights.CedearDetailsResponse;
import com.distasilucas.model.response.insights.CedearChangeResponse;
import com.distasilucas.model.response.insights.BrokerBalanceResponse;
import com.distasilucas.model.response.insights.BrokerPortfolioInsightsResponse;
import com.distasilucas.model.response.insights.CedearsInsightsResponse;
import com.distasilucas.model.response.insights.HistoricalBalanceResponse;
import com.distasilucas.model.response.insights.TopCedearsResponse;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.ExampleObject;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.hibernate.validator.constraints.UUID;

@Path("/v1/insights")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Insights Resource", description = "Endpoints for retrieving portfolio insights")
public interface InsightsResourceAPI {

    @Operation(summary = "Retrieve all cedears insights")
    @APIResponse(
            responseCode = "200",
            description = "Cedears insights retrieved successfully",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = CedearsInsightsResponse[].class),
                    examples = @ExampleObject(name = "Cedears insights",
                            value = """
                                    [
                                      {
                                        "ticker": "SPY",
                                        "quantity": 20,
                                        "percentage": {
                                          "ars": 65.5,
                                          "usd": 65.5
                                        },
                                        "balance": {
                                          "ars": "1500000",
                                          "usd": "1250"
                                        },
                                        "currentPrice": {
                                          "ars": "75000",
                                          "usd": "62.5"
                                        },
                                        "lastDayPercentageChange": {
                                          "ars": 1.25,
                                          "usd": 0.75
                                        },
                                        "ratio": 20,
                                        "historicalSummary": {
                                          "averageBuySellPrice": {
                                            "averageBuyPrice": {
                                              "ars": "45000",
                                              "usd": "30.5"
                                            },
                                            "averageSellPrice": {
                                              "ars": "48000",
                                              "usd": "32.5"
                                            }
                                          },
                                          "historicalPnl": {
                                            "ars": {
                                              "realizedNet": "3000",
                                              "realizedPct": "6.67",
                                              "unrealizedNet": "5000",
                                              "unrealizedPct": "11.11"
                                            },
                                            "usd": {
                                              "realizedNet": "2",
                                              "realizedPct": "6.56",
                                              "unrealizedNet": "3.73",
                                              "unrealizedPct": "12.23"
                                            }
                                          }
                                        }
                                      },
                                      {
                                        "ticker": "QQQ",
                                        "quantity": 5,
                                        "percentage": {
                                          "ars": 34.5,
                                          "usd": 34.5
                                        },
                                        "balance": {
                                          "ars": "790000",
                                          "usd": "658"
                                        },
                                        "currentPrice": {
                                          "ars": "158000",
                                          "usd": "131.6"
                                        },
                                        "lastDayPercentageChange": {
                                          "ars": 0.85,
                                          "usd": 0.40
                                        },
                                        "ratio": 20,
                                        "historicalSummary": {
                                          "averageBuySellPrice": {
                                            "averageBuyPrice": {
                                              "ars": "140000",
                                              "usd": "116.5"
                                            },
                                            "averageSellPrice": {
                                              "ars": "150000",
                                              "usd": "125"
                                            }
                                          },
                                          "historicalPnl": {
                                            "ars": {
                                              "realizedNet": "2500",
                                              "realizedPct": "4.20",
                                              "unrealizedNet": "40000",
                                              "unrealizedPct": "5.32"
                                            },
                                            "usd": {
                                              "realizedNet": "1.5",
                                              "realizedPct": "3.10",
                                              "unrealizedNet": "20",
                                              "unrealizedPct": "4.30"
                                            }
                                          }
                                        }
                                      }
                                    ]
                                    """
                    )
            )
    )
    @APIResponse(
            responseCode = "204",
            description = "No owned cedears found"
    )
    @APIResponse(
            responseCode = "500",
            description = "Unexpected error",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(implementation = ErrorResponse.class),
                    examples = @ExampleObject(
                            name = "Unexpected error",
                            value = """
                                    {
                                      "type": "about:blank",
                                      "title": "Unexpected error",
                                      "status": 500,
                                      "detail": "Unexpected error",
                                      "errors": ["Unknown error"],
                                      "instance": "http://localhost:8055/v1/insights/cedears"
                                    }
                                    """
                    )
            )
    )
    @GET
    @Path("/cedears")
    Response retrieveAllCedearsInsights();

    @Operation(summary = "Retrieve 24h changes for owned cedears")
    @Parameter(
            name = "currency",
            description = "Currency used to order the response by percentage change descending. Defaults to USD.",
            example = "USD"
    )
    @APIResponse(
            responseCode = "200",
            description = "Owned cedear changes retrieved successfully",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = CedearChangeResponse[].class),
                    examples = @ExampleObject(name = "Cedear changes",
                            value = """
                                    [
                                      {
                                        "id": "SPY",
                                        "percentageChange24h": {
                                          "ars": 1.25,
                                          "usd": 0.75
                                        },
                                        "currentPrice": {
                                          "ars": "50000",
                                          "usd": "33"
                                        }
                                      }
                                    ]
                                    """
                    )
            )
    )
    @APIResponse(responseCode = "204", description = "No owned cedears found")
    @APIResponse(responseCode = "500", description = "Unexpected error")
    @GET
    @Path("/cedears/change")
    Response retrieveCedearsChange(
            @QueryParam("currency") @DefaultValue("USD") Currency currency
    );

    @Operation(summary = "Retrieve balance summary with last day percentage and money change")
    @APIResponse(
            responseCode = "200",
            description = "Balance summary retrieved successfully",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = BalanceSummaryResponse.class),
                    examples = @ExampleObject(
                            name = "Balance summary",
                            value = """
                                    {
                                      "balance": {
                                        "ars": "2290000",
                                        "usd": "1908"
                                      },
                                      "netChange24h": {
                                        "ars": "-26735",
                                        "usd": "37.75"
                                      },
                                      "percentChange24h": {
                                        "ars": -1.15,
                                        "usd": 2.01
                                      }
                                    }
                                    """
                    )
            )
    )
    @APIResponse(
            responseCode = "404",
            description = "No prices found for owned cedears",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(implementation = ErrorResponse.class),
                    examples = @ExampleObject(
                            name = "Not found",
                            value = """
                                    {
                                      "type": "about:blank",
                                      "title": "Not Found",
                                      "status": 404,
                                      "errors": ["No prices found for provided tickers"],
                                      "instance": "http://localhost:8055/v1/insights/balance"
                                    }
                                    """
                    )
            )
    )
    @APIResponse(
            responseCode = "500",
            description = "Unexpected error",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(implementation = ErrorResponse.class),
                    examples = @ExampleObject(
                            name = "Unexpected error",
                            value = """
                                    {
                                      "type": "about:blank",
                                      "title": "Unexpected error",
                                      "status": 500,
                                      "detail": "Unexpected error",
                                      "errors": ["Unknown error"],
                                      "instance": "http://localhost:8055/v1/insights/balance"
                                    }
                                    """
                    )
            )
    )
    @GET
    @Path("/balance")
    Response retrieveBalanceSummary();

    @Operation(summary = "Retrieve top 24h ARS and USD gainer among owned cedears")
    @APIResponse(
            responseCode = "200",
            description = "Top 24h gainer retrieved successfully",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = CedearTopGainerResponse.class),
                    examples = @ExampleObject(
                            name = "Top 24h gainer",
                            value = """
                                    {
                                      "arsGainer": {
                                        "ticker": "SPY",
                                        "price": "50000",
                                        "percentageLastDayChange": 1.25,
                                        "netLastDayChange": "625"
                                      },
                                      "usdGainer": {
                                        "ticker": "AAPL",
                                        "price": "33",
                                        "percentageLastDayChange": 0.75,
                                        "netLastDayChange": "0.25"
                                      }
                                    }
                                    """
                    )
            )
    )
    @APIResponse(
            responseCode = "204",
            description = "No owned cedears found"
    )
    @APIResponse(
            responseCode = "500",
            description = "Unexpected error",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(implementation = ErrorResponse.class),
                    examples = @ExampleObject(
                            name = "Unexpected error",
                            value = """
                                    {
                                      "type": "about:blank",
                                      "title": "Unexpected error",
                                      "status": 500,
                                      "detail": "Unexpected error",
                                      "errors": ["Unknown error"],
                                      "instance": "http://localhost:8055/v1/insights/gainer"
                                    }
                                    """
                    )
            )
    )
    @GET
    @Path("/gainer")
    Response findTop24hGainer();

    @Operation(summary = "Retrieve top 10 cedears in ARS and USD")
    @APIResponse(
            responseCode = "200",
            description = "Top cedears retrieved successfully",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = TopCedearsResponse.class),
                    examples = @ExampleObject(
                            name = "Top cedears",
                            value = """
                                    {
                                      "ars": [
                                        {
                                          "ticker": "SPY",
                                          "balance": "1000000",
                                          "percentage": 65.5
                                        },
                                        {
                                          "ticker": "AAPL",
                                          "balance": "500000",
                                          "percentage": 32.75
                                        },
                                        {
                                          "ticker": "Others",
                                          "balance": "28500",
                                          "percentage": 1.75
                                        }
                                      ],
                                      "usd": [
                                        {
                                          "ticker": "SPY",
                                          "balance": "830",
                                          "percentage": 65.5
                                        },
                                        {
                                          "ticker": "AAPL",
                                          "balance": "415",
                                          "percentage": 32.75
                                        },
                                        {
                                          "ticker": "Others",
                                          "balance": "23.65",
                                          "percentage": 1.75
                                        }
                                      ]
                                    }
                                    """
                    )
            )
    )
    @APIResponse(
            responseCode = "204",
            description = "No owned cedears found"
    )
    @APIResponse(
            responseCode = "500",
            description = "Unexpected error",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(implementation = ErrorResponse.class),
                    examples = @ExampleObject(
                            name = "Unexpected error",
                            value = """
                                    {
                                      "type": "about:blank",
                                      "title": "Unexpected error",
                                      "status": 500,
                                      "detail": "Unexpected error",
                                      "errors": ["Unknown error"],
                                      "instance": "http://localhost:8055/v1/insights/top-cedears"
                                    }
                                    """
                    )
            )
    )
    @GET
    @Path("/top-cedears")
    Response retrieveTopCedears();

    @Operation(summary = "Retrieve detailed information for a specific cedear by ticker")
    @APIResponse(
            responseCode = "200",
            description = "Cedear details retrieved successfully",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = CedearDetailsResponse.class),
                    examples = @ExampleObject(
                            name = "Cedear details",
                            value = """
                                    {
                                      "cedearInfo": {
                                        "ticker": "SPY",
                                        "name": "SPDR S&P 500 ETF Trust",
                                        "ratio": 20,
                                        "price": {
                                          "ars": "50000",
                                          "usd": "33"
                                        },
                                        "lastDayChange": {
                                          "ars": 1.37,
                                          "usd": -2.76
                                        }
                                      },
                                      "balance": {
                                        "ars": "1000000",
                                        "usd": "660"
                                      },
                                      "brokers": [
                                        {
                                          "brokerId": "b1767d88-1f8f-4245-87fc-ac10cb2ffb6c",
                                          "name": "BALANZ",
                                          "quantity": 10,
                                          "balance": {
                                            "ars": "500000",
                                            "usd": "330"
                                          },
                                          "percentage": 50.0
                                        },
                                        {
                                          "brokerId": "b2767d88-1f8f-4245-87fc-ac10cb2ffb6c",
                                          "name": "IOL",
                                          "quantity": 10,
                                          "balance": {
                                            "ars": "500000",
                                            "usd": "330"
                                          },
                                          "percentage": 50.0
                                        }
                                      ]
                                    }
                                    """
                    )
            )
    )
    @APIResponse(
            responseCode = "404",
            description = "Cedear not found for the given ticker",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(implementation = ErrorResponse.class),
                    examples = @ExampleObject(
                            name = "Not found",
                            value = """
                                    {
                                      "type": "about:blank",
                                      "title": "Not Found",
                                      "status": 404,
                                      "errors": ["Cedear 'XYZ' not found"],
                                      "instance": "http://localhost:8055/v1/insights/cedears/XYZ"
                                    }
                                    """
                    )
            )
    )
    @APIResponse(
            responseCode = "500",
            description = "Unexpected error",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(implementation = ErrorResponse.class),
                    examples = @ExampleObject(
                            name = "Unexpected error",
                            value = """
                                    {
                                      "type": "about:blank",
                                      "title": "Unexpected error",
                                      "status": 500,
                                      "detail": "Unexpected error",
                                      "errors": ["Unknown error"],
                                      "instance": "http://localhost:8055/v1/insights/cedears/SPY"
                                    }
                                    """
                    )
            )
    )
    @GET
    @Path("/cedears/{ticker}")
    Response retrieveCedearDetails(@PathParam("ticker") String ticker);

    @Operation(summary = "Retrieve historical balances for chart visualization")
    @Parameter(
            name = "dateRange",
            description = "Time range for the historical balances. Allowed values: LAST_DAY, THREE_DAYS, ONE_WEEK, ONE_MONTH, THREE_MONTHS, SIX_MONTHS, ONE_YEAR. Default: ONE_WEEK."
    )
    @APIResponse(
            responseCode = "200",
            description = "Historical balances retrieved successfully",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = HistoricalBalanceResponse.class),
                    examples = @ExampleObject(
                            name = "Historical balances",
                            value = """
                                {
                                  "balances": [
                                    {
                                      "date": "2026-05-01",
                                      "balance": {
                                        "ars": "5000",
                                        "usd": "50"
                                      }
                                    },
                                    {
                                      "date": "2026-05-02",
                                      "balance": {
                                        "ars": "5115.4",
                                        "usd": "51.15"
                                      }
                                    },
                                    {
                                      "date": "2026-05-03",
                                      "balance": {
                                        "ars": "5230.75",
                                        "usd": "52.31"
                                      }
                                    }
                                  ],
                                  "change": {
                                    "arsChange": 4.62,
                                    "usdChange": 4.62
                                  },
                                  "priceDifference": {
                                    "arsDifference": "230.75",
                                    "usdDifference": "2.31"
                                  }
                                }
                                """
                    )
            )
    )
    @APIResponse(
            responseCode = "204",
            description = "No historical data found for the given date range"
    )
    @APIResponse(
            responseCode = "400",
            description = "Invalid dateRange value",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(implementation = ErrorResponse.class),
                    examples = @ExampleObject(
                            name = "Bad request",
                            value = """
                                {
                                  "type": "about:blank",
                                  "title": "Bad Request",
                                  "status": 400,
                                  "detail": "Invalid request parameter",
                                  "errors": ["Invalid value 'INVALID'. Allowed values: [LAST_DAY, THREE_DAYS, ONE_WEEK, ONE_MONTH, THREE_MONTHS, SIX_MONTHS, ONE_YEAR, ALL]"],
                                  "instance": "http://localhost:8055/v1/insights/balances/history"
                                }
                                """
                    )
            )
    )
    @APIResponse(
            responseCode = "500",
            description = "Unexpected error",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(implementation = ErrorResponse.class),
                    examples = @ExampleObject(
                            name = "Unexpected error",
                            value = """
                                {
                                  "type": "about:blank",
                                  "title": "Unexpected error",
                                  "status": 500,
                                  "detail": "Unexpected error",
                                  "errors": ["Unknown error"],
                                  "instance": "http://localhost:8055/v1/insights/balances/history"
                                }
                                """
                    )
            )
    )
    @GET
    @Path("/balances/history")
    Response retrieveHistoricalBalances(@QueryParam("dateRange") @DefaultValue("ONE_WEEK") String dateRange);

    @Operation(summary = "Retrieve balance distribution among all brokers in ARS and USD")
    @APIResponse(
            responseCode = "200",
            description = "Broker balance distribution retrieved successfully",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = BrokerBalanceResponse[].class),
                    examples = @ExampleObject(
                            name = "Broker balance distribution",
                            value = """
                                    [
                                      {
                                        "name": "BALANZ",
                                        "balance": {
                                          "ars": "1500000",
                                          "usd": "1250"
                                        },
                                        "percentage": {
                                          "ars": 62.5,
                                          "usd": 62.5
                                        }
                                      },
                                      {
                                        "name": "IOL",
                                        "balance": {
                                          "ars": "900000",
                                          "usd": "750"
                                        },
                                        "percentage": {
                                          "ars": 37.5,
                                          "usd": 37.5
                                        }
                                      }
                                    ]
                                    """
                    )
            )
    )
    @APIResponse(
            responseCode = "204",
            description = "No owned cedears found"
    )
    @APIResponse(
            responseCode = "500",
            description = "Unexpected error",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(implementation = ErrorResponse.class),
                    examples = @ExampleObject(
                            name = "Unexpected error",
                            value = """
                                    {
                                      "type": "about:blank",
                                      "title": "Unexpected error",
                                      "status": 500,
                                      "detail": "Unexpected error",
                                      "errors": ["Unknown error"],
                                      "instance": "http://localhost:8055/v1/insights/brokers"
                                    }
                                    """
                    )
            )
    )
    @GET
    @Path("/brokers")
    Response retrieveBrokerBalanceDistribution();

    @Operation(summary = "Retrieve balance and cedear allocation for a broker")
    @APIResponse(
            responseCode = "200",
            description = "Broker portfolio insights retrieved successfully",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = BrokerPortfolioInsightsResponse.class),
                    examples = @ExampleObject(
                            name = "Broker portfolio insights",
                            value = """
                                    {
                                      "broker": {
                                        "id": "d290f1ee-6c54-4b01-90e6-d701748f0851",
                                        "name": "Balanz"
                                      },
                                      "balance": {
                                        "ars": "2290000",
                                        "usd": "1908"
                                      },
                                      "cedears": [
                                        {
                                          "ticker": "SPY",
                                          "quantity": 20,
                                          "balance": {
                                            "ars": "1500000",
                                            "usd": "1250"
                                          },
                                          "percentageAllocation": {
                                            "ars": 65.5,
                                            "usd": 65.51
                                          }
                                        },
                                        {
                                          "ticker": "QQQ",
                                          "quantity": 5,
                                          "balance": {
                                            "ars": "790000",
                                            "usd": "658"
                                          },
                                          "percentageAllocation": {
                                            "ars": 34.5,
                                            "usd": 34.49
                                          }
                                        }
                                      ]
                                    }
                                    """
                    )
            )
    )
    @APIResponse(responseCode = "204", description = "Broker exists but has no cedears")
    @APIResponse(
            responseCode = "400",
            description = "Invalid broker ID",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(implementation = ErrorResponse.class),
                    examples = @ExampleObject(
                            name = "Invalid broker ID",
                            value = """
                                    {
                                      "type": "about:blank",
                                      "title": "Bad Request",
                                      "status": 400,
                                      "detail": "Validation failed for request body, request parameters or path variables",
                                      "errors": ["id must be a valid UUID"],
                                      "instance": "http://localhost:8055/v1/insights/brokers/invalid-id"
                                    }
                                    """
                    )
            )
    )
    @APIResponse(
            responseCode = "404",
            description = "Broker not found",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(implementation = ErrorResponse.class),
                    examples = @ExampleObject(
                            name = "Broker not found",
                            value = """
                                    {
                                      "type": "about:blank",
                                      "title": "Not Found",
                                      "status": 404,
                                      "errors": ["Broker with id 'd290f1ee-6c54-4b01-90e6-d701748f0851' not found"],
                                      "instance": "http://localhost:8055/v1/insights/brokers/d290f1ee-6c54-4b01-90e6-d701748f0851"
                                    }
                                    """
                    )
            )
    )
    @APIResponse(responseCode = "500", description = "Unexpected error")
    @GET
    @Path("/brokers/{brokerId}")
    Response retrieveBrokerPortfolioInsights(
            @PathParam("brokerId")
            @UUID(message = "id must be a valid UUID")
            @Parameter(
                    description = "UUID of the broker to retrieve insights for",
                    example = "d290f1ee-6c54-4b01-90e6-d701748f0851",
                    required = true
            )
            String brokerId
    );
}
