package net.microfalx.jvm.model;

import lombok.Data;
import net.microfalx.metrics.statistics.Trend;

import java.io.Serial;
import java.io.Serializable;

@Data
public class Process implements Serializable, Cloneable {

    @Serial private static final long serialVersionUID = -2581339792400294491L;

    private int pid;
    private float cpuTotal;
    private float cpuSystem;
    private float cpuUser;
    private float cpuIoWait;
    private long cpuUserTime;
    private long cpuSystemTime;
    private long cpuIoWaitTime;
    private long memoryVirtual;
    private long memoryResident;
    private long memoryShared;
    /**
     * The maximum memory available to the process: the container limit, if any, or the physical memory of the server.
     */
    private long memoryMaximum;
    private int threads;
    private int fileDescriptors;
    private long minorFaults;
    private long majorFaults;
    private long pageFaults;
    private long bytesRead;
    private long bytesWritten;
    private String state;
    private long startupTime;
    private long uptime;
    long window;

    /*
     * Trends, available only when the instance is provided by VirtualMachineMetrics#getTrend(), UNKNOWN otherwise.
     */
    private Trend cpuUserTrend = Trend.UNKNOWN;
    private Trend cpuSystemTrend = Trend.UNKNOWN;
    private Trend memoryResidentTrend = Trend.UNKNOWN;
    private Trend threadsTrend = Trend.UNKNOWN;
    private Trend fileDescriptorsTrend = Trend.UNKNOWN;
    private Trend bytesReadTrend = Trend.UNKNOWN;
    private Trend bytesWrittenTrend = Trend.UNKNOWN;

    public float getCpuTotal() {
        return getCpuUser() + getCpuSystem() + getCpuIoWait();
    }

    public long getCpuTotalTime() {
        return getCpuUserTime() + getCpuSystemTime() + getCpuIoWaitTime();
    }

    /**
     * Creates a shallow copy of this instance.
     *
     * @return a new instance
     */
    public Process copy() {
        try {
            return (Process) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new IllegalStateException("Clone not supported", e);
        }
    }
}
