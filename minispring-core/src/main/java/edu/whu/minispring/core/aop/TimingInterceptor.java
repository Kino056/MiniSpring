package edu.whu.minispring.core.aop;

import java.util.Objects;
import java.util.function.LongSupplier;

/**
 * Inner interceptor that records timing around the target invocation.
 */
public final class TimingInterceptor implements MethodInterceptor {

    private final InvocationEventRecorder recorder;
    private final LongSupplier nanoTime;

    public TimingInterceptor(InvocationEventRecorder recorder) {
        this(recorder, System::nanoTime);
    }

    public TimingInterceptor(InvocationEventRecorder recorder, LongSupplier nanoTime) {
        this.recorder = Objects.requireNonNull(recorder, "recorder must not be null");
        this.nanoTime = Objects.requireNonNull(nanoTime, "nanoTime must not be null");
    }

    @Override
    public Object invoke(MethodInvocation invocation) throws Throwable {
        String methodName = invocation.method().getName();
        recorder.record(InvocationEvent.phase("timer-start", methodName));
        long start = nanoTime.getAsLong();
        try {
            return invocation.proceed();
        } finally {
            long elapsed = Math.max(0L, nanoTime.getAsLong() - start);
            recorder.record(InvocationEvent.timing("timer-end", methodName, elapsed));
        }
    }
}

