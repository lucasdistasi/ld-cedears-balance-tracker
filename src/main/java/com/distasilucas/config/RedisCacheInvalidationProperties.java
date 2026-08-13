package com.distasilucas.config;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

@ConfigMapping(prefix = "app.redis.cache-invalidation")
public interface RedisCacheInvalidationProperties {

    @WithDefault("false")
    boolean enabled();

    @WithDefault("cache-invalidation.v1")
    String channel();
}