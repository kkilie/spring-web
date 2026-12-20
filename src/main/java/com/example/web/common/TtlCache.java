package com.example.web.common;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * 아주 단순한 "유효시간 있는" 메모리 캐시.
 * 외부 API 호출 한도를 아끼기 위해, 같은 요청은 ttl 동안 저장된 결과를 재사용한다.
 */
public class TtlCache<K, V> {

    private record Entry<T>(T value, long expiresAt) {
    }

    private final Map<K, Entry<V>> store = new ConcurrentHashMap<>();
    private final long ttlMillis;

    public TtlCache(Duration ttl) {
        this.ttlMillis = ttl.toMillis();
    }

    public V get(K key, Function<K, V> loader) {
        long now = System.currentTimeMillis();
        Entry<V> e = store.get(key);
        if (e != null && e.expiresAt() > now) {
            return e.value();
        }
        V value = loader.apply(key); // 실패(예외)하면 캐시에 저장하지 않음
        store.put(key, new Entry<>(value, now + ttlMillis));
        return value;
    }
}
