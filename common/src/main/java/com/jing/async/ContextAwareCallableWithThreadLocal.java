package com.jing.async;
import com.jing.util.ThreadLocalUtil;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import java.util.Map;
import java.util.concurrent.Callable;

/**
 * 子线程调用其他模块服务，不能获取用户上下文，导致调用失败，配置带有上下文的异步处理
 * @param <T>
 */
public class ContextAwareCallableWithThreadLocal<T> implements Callable<T> {
    private final Callable<T> task;
    private final RequestAttributes requestAttributes;
    private final Map<String, Object> threadLocalMap;

    public ContextAwareCallableWithThreadLocal(Callable<T> task) {
        this.task = task;
        this.requestAttributes = RequestContextHolder.getRequestAttributes();
        this.threadLocalMap = ThreadLocalUtil.get();
    }

    @Override
    public T call() throws Exception {
        try {
            // 设置上下文
            RequestContextHolder.setRequestAttributes(requestAttributes);
            ThreadLocalUtil.set(threadLocalMap);
            return task.call();
        } finally {
            // 清理
            RequestContextHolder.resetRequestAttributes();
            ThreadLocalUtil.remove();
        }
    }
}
