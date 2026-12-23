package com.distasilucas.serialization;

import com.distasilucas.model.external.AveragePriceResponse;
import com.distasilucas.model.external.CedearSummaryResponse;
import com.distasilucas.model.external.Price;
import com.distasilucas.model.external.PnlByCurrency;
import com.distasilucas.model.response.insights.Balance;
import com.distasilucas.model.response.insights.CurrentPrice;
import com.distasilucas.model.response.insights.HistoricalAveragePrice;
import com.distasilucas.model.response.insights.HistoricalBalanceResponse;
import com.distasilucas.model.response.insights.HistoricalPnlByCurrency;
import com.distasilucas.model.response.insights.NetChange;
import com.distasilucas.model.response.insights.TopCedearResponse;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NormalizedBigDecimalSerializationTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void shouldSerializeMoneyFieldsAsNormalizedJsonStringsWhenSerializingDtosDirectly() {
        var balance = new Balance(new BigDecimal("1.00"), new BigDecimal("1E-8"));
        var netChange = new NetChange(new BigDecimal("1000.000"), new BigDecimal("-0.000"));
        var currentPrice = new CurrentPrice(new BigDecimal("62.500"), new BigDecimal("0.0000001000"));
        var averagePrice = new HistoricalAveragePrice(new BigDecimal("1500.000"), new BigDecimal("30.50"));
        var topCedear = new TopCedearResponse("SPY", new BigDecimal("1000000.00"), 65.5);
        var priceDifference = new HistoricalBalanceResponse.PriceDifference(
                new BigDecimal("230.7500"),
                new BigDecimal("0.00")
        );
        var pnl = new HistoricalPnlByCurrency(
                new BigDecimal("3000.00"),
                "6.67",
                new BigDecimal("5000.000"),
                "11.11"
        );
        var gainer = new CedearSummaryResponse(
                "SPY",
                new BigDecimal("50000.00"),
                new BigDecimal("1.25"),
                new BigDecimal("625.00")
        );

        assertStringField(balance, "ars", "1");
        assertStringField(balance, "usd", "0.00000001");
        assertStringField(netChange, "ars", "1000");
        assertStringField(netChange, "usd", "0");
        assertStringField(currentPrice, "ars", "62.5");
        assertStringField(currentPrice, "usd", "0.0000001");
        assertStringField(averagePrice, "ars", "1500");
        assertStringField(averagePrice, "usd", "30.5");
        assertStringField(topCedear, "balance", "1000000");
        assertStringField(priceDifference, "arsDifference", "230.75");
        assertStringField(priceDifference, "usdDifference", "0");
        assertStringField(pnl, "realizedNet", "3000");
        assertStringField(pnl, "unrealizedNet", "5000");
        assertStringField(gainer, "price", "50000");
        assertStringField(gainer, "netLastDayChange", "625");
    }

    @Test
    void shouldPreserveNullMoneyFieldsAsJsonNull() {
        var json = objectMapper.writeValueAsString(new CurrentPrice(null, null));
        var node = objectMapper.readTree(json);

        assertTrue(node.get("ars").isNull());
        assertTrue(node.get("usd").isNull());
    }

    @Test
    void shouldDeserializeUpstreamDecimalStringsDirectlyAsBigDecimal() {
        var expectedPriceJson = """
                {
                  "ars": "1000.00",
                  "usd": "0.00000001"
                }
                """;
        var expectedAveragePriceJson = """
                {
                  "ars": "1500.00",
                  "usd": "30.500"
                }
                """;
        var expectedPnlJson = """
                {
                  "realizedNet": "100.25",
                  "realizedPct": "2.5",
                  "unrealizedNet": "0.00000001",
                  "unrealizedPct": "0.1"
                }
                """;

        var price = objectMapper.readValue(expectedPriceJson, Price.class);
        var averagePrice = objectMapper.readValue(expectedAveragePriceJson, AveragePriceResponse.class);
        var pnl = objectMapper.readValue(expectedPnlJson, PnlByCurrency.class);

        assertEquals(new BigDecimal("1000.00"), price.ars());
        assertEquals(new BigDecimal("0.00000001"), price.usd());
        assertEquals(new BigDecimal("1500.00"), averagePrice.ars());
        assertEquals(new BigDecimal("30.500"), averagePrice.usd());
        assertEquals(new BigDecimal("100.25"), pnl.realizedNet());
        assertEquals(new BigDecimal("0.00000001"), pnl.unrealizedNet());
    }

    private void assertStringField(Object dto, String fieldName, String expected) {
        JsonNode node = objectMapper.readTree(objectMapper.writeValueAsString(dto)).get(fieldName);

        assertTrue(node.isString(), () -> fieldName + " should be a JSON string");
        assertEquals(expected, node.stringValue());
    }
}
