package com.jing.async;

import com.jing.util.ThreadLocalUtil;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

public class AsyncRequestContextExecutor {

    /**
     * 执行带有 RequestAttributes 和 ThreadLocalUtil 的异步任务
     */
    public static <T> CompletableFuture<T> runAsync(Callable<T> task, Executor executor) {
        RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        Object threadLocalValue = ThreadLocalUtil.get();

        return CompletableFuture.supplyAsync(() -> {
            try {
                if (requestAttributes != null) {
                    RequestContextHolder.setRequestAttributes(requestAttributes);
                }
                if (threadLocalValue != null) {
                    ThreadLocalUtil.set(threadLocalValue);
                }
                return task.call();
            } catch (Exception e) {
                throw new RuntimeException(e);
            } finally {
                RequestContextHolder.resetRequestAttributes();
                ThreadLocalUtil.remove(); // 避免内存泄漏
            }
        }, executor);
    }
}
