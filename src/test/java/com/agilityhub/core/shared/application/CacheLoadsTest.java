package com.agilityhub.core.shared.application;

import com.github.benmanes.caffeine.cache.Caffeine;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

/** E5-T06 round 2: the lock-free loads keep Caffeine's rule that an invalidation during a load wins over the load. */
class CacheLoadsTest {
    final CacheLoads<String, String> cache = CacheLoads.of(Caffeine.newBuilder().maximumSize(10).build());
    final AtomicInteger loads = new AtomicInteger();

    @Test void loadsOnceAndServesTheCachedValue() {
        assertThat(cache.get("a", key -> key + loads.incrementAndGet())).isEqualTo("a1");
        assertThat(cache.get("a", key -> key + loads.incrementAndGet())).isEqualTo("a1");
        assertThat(cache.getIfPresent("a")).isEqualTo("a1");
        assertThat(loads).hasValue(1);
    }
    @Test void concurrentReadersShareOneWeekLoadAndInvalidationCanStartANewOne() throws Exception {
        var entered = new java.util.concurrent.CountDownLatch(1);
        var release = new java.util.concurrent.CountDownLatch(1);
        var joining = new java.util.concurrent.CountDownLatch(12);
        try (var executor = java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor()) {
            var leader = executor.submit(() -> cache.getShared("club:week", k -> {
                loads.incrementAndGet();
                entered.countDown();
                try { release.await(); } catch (InterruptedException e) { throw new IllegalStateException(e); }
                return "week";
            }));
            try {
                assertThat(entered.await(5, java.util.concurrent.TimeUnit.SECONDS)).isTrue();
                var results = new java.util.ArrayList<java.util.concurrent.Future<String>>();
                for (int i = 0; i < 12; i++) {
                    results.add(executor.submit(() -> {
                        joining.countDown();
                        return cache.getShared("club:week", k -> { loads.incrementAndGet(); return "week"; });
                    }));
                }
                assertThat(joining.await(5, java.util.concurrent.TimeUnit.SECONDS)).isTrue();
                release.countDown();
                assertThat(leader.get()).isEqualTo("week");
                for (var result : results) { assertThat(result.get()).isEqualTo("week"); }
                assertThat(loads).hasValue(1);
            } finally { release.countDown(); }
        }
        cache.invalidate("club:week");
        assertThatThrownBy(() -> cache.getShared("club:week", k -> { throw new IllegalStateException("retry"); }))
                .isInstanceOf(IllegalStateException.class);
        assertThat(cache.getShared("club:week", k -> {
            cache.invalidate(k);
            assertThat(cache.getShared(k, fresh -> "fresh")).isEqualTo("fresh");
            return "old";
        })).isEqualTo("old");
        assertThat(cache.getIfPresent("club:week")).isNotEqualTo("old");
        assertThat(cache.getShared("club:week", k -> "fresh")).isEqualTo("fresh");
    }
    @Test void aNullLoadIsReturnedAndNotCached() {
        assertThat(cache.get("a", key -> null)).isNull();
        assertThat(cache.getIfPresent("a")).isNull();
    }
    @Test void aKeyInvalidationDuringTheLoadDropsTheLoadedValue() {
        assertThat(cache.get("a", key -> { cache.invalidate("a"); return "stale"; })).isEqualTo("stale");
        assertThat(cache.getIfPresent("a")).isNull();
        assertThat(cache.get("a", key -> "fresh")).isEqualTo("fresh");
        assertThat(cache.getIfPresent("a")).isEqualTo("fresh");
    }
    @Test void anInvalidateAllOrAPredicateInvalidationDuringTheLoadDropsTheLoadedValue() {
        cache.get("a", key -> { cache.invalidateAll(); return "stale"; });
        assertThat(cache.getIfPresent("a")).isNull();
        cache.get("club-a:1", key -> { cache.invalidateIf(k -> k.startsWith("club-a:")); return "stale"; });
        assertThat(cache.getIfPresent("club-a:1")).isNull();
    }
    @Test void anInvalidationOfAnotherKeyDuringTheLoadAlsoDropsIt() {
        // One generation per cache: conservative, the next caller simply loads again.
        cache.get("a", key -> { cache.invalidate("b"); return "value"; });
        assertThat(cache.getIfPresent("a")).isNull();
    }
    @Test void anOverlappingOlderLoadNeverLeavesItsValueBehind() {
        // A newer load (started after the invalidation) stores its value; the older one then overwrites it and, having
        // seen the invalidation, removes its own value: the cache is left empty (a miss), never with the older value.
        assertThat(cache.get("a", key -> { cache.invalidate("a"); assertThat(cache.get("a", inner -> "newer")).isEqualTo("newer"); return "older"; }))
                .isEqualTo("older");
        assertThat(cache.getIfPresent("a")).isNull();
    }
    @Test void invalidationsOutsideALoadRemoveTheValues() {
        cache.get("a", key -> "1"); cache.get("b", key -> "2"); cache.get("c", key -> "3");
        cache.invalidate("a"); assertThat(cache.getIfPresent("a")).isNull(); assertThat(cache.getIfPresent("b")).isEqualTo("2");
        cache.invalidateIf(k -> k.equals("b")); assertThat(cache.getIfPresent("b")).isNull(); assertThat(cache.getIfPresent("c")).isEqualTo("3");
        cache.invalidateAll(); assertThat(cache.getIfPresent("c")).isNull();
    }
}
