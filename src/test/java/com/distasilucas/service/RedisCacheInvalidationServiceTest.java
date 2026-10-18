package com.distasilucas.service;

import com.distasilucas.config.RedisProperties;
import com.distasilucas.constants.CacheEventConstants;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.keys.KeyCommands;
import io.quarkus.redis.datasource.keys.KeyScanArgs;
import io.quarkus.redis.datasource.keys.KeyScanCursor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RedisCacheInvalidationServiceTest {

    @Mock
    private RedisDataSource redisDataSourceMock;

    @Mock
    private RedisProperties propertiesMock;

    @Mock
    private KeyCommands<String> keyCommandsMock;

    @Mock
    @SuppressWarnings("rawtypes")
    private KeyScanCursor cursorMock;

    private RedisCacheInvalidationService service;

    @BeforeEach
    void setUp() {
        lenient().when(propertiesMock.enabled()).thenReturn(true);
        lenient().when(redisDataSourceMock.key()).thenReturn(keyCommandsMock);
        lenient().when(keyCommandsMock.scan(any(KeyScanArgs.class))).thenReturn(cursorMock);

        service = new RedisCacheInvalidationService(redisDataSourceMock, propertiesMock);
        service.init();
    }

    @Test
    void shouldScanAndDeleteSpringPrefixedKeysOnCedearBought() {
        stubScanBatches(List.of(orderedSetOf("CEDEARS_TOP_CACHE::USD"), Set.of()));

        service.invalidate(CacheEventConstants.CEDEAR_BOUGHT_EVENT);

        assertScanPatternsRequested(
                "TOTAL_BALANCES_CACHE::*",
                "PORTFOLIO_ALLOCATION_CACHE::*",
                "TOP_ASSETS_CACHE::*",
                "CEDEARS_BALANCE_SUMMARY_CACHE::*",
                "CEDEARS_TOP_CACHE::*"
        );
        verify(keyCommandsMock).del("CEDEARS_TOP_CACHE::USD");
        verify(keyCommandsMock, never()).del("DATES_BALANCES_CACHE");
    }

    @Test
    void shouldScanAndDeleteSpringPrefixedKeysOnCedearSold() {
        stubScanBatches(List.of(Set.of()));

        service.invalidate(CacheEventConstants.CEDEAR_SOLD_EVENT);

        assertScanPatternsRequested(
                "TOTAL_BALANCES_CACHE::*",
                "PORTFOLIO_ALLOCATION_CACHE::*",
                "TOP_ASSETS_CACHE::*",
                "CEDEARS_BALANCE_SUMMARY_CACHE::*",
                "CEDEARS_TOP_CACHE::*"
        );
        verify(keyCommandsMock, never()).del("DATES_BALANCES_CACHE");
    }

    @Test
    void shouldScanAndDeleteSpringPrefixedKeysOnDailyBalanceUpdated() {
        stubScanBatches(List.of(Set.of()));

        service.invalidate(CacheEventConstants.DAILY_BALANCE_UPDATED_EVENT);

        assertScanPatternsRequested(
                "DATES_BALANCES_CACHE::*",
                "TOTAL_BALANCES_CACHE::*",
                "PORTFOLIO_ALLOCATION_CACHE::*",
                "TOP_ASSETS_CACHE::*",
                "CEDEARS_BALANCE_SUMMARY_CACHE::*",
                "CEDEARS_TOP_CACHE::*"
        );
    }

    @Test
    void shouldNotCallDelWhenScanReturnsEmpty() {
        stubScanBatches(List.of(Set.of()));

        service.invalidate(CacheEventConstants.CEDEAR_BOUGHT_EVENT);

        verify(keyCommandsMock, never()).del(any(String[].class));
    }

    @Test
    void shouldDoNothingOnUnknownEvent() {
        service.invalidate("UNKNOWN_EVENT");

        verify(keyCommandsMock, never()).scan(any(KeyScanArgs.class));
        verify(keyCommandsMock, never()).del(any(String[].class));
    }

    @Test
    void shouldDoNothingOnBlankEvent() {
        service.invalidate("   ");

        verify(keyCommandsMock, never()).scan(any(KeyScanArgs.class));
        verify(keyCommandsMock, never()).del(any(String[].class));
    }

    @Test
    void shouldDoNothingOnNullEvent() {
        service.invalidate(null);

        verify(keyCommandsMock, never()).scan(any(KeyScanArgs.class));
        verify(keyCommandsMock, never()).del(any(String[].class));
    }

    @Test
    void shouldDoNothingWhenDisabled() {
        when(propertiesMock.enabled()).thenReturn(false);

        service.invalidate(CacheEventConstants.CEDEAR_BOUGHT_EVENT);

        verify(keyCommandsMock, never()).scan(any(KeyScanArgs.class));
        verify(keyCommandsMock, never()).del(any(String[].class));
    }

    @Test
    void shouldInitializeWithoutRedisWhenDisabled() {
        when(propertiesMock.enabled()).thenReturn(false);
        var disabledService = new RedisCacheInvalidationService(redisDataSourceMock, propertiesMock);

        disabledService.init();

        verify(redisDataSourceMock, never()).key();
    }

    @Test
    void shouldNotFailWhenScanThrows() {
        when(cursorMock.hasNext()).thenReturn(true);
        when(cursorMock.next()).thenThrow(new RuntimeException("scan failed"));

        assertDoesNotThrow(() -> service.invalidate(CacheEventConstants.CEDEAR_BOUGHT_EVENT));
    }

    @Test
    void shouldIterateCursorUntilExhausted() {
        when(cursorMock.hasNext()).thenReturn(true, true, true, false);
        when(cursorMock.next()).thenReturn(
                orderedSetOf("PORTFOLIO_ALLOCATION_CACHE::k1"),
                orderedSetOf("PORTFOLIO_ALLOCATION_CACHE::k2"),
                Set.of(),
                Set.of(),
                Set.of()
        );

        service.invalidate(CacheEventConstants.CEDEAR_BOUGHT_EVENT);

        verify(keyCommandsMock).del(eq("PORTFOLIO_ALLOCATION_CACHE::k1"), eq("PORTFOLIO_ALLOCATION_CACHE::k2"));
    }

    private void assertScanPatternsRequested(String... expectedPatterns) {
        ArgumentCaptor<KeyScanArgs> captor = ArgumentCaptor.forClass(KeyScanArgs.class);

        verify(keyCommandsMock, times(expectedPatterns.length)).scan(captor.capture());

        List<KeyScanArgs> actual = captor.getAllValues();
        List<String> actualPatterns = actual.stream()
                .map(KeyScanArgs::toArgs)
                .flatMap(List::stream)
                .filter(s -> s.contains("::*"))
                .toList();

        for (String expected : expectedPatterns) {
            if (!actualPatterns.contains(expected)) {
                throw new AssertionError("Expected scan with match=[" + expected
                        + "] to be issued, but actual patterns were: " + actualPatterns);
            }
        }
    }

    private static Set<String> orderedSetOf(String... values) {
        var set = new java.util.LinkedHashSet<String>();
        java.util.Collections.addAll(set, values);
        return set;
    }

    @SuppressWarnings({"rawtypes"})
    private void stubScanBatches(List<Set> batches) {
        var booleans = batches.stream().map(b -> !b.isEmpty()).toList();
        var size = Math.max(booleans.size(), 1);
        var hasNext = new Boolean[size];

        for (var i = 0; i < booleans.size(); i++) {
            hasNext[i] = booleans.get(i);
        }

        if (hasNext[0] == null) {
            hasNext[0] = Boolean.FALSE;
        }

        var rest = new Boolean[hasNext.length - 1];
        System.arraycopy(hasNext, 1, rest, 0, rest.length);

        lenient().when(cursorMock.hasNext()).thenReturn(hasNext[0], rest);

        var allBatches = new ArrayList<>(batches);
        allBatches.add(Set.of());
        lenient().when(cursorMock.next()).thenAnswer(_ -> allBatches.removeFirst());
    }
}
