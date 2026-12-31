package net.microfalx.jvm.model;

import lombok.Data;
import net.microfalx.jvm.ServerCollector;
import net.microfalx.lang.Identifiable;
import net.microfalx.lang.StringUtils;
import net.microfalx.lang.TimeUtils;
import net.microfalx.lang.Timestampable;
import net.microfalx.metrics.statistics.Trend;

import java.io.Serial;
import java.io.Serializable;
import java.time.temporal.Temporal;
import java.util.Collection;

import static java.lang.System.currentTimeMillis;

@Data
public class Server implements Identifiable<String>, Serializable, Timestampable, Cloneable {

    @Serial private static final long serialVersionUID = -8672559294889358525L;

    private String id = StringUtils.NA_STRING;
    private String hostname = "localhost";
    private String hostHostname;
    private long timestamp = currentTimeMillis();

    private Os os;

    private int cores;
    private int threads;
    private float cpuTotal;
    private float cpuSystem;
    private float cpuUser;
    private float cpuIoWait;
    private float cpuIdle;
    private float cpuNice;
    private float cpuIrq;
    private float cpuSoftIrq;
    private float cpuStolen;
    private float load1;
    private float load5;
    private float load15;
    private long contextSwitches;
    private long interrupts;
    private long memoryTotal;
    private long memoryUsed;
    private float memoryUsedPct;
    private long memoryActuallyUsed;
    private long memoryContainerTotal;
    private long memoryContainerUsed;
    private float memoryContainerUsedPct;
    private long memoryContainerActuallyUsed;
    private long swapTotal;
    private long swapUsed;
    private float swapUsedPct;
    private long swapPageIn;
    private long swapPageOut;
    private long diskTotal;
    private long diskUsed;
    private float diskUsedPct;
    private long diskInodeCount;
    private long diskInodeCountUsed;
    private long ioReads;
    private long ioWrites;
    private long ioReadBytes;
    private long ioWriteBytes;
    private long networkReadBytes;
    private long networkWriteBytes;
    private int processTotal;
    private int processRunning;
    private int processStopped;
    private int processIdle;
    private int processZombie;
    private int processSleeping;
    private int processThreads;
    private long uptime;

    /*
     * Trends, available only when the instance is provided by ServerMetrics#getTrend(), UNKNOWN otherwise.
     */
    private Trend cpuTotalTrend = Trend.UNKNOWN;
    private Trend cpuUserTrend = Trend.UNKNOWN;
    private Trend cpuSystemTrend = Trend.UNKNOWN;
    private Trend cpuIoWaitTrend = Trend.UNKNOWN;
    private Trend cpuNiceTrend = Trend.UNKNOWN;
    private Trend cpuStolenTrend = Trend.UNKNOWN;
    private Trend load1Trend = Trend.UNKNOWN;
    private Trend load5Trend = Trend.UNKNOWN;
    private Trend load15Trend = Trend.UNKNOWN;
    private Trend memoryUsedTrend = Trend.UNKNOWN;
    private Trend memoryActuallyUsedTrend = Trend.UNKNOWN;
    private Trend diskUsedTrend = Trend.UNKNOWN;
    private Trend ioReadBytesTrend = Trend.UNKNOWN;
    private Trend ioWriteBytesTrend = Trend.UNKNOWN;
    private Trend networkReadBytesTrend = Trend.UNKNOWN;
    private Trend networkWriteBytesTrend = Trend.UNKNOWN;

    /**
     * The file systems visible to the process (inside a container, these are the file systems of the container).
     */
    private Collection<FileSystem> fileSystems;

    /**
     * The physical disks attached to the host.
     */
    private Collection<Disk> disks;

    /**
     * Returns information about the current server.
     *
     * @return a non-null instance
     */
    public static Server get() {
        return get(false);
    }

    /**
     * Returns information about the current server.
     *
     * @param metadata {@code true} to collect only metadata, {@code metadata} to collect full stats
     * @return a non-null instance
     */
    public static Server get(boolean metadata) {
        ServerCollector collector = (ServerCollector) new ServerCollector()
                .setMetadata(metadata);
        return collector.execute();
    }

    public String getHostHostname() {
        return StringUtils.defaultIfEmpty(hostHostname, hostname);
    }

    /**
     * Creates a shallow copy of this instance.
     *
     * @return a new instance
     */
    public Server copy() {
        try {
            return (Server) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new IllegalStateException("Clone not supported", e);
        }
    }

    @Override
    public Temporal getCreatedAt() {
        return TimeUtils.fromMillis(timestamp);
    }
}
