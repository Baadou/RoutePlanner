package fr.u_paris.gla.tuktuk.utils;

import java.time.Duration;
import java.util.Objects;
import java.util.function.Consumer;

/** A Consumer that waits until its value has stopped changing. */
public final class DebouncedConsumer<T> implements Consumer<T> {
    private final SingleThread thread = new SingleThread();
    private final Consumer<T> onChange;
    private final Duration duration;
    private T lastValue = null;

    /**
     * @param duration the duration to wait for
     * @param onChange the callback to call
     */
    public DebouncedConsumer(Duration duration, Consumer<T> onChange) {
        this.duration = Objects.requireNonNull(duration);
        this.onChange = Objects.requireNonNull(onChange);
    }

    @Override
    public void accept(T value) {
        if (value == null || !value.equals(lastValue)) {
            thread.setTask(() -> {
                try {
                    Thread.sleep(duration.toMillis());
                    onChange.accept(value);
                } catch (InterruptedException e) { /* do nothing */ }
            });
        }
    }
}
