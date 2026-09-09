package com.distasilucas.cdi;

import jakarta.annotation.Priority;
import jakarta.interceptor.AroundInvoke;
import jakarta.interceptor.Interceptor;
import jakarta.interceptor.InvocationContext;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Interceptor
@LoggedCacheEvict
@Priority(Interceptor.Priority.APPLICATION + 10)
public class CacheLoggingInterceptor {

    @AroundInvoke
    public Object logCacheEviction(InvocationContext context) throws Exception {
        Object result = context.proceed();
        log.debug("Cache eviction completed for {}", context.getMethod().toGenericString());
        return result;
    }
}
