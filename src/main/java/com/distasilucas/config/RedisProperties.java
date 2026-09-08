package com.distasilucas.config;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

@ConfigMapping(prefix = "app.redis")
public interface RedisProperties {

    @WithDefault("false")
    boolean enabled();
}
