package edu.whu.minispring.core.aop;

import java.util.Objects;

/**
 * Outer interceptor that records entry and exit around the remaining chain.
 */
public final class LoggingInterceptor implements MethodInterceptor {

    private final InvocationEventRecorder recorder;

    public LoggingInterceptor(InvocationEventRecorder recorder) {
        this.recorder = Objects.requireNonNull(recorder, "recorder must not be null");
    }

    @Override
    public Object invoke(MethodInvocation invocation) throws Throwable {
        String methodName = invocation.method().getName();
        recorder.record(InvocationEvent.phase("log-enter", methodName));
        try {
            return invocation.proceed();
        } finally {
            recorder.record(InvocationEvent.phase("log-exit", methodName));
        }
    }
}

