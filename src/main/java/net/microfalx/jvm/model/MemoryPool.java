package net.microfalx.jvm.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.ToString;
import net.microfalx.lang.NumberUtils;
import net.microfalx.metrics.statistics.Trend;

import java.io.Serial;
import java.io.Serializable;

import static net.microfalx.lang.NumberUtils.percent;

@Data
public class MemoryPool implements Serializable, Cloneable {

    @Serial private static final long serialVersionUID = -5134622121249987615L;

    private Type type;

    private long maximum;
    private long capacity;
    private long used;
    private long committed;

    private final long timestamp = System.currentTimeMillis();

    /*
     * Trends, available only when the instance is provided by VirtualMachineMetrics#getTrend(), UNKNOWN otherwise.
     */
    private Trend usedTrend = Trend.UNKNOWN;

    public MemoryPool(Type type, long maximum, long capacity, long used, long committed) {
        this.type = type;
        this.maximum = maximum;
        this.capacity = capacity;
        this.used = used;
        this.committed = committed;
    }

    /**
     * Creates a shallow copy of this instance.
     *
     * @return a new instance
     */
    public MemoryPool copy() {
        try {
            return (MemoryPool) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new IllegalStateException("Clone not supported", e);
        }
    }

    public float getUsedPercent() {
        return percent(used, maximum);
    }

    public long getMaximum() {
        return maximum > 0 ? maximum : capacity;
    }

    @Getter
    @ToString
    @AllArgsConstructor
    public enum Type {

        UNKNOWN(100, false, "Unknown"),
        EDEN(0, true, "Eden"),
        SURVIVOR(1, true, "Survivor"),
        TENURED(2, true, "Tenured"),
        METASPACE(3, false, "Metaspace"),
        PERM_GEN(4, false, "Perm Gen"),
        CODE_CACHE(5, false, "Code Cache"),
        CODE_HEAP(6, false, "Code Heap"),
        CLASS_SPACE(7, false, "Class Space");

        private final int order;
        private final boolean heap;
        private final String label;
    }
}
