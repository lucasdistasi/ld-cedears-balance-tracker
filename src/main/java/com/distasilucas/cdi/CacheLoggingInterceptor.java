package com.distasilucas.cdi;

import jakarta.annotation.Priority;
import jakarta.interceptor.AroundInvoke;
import jakarta.interceptor.Interceptor;
import jakarta.interceptor.InvocationContext;
import lombok.extern.slf4j.Slf4j;

/**
 * Logs the successful completion of cache eviction methods annotated with
 * {@link LoggedCacheEvict}.
 *
 * <p>This class is discovered and applied by CDI as an interceptor; it is not
 * intended to be injected or invoked directly. The intercepted method runs
 * first, so the completion message is written only after the method and its
 * cache eviction interceptors complete successfully. Exceptions from the
 * intercepted invocation are propagated unchanged and do not produce a
 * completion message.</p>
 *
 * <p>The interceptor is enabled application-wide through its priority, which
 * allows it to observe the cache eviction methods without requiring an
 * explicit interceptor declaration.</p>
 *
 * @see LoggedCacheEvict
 */
@Slf4j
@Interceptor
@LoggedCacheEvict
@Priority(Interceptor.Priority.APPLICATION + 10)
public class CacheLoggingInterceptor {

    /**
     * Proceeds with the intercepted invocation and logs its successful completion.
     *
     * @param context the intercepted CDI invocation
     * @return the result returned by the intercepted method
     * @throws Exception if the intercepted method or another interceptor
     *                   throws an exception
     */
    @AroundInvoke
    public Object logCacheEviction(InvocationContext context) throws Exception {
        Object result = context.proceed();
        log.debug("Cache eviction completed for {}", context.getMethod().toGenericString());
        return result;
    }
}
