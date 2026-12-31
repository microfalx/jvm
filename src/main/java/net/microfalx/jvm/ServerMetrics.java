package net.microfalx.jvm;

import net.microfalx.jvm.model.Server;
import net.microfalx.metrics.Batch;
import net.microfalx.metrics.Metric;
import net.microfalx.metrics.statistics.MutableStatisticalSummary;
import net.microfalx.metrics.statistics.TimeWindowStatisticalSummary;
import net.microfalx.metrics.statistics.Trend;

import java.util.DoubleSummaryStatistics;
import java.util.LongSummaryStatistics;

/**
 * A singleton class which collects JVM metrics and stores them in the store.
 */
public final class ServerMetrics extends AbstractMetrics<Server, ServerCollector> {

    private static final ServerMetrics instance = new ServerMetrics();
    private final ServerCollector collector = new ServerCollector();

    private final TimeWindowStatisticalSummary cpuTotalSummary = createSummary();
    private final TimeWindowStatisticalSummary cpuUserSummary = createSummary();
    private final TimeWindowStatisticalSummary cpuSystemSummary = createSummary();
    private final TimeWindowStatisticalSummary cpuIoWaitSummary = createSummary();
    private final TimeWindowStatisticalSummary cpuNiceSummary = createSummary();
    private final TimeWindowStatisticalSummary cpuStolenSummary = createSummary();

    private final TimeWindowStatisticalSummary load1Summary = createSummary();
    private final TimeWindowStatisticalSummary load5Summary = createSummary();
    private final TimeWindowStatisticalSummary load15Summary = createSummary();

    private final TimeWindowStatisticalSummary memoryUsedSummary = createSummary();
    private final TimeWindowStatisticalSummary memoryActuallyUsedSummary = createSummary();

    private final TimeWindowStatisticalSummary diskUsedSummary = createSummary();

    private final TimeWindowStatisticalSummary ioReadBytesSummary = createSummary();
    private final TimeWindowStatisticalSummary ioWriteBytesSummary = createSummary();

    private final TimeWindowStatisticalSummary networkReadBytesSummary = createSummary();
    private final TimeWindowStatisticalSummary networkWriteBytesSummary = createSummary();

    private final DoubleSummaryStatistics cpuStatistics = new DoubleSummaryStatistics();
    private final DoubleSummaryStatistics loadStatistics = new DoubleSummaryStatistics();
    private final LongSummaryStatistics memoryStatistics = new LongSummaryStatistics();

    private volatile Server last;

    /**
     * Returns the global instance.
     *
     * @return a non-null instance
     */
    public static ServerMetrics get() {
        return instance;
    }

    /**
     * Returns the last virtual machine collected.
     *
     * @return a non-null instance
     */
    public Server getLast() {
        if (last == null) last = Server.get();
        return last;
    }

    /**
     * Returns a copy of the last server collected, with the trends populated for those metrics which have trends.
     * <p>
     * A growing resource usage is reported as a worsening trend.
     *
     * @return a non-null instance
     * @see #getLast()
     */
    public Server getTrend() {
        synchronized (lock) {
            Server server = getLast().copy();
            server.setCpuTotalTrend(getTrendTotalCpu());
            server.setCpuUserTrend(getTrendUserCpu());
            server.setCpuSystemTrend(getTrendSystemCpu());
            server.setCpuIoWaitTrend(getTrendIoWaitCpu());
            server.setCpuNiceTrend(getTrendNiceCpu());
            server.setCpuStolenTrend(getTrendStolenCpu());
            server.setLoad1Trend(getTrendLoad1());
            server.setLoad5Trend(getTrendLoad5());
            server.setLoad15Trend(getTrendLoad15());
            server.setMemoryUsedTrend(getTrendMemoryUsed());
            server.setMemoryActuallyUsedTrend(getTrendMemoryActuallyUsed());
            server.setDiskUsedTrend(getTrendDiskUsed());
            server.setIoReadBytesTrend(getTrendIoReadBytes());
            server.setIoWriteBytesTrend(getTrendIoWriteBytes());
            server.setNetworkReadBytesTrend(getTrendNetworkReadBytes());
            server.setNetworkWriteBytesTrend(getTrendNetworkWriteBytes());
            return server;
        }
    }

    /**
     * Returns the average used CPU since process startup.
     *
     * @return the CPU, between 0 and 100
     */
    public float getAverageTotalCpuSinceStartup() {
        return (float) cpuStatistics.getAverage();
    }

    /**
     * Returns the average total CPU over the last monitoring interval.
     *
     * @return average bytes used
     * @see #getAverageInterval()
     */
    public float getAverageTotalCpu() {
        synchronized (lock) {
            return (float) cpuTotalSummary.getMean();
        }
    }

    /**
     * Returns the trend of the total CPU over the last monitoring interval.
     *
     * @return a non-null instance
     * @see #getAverageInterval()
     */
    public Trend getTrendTotalCpu() {
        synchronized (lock) {
            return cpuTotalSummary.getTrend();
        }
    }

    /**
     * Returns the average user space CPU over the last monitoring interval.
     *
     * @return average bytes used
     * @see #getAverageInterval()
     */
    public float getAverageUserCpu() {
        synchronized (lock) {
            return (float) cpuUserSummary.getMean();
        }
    }

    /**
     * Returns the trend of the user space CPU over the last monitoring interval.
     *
     * @return a non-null instance
     * @see #getAverageInterval()
     */
    public Trend getTrendUserCpu() {
        synchronized (lock) {
            return cpuUserSummary.getTrend();
        }
    }

    /**
     * Returns the average system space CPU over the last monitoring interval.
     *
     * @return average bytes used
     * @see #getAverageInterval()
     */
    public float getAverageSystemCpu() {
        synchronized (lock) {
            return (float) cpuSystemSummary.getMean();
        }
    }

    /**
     * Returns the trend of the system space CPU over the last monitoring interval.
     *
     * @return a non-null instance
     * @see #getAverageInterval()
     */
    public Trend getTrendSystemCpu() {
        synchronized (lock) {
            return cpuSystemSummary.getTrend();
        }
    }

    /**
     * Returns the average I/O wait CPU over the last monitoring interval.
     *
     * @return average I/O wait CPU percentage
     * @see #getAverageInterval()
     */
    public float getAverageIoWaitCpu() {
        synchronized (lock) {
            return (float) cpuIoWaitSummary.getMean();
        }
    }

    /**
     * Returns the trend of the I/O wait CPU over the last monitoring interval.
     *
     * @return a non-null instance
     * @see #getAverageInterval()
     */
    public Trend getTrendIoWaitCpu() {
        synchronized (lock) {
            return cpuIoWaitSummary.getTrend();
        }
    }

    /**
     * Returns the average nice CPU over the last monitoring interval.
     *
     * @return average nice CPU percentage
     * @see #getAverageInterval()
     */
    public float getAverageNiceCpu() {
        synchronized (lock) {
            return (float) cpuNiceSummary.getMean();
        }
    }

    /**
     * Returns the trend of the nice CPU over the last monitoring interval.
     *
     * @return a non-null instance
     * @see #getAverageInterval()
     */
    public Trend getTrendNiceCpu() {
        synchronized (lock) {
            return cpuNiceSummary.getTrend();
        }
    }

    /**
     * Returns the average stolen CPU (used by other virtual machines) over the last monitoring interval.
     *
     * @return average stolen CPU percentage
     * @see #getAverageInterval()
     */
    public float getAverageStolenCpu() {
        synchronized (lock) {
            return (float) cpuStolenSummary.getMean();
        }
    }

    /**
     * Returns the trend of the stolen CPU (used by other virtual machines) over the last monitoring interval.
     *
     * @return a non-null instance
     * @see #getAverageInterval()
     */
    public Trend getTrendStolenCpu() {
        synchronized (lock) {
            return cpuStolenSummary.getTrend();
        }
    }

    /**
     * Returns the average 1-minute load average over the last monitoring interval.
     *
     * @return average load (1 minute)
     * @see #getAverageInterval()
     */
    public float getAverageLoad1() {
        synchronized (lock) {
            return (float) load1Summary.getMean();
        }
    }

    /**
     * Returns the trend of the 1-minute load average over the last monitoring interval.
     *
     * @return a non-null instance
     * @see #getAverageInterval()
     */
    public Trend getTrendLoad1() {
        synchronized (lock) {
            return load1Summary.getTrend();
        }
    }

    /**
     * Returns the average 5-minute load average over the last monitoring interval.
     *
     * @return average load (5 minutes)
     * @see #getAverageInterval()
     */
    public float getAverageLoad5() {
        synchronized (lock) {
            return (float) load5Summary.getMean();
        }
    }

    /**
     * Returns the trend of the 5-minute load average over the last monitoring interval.
     *
     * @return a non-null instance
     * @see #getAverageInterval()
     */
    public Trend getTrendLoad5() {
        synchronized (lock) {
            return load5Summary.getTrend();
        }
    }

    /**
     * Returns the average 15-minute load average over the last monitoring interval.
     *
     * @return average load (15 minutes)
     * @see #getAverageInterval()
     */
    public float getAverageLoad15() {
        synchronized (lock) {
            return (float) load15Summary.getMean();
        }
    }

    /**
     * Returns the trend of the 15-minute load average over the last monitoring interval.
     *
     * @return a non-null instance
     * @see #getAverageInterval()
     */
    public Trend getTrendLoad15() {
        synchronized (lock) {
            return load15Summary.getTrend();
        }
    }

    /**
     * Returns the average used memory over the last monitoring interval.
     *
     * @return average bytes used
     * @see #getAverageInterval()
     */
    public long getAverageMemoryUsed() {
        synchronized (lock) {
            return (long) memoryUsedSummary.getMean();
        }
    }

    /**
     * Returns the trend of the used memory over the last monitoring interval.
     *
     * @return a non-null instance
     * @see #getAverageInterval()
     */
    public Trend getTrendMemoryUsed() {
        synchronized (lock) {
            return memoryUsedSummary.getTrend();
        }
    }

    /**
     * Returns the average actually used memory over the last monitoring interval.
     *
     * @return average bytes actually used
     * @see #getAverageInterval()
     */
    public long getAverageMemoryActuallyUsed() {
        synchronized (lock) {
            return (long) memoryActuallyUsedSummary.getMean();
        }
    }

    /**
     * Returns the trend of the actually used memory over the last monitoring interval.
     *
     * @return a non-null instance
     * @see #getAverageInterval()
     */
    public Trend getTrendMemoryActuallyUsed() {
        synchronized (lock) {
            return memoryActuallyUsedSummary.getTrend();
        }
    }

    /**
     * Returns the average used disk space, across all disks, over the last monitoring interval.
     *
     * @return average bytes used
     * @see #getAverageInterval()
     */
    public long getAverageDiskUsed() {
        synchronized (lock) {
            return (long) diskUsedSummary.getMean();
        }
    }

    /**
     * Returns the trend of the used disk space, across all disks, over the last monitoring interval.
     *
     * @return a non-null instance
     * @see #getAverageInterval()
     */
    public Trend getTrendDiskUsed() {
        synchronized (lock) {
            return diskUsedSummary.getTrend();
        }
    }

    /**
     * Returns the average I/O read bytes between two scrapes over the last monitoring interval.
     *
     * @return average bytes read
     * @see #getAverageInterval()
     */
    public long getAverageIoReadBytes() {
        synchronized (lock) {
            return (long) ioReadBytesSummary.getMean();
        }
    }

    /**
     * Returns the trend of the I/O read bytes between two scrapes over the last monitoring interval.
     *
     * @return a non-null instance
     * @see #getAverageInterval()
     */
    public Trend getTrendIoReadBytes() {
        synchronized (lock) {
            return ioReadBytesSummary.getTrend();
        }
    }

    /**
     * Returns the average I/O write bytes between two scrapes over the last monitoring interval.
     *
     * @return average bytes written
     * @see #getAverageInterval()
     */
    public long getAverageIoWriteBytes() {
        synchronized (lock) {
            return (long) ioWriteBytesSummary.getMean();
        }
    }

    /**
     * Returns the trend of the I/O write bytes between two scrapes over the last monitoring interval.
     *
     * @return a non-null instance
     * @see #getAverageInterval()
     */
    public Trend getTrendIoWriteBytes() {
        synchronized (lock) {
            return ioWriteBytesSummary.getTrend();
        }
    }

    /**
     * Returns the average network read bytes between two scrapes over the last monitoring interval.
     *
     * @return average bytes received
     * @see #getAverageInterval()
     */
    public long getAverageNetworkReadBytes() {
        synchronized (lock) {
            return (long) networkReadBytesSummary.getMean();
        }
    }

    /**
     * Returns the trend of the network read bytes between two scrapes over the last monitoring interval.
     *
     * @return a non-null instance
     * @see #getAverageInterval()
     */
    public Trend getTrendNetworkReadBytes() {
        synchronized (lock) {
            return networkReadBytesSummary.getTrend();
        }
    }

    /**
     * Returns the average network write bytes between two scrapes over the last monitoring interval.
     *
     * @return average bytes sent
     * @see #getAverageInterval()
     */
    public long getAverageNetworkWriteBytes() {
        synchronized (lock) {
            return (long) networkWriteBytesSummary.getMean();
        }
    }

    /**
     * Returns the trend of the network write bytes between two scrapes over the last monitoring interval.
     *
     * @return a non-null instance
     * @see #getAverageInterval()
     */
    public Trend getTrendNetworkWriteBytes() {
        synchronized (lock) {
            return networkWriteBytesSummary.getTrend();
        }
    }

    /**
     * Returns the average system load since the process startup.
     *
     * @return the load
     */
    public double getAverageLoadSinceStartup() {
        return loadStatistics.getAverage();
    }

    /**
     * Returns the average memory usage.
     *
     * @return a positive integer
     */
    public long getAverageMemorySinceStartup() {
        return (long) memoryStatistics.getAverage();
    }

    @Override
    protected String getMetricsName() {
        return "Server";
    }

    @Override
    protected void collectMetrics(Batch batch) {
        Server server = collector.execute();
        synchronized (lock) {
            collectMemory(server, batch);
            collectCpu(server, batch);
            collectLoad(server, batch);
            collectDisk(server);
            collectIo(server, batch);
            collectNetwork(server, batch);
            collectMisc(server, batch);
            updateStatistics(server);
            this.last = server;
        }
    }

    @Override
    protected void updateThresholds() {
        super.updateThresholds();
        cpuTotalSummary.setInterval(getAverageInterval());
        cpuUserSummary.setInterval(getAverageInterval());
        cpuSystemSummary.setInterval(getAverageInterval());
        cpuIoWaitSummary.setInterval(getAverageInterval());
        cpuNiceSummary.setInterval(getAverageInterval());
        cpuStolenSummary.setInterval(getAverageInterval());
        memoryUsedSummary.setInterval(getAverageInterval());
        memoryActuallyUsedSummary.setInterval(getAverageInterval());
        diskUsedSummary.setInterval(getAverageInterval());
        ioReadBytesSummary.setInterval(getAverageInterval());
        ioWriteBytesSummary.setInterval(getAverageInterval());
        networkReadBytesSummary.setInterval(getAverageInterval());
        networkWriteBytesSummary.setInterval(getAverageInterval());
        load1Summary.setInterval(getAverageInterval());
        load5Summary.setInterval(getAverageInterval());
        load15Summary.setInterval(getAverageInterval());
    }

    private void collectMemory(Server server, Batch batch) {
        batch.add(MEMORY_MAX, server.getMemoryTotal());
        batch.add(MEMORY_USED, server.getMemoryUsed());
        batch.add(MEMORY_ACTUALLY_USED, server.getMemoryActuallyUsed());

        memoryUsedSummary.add(server.getMemoryUsed());
        memoryActuallyUsedSummary.add(server.getMemoryActuallyUsed());
    }

    private void collectCpu(Server server, Batch batch) {
        batch.add(CPU_TOTAL, server.getCpuTotal());
        batch.add(CPU_USER, server.getCpuUser());
        batch.add(CPU_SYSTEM, server.getCpuSystem());
        batch.add(CPU_IO_WAIT, server.getCpuIoWait());
        batch.add(CPU_NICE, server.getCpuNice());
        batch.add(CPU_STOLEN, server.getCpuStolen());

        cpuTotalSummary.add(server.getCpuTotal());
        cpuUserSummary.add(server.getCpuUser());
        cpuSystemSummary.add(server.getCpuSystem());
        cpuIoWaitSummary.add(server.getCpuIoWait());
        cpuNiceSummary.add(server.getCpuNice());
        cpuStolenSummary.add(server.getCpuStolen());
    }

    private void collectLoad(Server server, Batch batch) {
        batch.add(LOAD_1, server.getLoad1());
        batch.add(LOAD_5, server.getLoad5());
        batch.add(LOAD_15, server.getLoad15());

        load1Summary.add(server.getLoad1());
        load5Summary.add(server.getLoad5());
        load15Summary.add(server.getLoad15());
    }

    private void collectDisk(Server server) {
        diskUsedSummary.add(server.getDiskUsed());
    }

    private void collectIo(Server server, Batch batch) {
        batch.add(IO_READS, server.getIoReads());
        batch.add(IO_READ_BYTES, server.getIoReadBytes());
        batch.add(IO_WRITES, server.getIoWrites());
        batch.add(IO_WRITE_BYTES, server.getIoWriteBytes());

        ioReadBytesSummary.add(server.getIoReadBytes(), true);
        ioWriteBytesSummary.add(server.getIoWriteBytes(), true);
    }

    private void collectNetwork(Server server, Batch batch) {
        batch.add(NETWORK_READ_BYTES, server.getNetworkReadBytes());
        batch.add(NETWORK_WRITE_BYTES, server.getNetworkWriteBytes());

        networkReadBytesSummary.add(server.getNetworkReadBytes(), true);
        networkWriteBytesSummary.add(server.getNetworkWriteBytes(), true);
    }

    private void collectMisc(Server server, Batch batch) {
        batch.add(INTERRUPTS, server.getInterrupts());
        batch.add(CONTEXT_SWITCHES, server.getContextSwitches());
    }

    private void updateStatistics(Server server) {
        cpuStatistics.accept(server.getCpuTotal());
        loadStatistics.accept(server.getLoad1());
        memoryStatistics.accept(server.getMemoryActuallyUsed());

    }

    public static final String METRIC_PREFIX = "server.";

    public static final Metric MEMORY_MAX = Metric.get(METRIC_PREFIX + "memory.max").withGroup("Server / Memory").withDisplayName("Maximum");
    public static final Metric MEMORY_USED = Metric.get(METRIC_PREFIX + "memory.used").withGroup("Server / Memory").withDisplayName("Used");
    public static final Metric MEMORY_ACTUALLY_USED = Metric.get(METRIC_PREFIX + "memory.actually.used").withGroup("Server / Memory").withDisplayName("Actually Used");

    public static final Metric CPU_TOTAL = Metric.get(METRIC_PREFIX + "cpu.total").withGroup("CPU").withDisplayName("Total");
    public static final Metric CPU_USER = Metric.get(METRIC_PREFIX + "cpu.user").withGroup("CPU").withDisplayName("User");
    public static final Metric CPU_SYSTEM = Metric.get(METRIC_PREFIX + "cpu.system").withGroup("CPU").withDisplayName("System");
    public static final Metric CPU_IO_WAIT = Metric.get(METRIC_PREFIX + "cpu.io_wait").withGroup("CPU").withDisplayName("I/O Wait");
    public static final Metric CPU_NICE = Metric.get(METRIC_PREFIX + "cpu.nice").withGroup("CPU").withDisplayName("Nice");
    public static final Metric CPU_STOLEN = Metric.get(METRIC_PREFIX + "cpu.stolen").withGroup("CPU").withDisplayName("Stolen");

    public static final Metric LOAD_1 = Metric.get(METRIC_PREFIX + "load.1").withGroup("Load").withDisplayName("1 Minute");
    public static final Metric LOAD_5 = Metric.get(METRIC_PREFIX + "load.5").withGroup("Load").withDisplayName("5 Minutes");
    public static final Metric LOAD_15 = Metric.get(METRIC_PREFIX + "load.15").withGroup("Load").withDisplayName("15 Minutes");

    public static final Metric IO_READS = Metric.get(METRIC_PREFIX + "io.reads").withGroup("I/O").withDisplayName("Reads").withType(Metric.Type.COUNTER);
    public static final Metric IO_READ_BYTES = Metric.get(METRIC_PREFIX + "io.read.bytes").withGroup("I/O").withDisplayName("Read Bytes").withType(Metric.Type.COUNTER);
    public static final Metric IO_WRITES = Metric.get(METRIC_PREFIX + "io.writes").withGroup("I/O").withDisplayName("Writes").withType(Metric.Type.COUNTER);
    public static final Metric IO_WRITE_BYTES = Metric.get(METRIC_PREFIX + "io.write.bytes").withGroup("I/O").withDisplayName("Write Bytes").withType(Metric.Type.COUNTER);

    public static final Metric NETWORK_READ_BYTES = Metric.get(METRIC_PREFIX + "network.read.bytes").withGroup("Network").withDisplayName("Network Read Bytes").withType(Metric.Type.COUNTER);
    public static final Metric NETWORK_WRITE_BYTES = Metric.get(METRIC_PREFIX + "network.write.bytes").withGroup("Network").withDisplayName("Network Write Bytes").withType(Metric.Type.COUNTER);

    public static final Metric INTERRUPTS = Metric.get(METRIC_PREFIX + "interrupts").withGroup("Kernel").withDisplayName("Interrupts").withType(Metric.Type.COUNTER);
    public static final Metric CONTEXT_SWITCHES = Metric.get(METRIC_PREFIX + "context.switches").withGroup("Kernel").withDisplayName("Context Switches").withType(Metric.Type.COUNTER);
}
