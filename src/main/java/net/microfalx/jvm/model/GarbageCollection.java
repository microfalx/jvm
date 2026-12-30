package net.microfalx.jvm.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.ToString;
import net.microfalx.lang.NumberUtils;
import net.microfalx.metrics.statistics.Trend;

import java.io.Serial;
import java.io.Serializable;
import java.time.Duration;

import static java.time.Duration.ofMillis;

@Data
public class GarbageCollection implements Serializable, Cloneable {

    @Serial private static final long serialVersionUID = -3522275180586328029L;

    private Type type;
    private long duration;
    private int count;

    /*
     * Trends, available only when the instance is provided by VirtualMachineMetrics#getTrend(), UNKNOWN otherwise.
     */
    private Trend durationTrend = Trend.UNKNOWN;

    public GarbageCollection(Type type, long duration, int count) {
        this.type = type;
        this.duration = duration;
        this.count = count;
    }

    /**
     * Creates a shallow copy of this instance.
     *
     * @return a new instance
     */
    public GarbageCollection copy() {
        try {
            return (GarbageCollection) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new IllegalStateException("Clone not supported", e);
        }
    }

    public Duration getAverage() {
        return ofMillis((long) NumberUtils.average(duration, (float) count));
    }

    @Getter
    @ToString
    @AllArgsConstructor
    public enum Type {

        EDEN(true, "Eden"),
        TENURED(false, "Tenured"),
        UNKNOWN(false, "Unknown");

        private final boolean young;
        private final String label;
    }
}
