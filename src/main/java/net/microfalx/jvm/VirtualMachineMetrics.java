package net.microfalx.jvm;

import net.microfalx.jvm.model.GarbageCollection;
import net.microfalx.jvm.model.Process;
import net.microfalx.jvm.model.ThreadInformation;
import net.microfalx.jvm.model.VirtualMachine;
import net.microfalx.metrics.Batch;
import net.microfalx.metrics.Metric;
import net.microfalx.metrics.statistics.TimeWindowStatisticalSummary;
import net.microfalx.metrics.statistics.Trend;

import java.time.Duration;
import java.util.DoubleSummaryStatistics;
import java.util.LongSummaryStatistics;
import java.util.function.Function;

/**
 * A singleton class which collects JVM metrics and stores them in the store.
 */
public final class VirtualMachineMetrics extends AbstractMetrics<VirtualMachine, VirtualMachineCollector>
        implements ObjectSizeEstimator {

    private static final VirtualMachineMetrics instance = new VirtualMachineMetrics();
    private final VirtualMachineCollector collector = new VirtualMachineCollector(VirtualMachineMBeanServer.local());

    private volatile VirtualMachine last = new VirtualMachine();

    private final TimeWindowStatisticalSummary memoryHeapSummary = createSummary();
    private final TimeWindowStatisticalSummary memoryNonHeapSummary = createSummary();
    private final TimeWindowStatisticalSummary memoryEdenSummary = createSummary();
    private final TimeWindowStatisticalSummary memoryTenuredSummary = createSummary();
    private final TimeWindowStatisticalSummary memoryMetaspaceSummary = createSummary();
    private final TimeWindowStatisticalSummary memoryResidentSummary = createSummary();

    private final TimeWindowStatisticalSummary cpuUserSummary = createSummary();
    private final TimeWindowStatisticalSummary cpuSystemSummary = createSummary();

    private final TimeWindowStatisticalSummary gcEdenDurationSummary = createSummary();
    private volatile int lastGcEdenCount = 0;
    private volatile long lastGcEdenDuration = 0;
    private final TimeWindowStatisticalSummary gcTenuredDurationSummary = createSummary();
    private volatile int lastGcTenuredCount = 0;
    private volatile long lastGcTenuredDuration = 0;

    private final TimeWindowStatisticalSummary ioReadBytesSummary = createSummary();
    private final TimeWindowStatisticalSummary ioWriteBytesSummary = createSummary();

    private final TimeWindowStatisticalSummary threadSummary = createSummary();
    private final TimeWindowStatisticalSummary fileDescriptorsSummary = createSummary();

    private final DoubleSummaryStatistics cpuStatistics = new DoubleSummaryStatistics();
    private final LongSummaryStatistics heapStatistics = new LongSummaryStatistics();
    private final LongSummaryStatistics nonHeapStatistics = new LongSummaryStatistics();
    private final LongSummaryStatistics tenuredStatistics = new LongSummaryStatistics();

    private final ObjectSizeEstimator objectSizeEstimator = new DefaultObjectSizeEstimator();

    /**
     * Returns the global instance.
     *
     * @return a non-null instance
     */
    public static VirtualMachineMetrics get() {
        return instance;
    }

    public long getShallowSize(Object object) {
        return objectSizeEstimator.getShallowSize(object);
    }

    @Override
    public long getShallowSize(Class<?> type) {
        return objectSizeEstimator.getShallowSize(type);
    }

    public ObjectSize getDeepSize(Object object) {
        return objectSizeEstimator.getDeepSize(object);
    }

    @Override
    public <T> void registerShallowSize(Class<T> clazz, int size) {
        objectSizeEstimator.registerShallowSize(clazz, size);
    }

    @Override
    public <T> void registerShallowSize(Function<T, ObjectSize> function) {
        objectSizeEstimator.registerShallowSize(function);
    }

    @Override
    public <T> void registerShallowSize(Class<T> clazz, Function<T, ObjectSize> function) {
        objectSizeEstimator.registerShallowSize(clazz, function);
    }

    @Override
    public void registerShallowSizeOfSubclass(Class<?> clazz, int size) {
        objectSizeEstimator.registerShallowSizeOfSubclass(clazz, size);
    }

    /**
     * Returns the average used CPU since startup.
     *
     * @return the CPU, between 0 and 100
     */
    public float getAverageCpuSinceStartup() {
        synchronized (lock) {
            return (float) cpuStatistics.getAverage();
        }
    }

    /**
     * Returns the average heap memory used over the last monitoring interval.
     *
     * @return average bytes used
     * @see #getAverageInterval()
     */
    public long getAverageHeapMemory() {
        synchronized (lock) {
            return (long) memoryHeapSummary.getMean();
        }
    }

    /**
     * Returns the trend of the heap memory used over the last monitoring interval.
     *
     * @return a non-null instance
     * @see #getAverageInterval()
     */
    public Trend getTrendHeapMemory() {
        synchronized (lock) {
            return memoryHeapSummary.getTrend();
        }
    }

    /**
     * Returns the average non-heap memory used over the last monitoring interval.
     *
     * @return average bytes used
     * @see #getAverageInterval()
     */
    public long getAverageNonHeapMemory() {
        synchronized (lock) {
            return (long) memoryNonHeapSummary.getMean();
        }
    }

    /**
     * Returns the trend of the non-heap memory used over the last monitoring interval.
     *
     * @return a non-null instance
     * @see #getAverageInterval()
     */
    public Trend getTrendNonHeapMemory() {
        synchronized (lock) {
            return memoryNonHeapSummary.getTrend();
        }
    }

    /**
     * Returns the average eden memory used over the last monitoring interval.
     *
     * @return average bytes used
     * @see #getAverageInterval()
     */
    public long getAverageEdenMemory() {
        synchronized (lock) {
            return (long) memoryEdenSummary.getMean();
        }
    }

    /**
     * Returns the trend of the eden memory used over the last monitoring interval.
     *
     * @return a non-null instance
     * @see #getAverageInterval()
     */
    public Trend getTrendEdenMemory() {
        synchronized (lock) {
            return memoryEdenSummary.getTrend();
        }
    }

    /**
     * Returns the average tenured memory used over the last monitoring interval.
     *
     * @return average bytes used
     * @see #getAverageInterval()
     */
    public long getAverageTenuredMemory() {
        synchronized (lock) {
            return (long) memoryTenuredSummary.getMean();
        }
    }

    /**
     * Returns the trend of the tenured memory used over the last monitoring interval.
     *
     * @return a non-null instance
     * @see #getAverageInterval()
     */
    public Trend getTrendTenuredMemory() {
        synchronized (lock) {
            return memoryTenuredSummary.getTrend();
        }
    }

    /**
     * Returns the average metaspace memory used over the last monitoring interval.
     *
     * @return average bytes used
     * @see #getAverageInterval()
     */
    public long getAverageMetaspaceMemory() {
        synchronized (lock) {
            return (long) memoryMetaspaceSummary.getMean();
        }
    }

    /**
     * Returns the trend of the metaspace memory used over the last monitoring interval.
     *
     * @return a non-null instance
     * @see #getAverageInterval()
     */
    public Trend getTrendMetaspaceMemory() {
        synchronized (lock) {
            return memoryMetaspaceSummary.getTrend();
        }
    }

    /**
     * Returns the average resident memory of the process over the last monitoring interval.
     *
     * @return average bytes used
     * @see #getAverageInterval()
     */
    public long getAverageResidentMemory() {
        synchronized (lock) {
            return (long) memoryResidentSummary.getMean();
        }
    }

    /**
     * Returns the trend of the resident memory of the process over the last monitoring interval.
     *
     * @return a non-null instance
     * @see #getAverageInterval()
     */
    public Trend getTrendResidentMemory() {
        synchronized (lock) {
            return memoryResidentSummary.getTrend();
        }
    }

    /**
     * Returns the average user CPU used over the last monitoring interval.
     *
     * @return the CPU percentage, between 0 and 100
     * @see #getAverageInterval()
     */
    public float getAverageCpuUser() {
        synchronized (lock) {
            return (float) cpuUserSummary.getMean();
        }
    }

    /**
     * Returns the trend of the user CPU used over the last monitoring interval.
     *
     * @return a non-null instance
     * @see #getAverageInterval()
     */
    public Trend getTrendCpuUser() {
        synchronized (lock) {
            return cpuUserSummary.getTrend();
        }
    }

    /**
     * Returns the average system CPU used over the last monitoring interval.
     *
     * @return the CPU percentage, between 0 and 100
     * @see #getAverageInterval()
     */
    public float getAverageCpuSystem() {
        synchronized (lock) {
            return (float) cpuSystemSummary.getMean();
        }
    }

    /**
     * Returns the trend of the system CPU used over the last monitoring interval.
     *
     * @return a non-null instance
     * @see #getAverageInterval()
     */
    public Trend getTrendCpuSystem() {
        synchronized (lock) {
            return cpuSystemSummary.getTrend();
        }
    }

    /**
     * Returns the average eden GC duration over the last monitoring interval.
     *
     * @return average duration in milliseconds
     * @see #getAverageInterval()
     */
    public Duration getAverageGcEdenDuration() {
        synchronized (lock) {
            return Duration.ofMillis((long) gcEdenDurationSummary.getMean());
        }
    }

    /**
     * Returns the trend of the eden GC duration over the last monitoring interval.
     *
     * @return a non-null instance
     * @see #getAverageInterval()
     */
    public Trend getTrendGcEdenDuration() {
        synchronized (lock) {
            return gcEdenDurationSummary.getTrend();
        }
    }

    /**
     * Returns the average tenured GC duration over the last monitoring interval.
     *
     * @return average duration in milliseconds
     * @see #getAverageInterval()
     */
    public Duration getAverageGcTenuredDuration() {
        synchronized (lock) {
            return Duration.ofMillis((long) gcTenuredDurationSummary.getMean());
        }
    }

    /**
     * Returns the trend of the tenured GC duration over the last monitoring interval.
     *
     * @return a non-null instance
     * @see #getAverageInterval()
     */
    public Trend getTrendGcTenuredDuration() {
        synchronized (lock) {
            return gcTenuredDurationSummary.getTrend();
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
     * Returns the average OS thread count over the last monitoring interval.
     *
     * @return average number of threads
     * @see #getAverageInterval()
     */
    public int getAverageThreads() {
        synchronized (lock) {
            return (int) threadSummary.getMean();
        }
    }

    /**
     * Returns the trend of the OS thread count over the last monitoring interval.
     *
     * @return a non-null instance
     * @see #getAverageInterval()
     */
    public Trend getTrendThreads() {
        synchronized (lock) {
            return threadSummary.getTrend();
        }
    }

    /**
     * Returns the average OS file descriptors count over the last monitoring interval.
     *
     * @return average number of threads
     * @see #getAverageInterval()
     */
    public int getAverageFileDescriptors() {
        synchronized (lock) {
            return (int) fileDescriptorsSummary.getMean();
        }
    }

    /**
     * Returns the trend of the OS file descriptors count over the last monitoring interval.
     *
     * @return a non-null instance
     * @see #getAverageInterval()
     */
    public Trend getTrendFileDescriptors() {
        synchronized (lock) {
            return fileDescriptorsSummary.getTrend();
        }
    }

    /**
     * Returns the maximum memory size (HEAP and NON-HEAP).
     *
     * @return a positive integer
     */
    public long getMemoryMaximum() {
        return getHeapMemoryMaximum() + getNonHeapMemoryMaximum();
    }

    /**
     * Returns the average memory usage.
     *
     * @return the value in bytes
     */
    public long getMemoryAverage() {
        return getHeapMemoryAverageSinceStartup() + getNonHeapMemoryAverageSinceStartup();
    }

    /**
     * Returns the maximum size of HEAP memory.
     *
     * @return the value in bytes
     */
    public long getHeapMemoryMaximum() {
        return last.getHeapTotalMemory();
    }

    /**
     * Returns the average HEAP usage since startup.
     *
     * @return the value in bytes
     */
    public long getHeapMemoryAverageSinceStartup() {
        synchronized (lock) {
            return (long) heapStatistics.getAverage();
        }
    }

    /**
     * Returns the maximum size of NON_HEAP memory.
     *
     * @return the value in bytes
     */
    public long getNonHeapMemoryMaximum() {
        return last.getNonHeapTotalMemory();
    }

    /**
     * Returns the average NON_HEAP usage since startup.
     *
     * @return the value in bytes
     */
    public long getNonHeapMemoryAverageSinceStartup() {
        synchronized (lock) {
            return (long) nonHeapStatistics.getAverage();
        }
    }

    /**
     * Returns the average tenured memory usage.
     *
     * @return the value in bytes
     */
    public long getTenuredMemoryAverageSinceStartup() {
        synchronized (lock) {
            return (long) tenuredStatistics.getAverage();
        }
    }

    /**
     * Returns the last virtual machine collected.
     *
     * @return a non-null instance
     */
    public VirtualMachine getLast() {
        if (last == null) last = VirtualMachine.get();
        return last;
    }

    /**
     * Returns a copy of the last virtual machine collected, with the trends populated for those metrics which have trends.
     * <p>
     * A growing resource usage is reported as a worsening trend.
     *
     * @return a non-null instance
     * @see #getLast()
     */
    public VirtualMachine getTrend() {
        synchronized (lock) {
            VirtualMachine virtualMachine = getLast().copy();
            virtualMachine.setHeapUsedMemoryTrend(getTrendHeapMemory());
            virtualMachine.setNonHeapUsedMemoryTrend(getTrendNonHeapMemory());
            virtualMachine.getEdenMemoryPool().setUsedTrend(getTrendEdenMemory());
            virtualMachine.getTenuredMemoryPool().setUsedTrend(getTrendTenuredMemory());
            virtualMachine.getMetapaceMemoryPool().setUsedTrend(getTrendMetaspaceMemory());
            virtualMachine.getGarbageCollection(GarbageCollection.Type.EDEN).setDurationTrend(getTrendGcEdenDuration());
            virtualMachine.getGarbageCollection(GarbageCollection.Type.TENURED).setDurationTrend(getTrendGcTenuredDuration());
            Process process = virtualMachine.getProcess();
            if (process != null) {
                process.setCpuUserTrend(getTrendCpuUser());
                process.setCpuSystemTrend(getTrendCpuSystem());
                process.setMemoryResidentTrend(getTrendResidentMemory());
                process.setThreadsTrend(getTrendThreads());
                process.setFileDescriptorsTrend(getTrendFileDescriptors());
                process.setBytesReadTrend(getTrendIoReadBytes());
                process.setBytesWrittenTrend(getTrendIoWriteBytes());
            }
            return virtualMachine;
        }
    }

    @Override
    protected String getMetricsName() {
        return "JVM";
    }

    @Override
    protected void collectMetrics(Batch batch) {
        VirtualMachine virtualMachine = collector.execute();
        synchronized (lock) {
            collectMemory(virtualMachine, batch);
            collectCpu(virtualMachine, batch);
            collectGc(virtualMachine, batch);
            collectThread(virtualMachine, batch);
            collectIo(virtualMachine, batch);
            collectOther(virtualMachine, batch);
            updateStatistics(virtualMachine);
            this.last = virtualMachine;
        }
    }

    @Override
    protected void updateThresholds() {
        super.updateThresholds();
        memoryHeapSummary.setInterval(getAverageInterval());
        memoryNonHeapSummary.setInterval(getAverageInterval());
        memoryEdenSummary.setInterval(getAverageInterval());
        memoryTenuredSummary.setInterval(getAverageInterval());
        memoryMetaspaceSummary.setInterval(getAverageInterval());
        memoryResidentSummary.setInterval(getAverageInterval());
        cpuUserSummary.setInterval(getAverageInterval());
        cpuSystemSummary.setInterval(getAverageInterval());
        gcEdenDurationSummary.setInterval(getAverageInterval());
        gcTenuredDurationSummary.setInterval(getAverageInterval());
        ioReadBytesSummary.setInterval(getAverageInterval());
        ioWriteBytesSummary.setInterval(getAverageInterval());
        threadSummary.setInterval(getAverageInterval());
        fileDescriptorsSummary.setInterval(getAverageInterval());
    }

    private void collectMemory(VirtualMachine vm, Batch batch) {
        batch.add(MEMORY_HEAP_MAX, vm.getHeapTotalMemory());
        batch.add(MEMORY_HEAP_USED, vm.getHeapUsedMemory());
        batch.add(MEMORY_NON_HEAP_MAX, vm.getNonHeapTotalMemory());
        batch.add(MEMORY_NON_HEAP_USED, vm.getNonHeapUsedMemory());
        batch.add(MEMORY_EDEN_USED, vm.getEdenMemoryPool().getUsed());
        batch.add(MEMORY_EDEN_MAX, vm.getEdenMemoryPool().getMaximum());
        batch.add(MEMORY_TENURED_MAX, vm.getTenuredMemoryPool().getMaximum());
        batch.add(MEMORY_TENURED_USED, vm.getTenuredMemoryPool().getUsed());
        batch.add(MEMORY_RESIDENT_MAX, vm.getProcess().getMemoryMaximum());
        batch.add(MEMORY_RESIDENT_USED, vm.getProcess().getMemoryResident());

        memoryHeapSummary.add(vm.getHeapUsedMemory());
        memoryNonHeapSummary.add(vm.getNonHeapUsedMemory());
        memoryEdenSummary.add(vm.getEdenMemoryPool().getUsed());
        memoryTenuredSummary.add(vm.getTenuredMemoryPool().getUsed());
        memoryMetaspaceSummary.add(vm.getMetapaceMemoryPool().getUsed());
        memoryResidentSummary.add(vm.getProcess().getMemoryResident());
    }

    private void collectCpu(VirtualMachine vm, Batch batch) {
        Process process = vm.getProcess();
        batch.add(CPU_TOTAL, process.getCpuTotal());
        batch.add(CPU_USER, process.getCpuUser());
        batch.add(CPU_SYSTEM, process.getCpuSystem());
        batch.add(CPU_IO_WAIT, process.getCpuIoWait());

        cpuUserSummary.add(process.getCpuUser());
        cpuSystemSummary.add(process.getCpuSystem());
    }

    private void collectThread(VirtualMachine vm, Batch batch) {
        ThreadInformation threadInformation = vm.getThreadInformation();
        batch.add(THREAD, vm.getProcess().getThreads());
        batch.add(THREAD_DAEMON, threadInformation.getDaemon());
        batch.add(THREAD_NON_DAEMON, threadInformation.getNonDaemon());

        threadSummary.add(vm.getProcess().getThreads());
    }

    private void collectOther(VirtualMachine vm, Batch batch) {
        Process process = vm.getProcess();
        batch.add(FILE_DESCRIPTORS, process.getFileDescriptors());

        fileDescriptorsSummary.add(process.getFileDescriptors());
    }

    private void collectGc(VirtualMachine vm, Batch batch) {
        GarbageCollection eden = vm.getGarbageCollection(GarbageCollection.Type.EDEN);
        int edenCount = eden.getCount() - lastGcEdenCount;
        long edenDuration = eden.getDuration() - lastGcEdenDuration;
        batch.add(GC_EDEN_COUNT, edenCount);
        batch.add(GC_EDEN_DURATION, edenDuration);
        gcEdenDurationSummary.add(edenDuration);

        GarbageCollection tenured = vm.getGarbageCollection(GarbageCollection.Type.TENURED);
        int tenuredCount = tenured.getCount() - lastGcTenuredCount;
        long tenuredDuration = tenured.getDuration() - lastGcTenuredDuration;
        batch.add(GC_TENURED_COUNT, tenuredCount);
        batch.add(GC_TENURED_DURATION, tenuredDuration);
        gcTenuredDurationSummary.add(tenuredDuration);

        // store the current values for the next scrape
        lastGcEdenCount = eden.getCount();
        lastGcTenuredCount = tenured.getCount();
        lastGcEdenDuration = eden.getDuration();
        lastGcTenuredDuration = tenured.getDuration();
    }

    private void collectIo(VirtualMachine vm, Batch batch) {
        Process process = vm.getProcess();
        batch.add(IO_READ_BYTES, process.getBytesRead());
        batch.add(IO_WRITE_BYTES, process.getBytesWritten());

        ioReadBytesSummary.add(process.getBytesRead(), true);
        ioWriteBytesSummary.add(process.getBytesWritten(), true);
    }

    private void updateStatistics(VirtualMachine vm) {
        Process process = vm.getProcess();
        cpuStatistics.accept(process.getCpuTotal());
        heapStatistics.accept(vm.getHeapUsedMemory());
        tenuredStatistics.accept(vm.getTenuredMemoryPool().getUsed());
        nonHeapStatistics.accept(vm.getNonHeapUsedMemory());
    }

    public static final String METRIC_PREFIX = "jvm.";

    public static final Metric MEMORY_HEAP_MAX = Metric.get(METRIC_PREFIX + "memory.heap.max").withGroup("Heap").withDisplayName("Maximum");
    public static final Metric MEMORY_HEAP_USED = Metric.get(METRIC_PREFIX + "memory.heap.used").withGroup("Heap").withDisplayName("Used");
    public static final Metric MEMORY_NON_HEAP_MAX = Metric.get(METRIC_PREFIX + "memory.non_heap.max").withGroup("NonHeap").withDisplayName("Maximum");
    public static final Metric MEMORY_NON_HEAP_USED = Metric.get(METRIC_PREFIX + "memory.non_heap.used").withGroup("NonHeap").withDisplayName("Used");
    public static final Metric MEMORY_EDEN_MAX = Metric.get(METRIC_PREFIX + "memory.eden.max").withGroup("Eden").withDisplayName("Maximum");
    public static final Metric MEMORY_EDEN_USED = Metric.get(METRIC_PREFIX + "memory.eden.used").withGroup("Eden").withDisplayName("Used");
    public static final Metric MEMORY_TENURED_MAX = Metric.get(METRIC_PREFIX + "memory.tenured.max").withGroup("Tenured").withDisplayName("Maximum");
    public static final Metric MEMORY_TENURED_USED = Metric.get(METRIC_PREFIX + "memory.tenured.used").withGroup("Tenured").withDisplayName("Used");
    public static final Metric MEMORY_RESIDENT_MAX = Metric.get(METRIC_PREFIX + "memory.resident.max").withGroup("Resident").withDisplayName("Maximum");
    public static final Metric MEMORY_RESIDENT_USED = Metric.get(METRIC_PREFIX + "memory.resident.used").withGroup("Resident").withDisplayName("Used");

    public static final Metric CPU_TOTAL = Metric.get(METRIC_PREFIX + "cpu.total").withGroup("CPU").withDisplayName("Total");
    public static final Metric CPU_USER = Metric.get(METRIC_PREFIX + "cpu.user").withGroup("CPU").withDisplayName("User");
    public static final Metric CPU_SYSTEM = Metric.get(METRIC_PREFIX + "cpu.system").withGroup("CPU").withDisplayName("System");
    public static final Metric CPU_IO_WAIT = Metric.get(METRIC_PREFIX + "cpu.io_wait").withGroup("CPU").withDisplayName("I/O Wait");

    public static final Metric GC_EDEN_COUNT = Metric.get(METRIC_PREFIX + "gc.eden.count").withGroup("GC").withDisplayName("Eden Count").withType(Metric.Type.COUNTER);
    public static final Metric GC_EDEN_DURATION = Metric.get(METRIC_PREFIX + "gc.eden.duration").withGroup("GC").withDisplayName("Eden Duration").withType(Metric.Type.COUNTER);
    public static final Metric GC_TENURED_COUNT = Metric.get(METRIC_PREFIX + "gc.tenured.count").withGroup("GC").withDisplayName("Tenured Count").withType(Metric.Type.COUNTER);
    public static final Metric GC_TENURED_DURATION = Metric.get(METRIC_PREFIX + "gc.tenured.duration").withGroup("GC").withDisplayName("Tenured Duration").withType(Metric.Type.COUNTER);

    public static final Metric IO_READ_BYTES = Metric.get(METRIC_PREFIX + "io.read.bytes").withGroup("I/O").withDisplayName("Read Bytes").withType(Metric.Type.COUNTER);
    public static final Metric IO_WRITE_BYTES = Metric.get(METRIC_PREFIX + "io.write.bytes").withGroup("I/O").withDisplayName("Write Bytes").withType(Metric.Type.COUNTER);

    public static final Metric THREAD = Metric.get(METRIC_PREFIX + "thread").withGroup("Thread").withDisplayName("OS");
    public static final Metric THREAD_DAEMON = Metric.get(METRIC_PREFIX + "thread.daemon").withGroup("Thread").withDisplayName("Daemon");
    public static final Metric THREAD_NON_DAEMON = Metric.get(METRIC_PREFIX + "thread.non_daemon").withGroup("Thread").withDisplayName("Non Daemon");

    public static final Metric FILE_DESCRIPTORS = Metric.get(METRIC_PREFIX + "file_descriptors").withGroup("Other").withDisplayName("File Descriptors");
}
