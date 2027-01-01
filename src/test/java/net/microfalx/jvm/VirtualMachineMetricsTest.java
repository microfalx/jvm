package net.microfalx.jvm;

import net.microfalx.jvm.model.GarbageCollection;
import net.microfalx.jvm.model.Process;
import net.microfalx.jvm.model.VirtualMachine;
import net.microfalx.lang.ThreadUtils;
import net.microfalx.metrics.statistics.TimeWindowStatisticalSummary;
import net.microfalx.metrics.statistics.Trend;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import static java.time.Duration.ofSeconds;
import static net.microfalx.lang.FormatterUtils.formatPercent;
import static net.microfalx.lang.ThreadUtils.sleepMillis;
import static net.microfalx.lang.ThreadUtils.sleepSeconds;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VirtualMachineMetricsTest extends AbstractMetricsTest {

    private VirtualMachineMetrics metrics;

    @BeforeEach
    public void setup() {
        metrics = (VirtualMachineMetrics) new VirtualMachineMetrics().useMemory();
        metrics.clear();
    }

    @Test
    public void scrape() {
        metrics.scrape();
        assertFalse(metrics.getStore().getMetrics().isEmpty());
    }

    @Test
    public void start() {
        metrics.start();
        ThreadUtils.sleepSeconds(5);
        metrics.stop();
    }

    @Test
    public void memory() {
        scrapeInLoop();
        assertTrue(metrics.getStore().getAverage(VirtualMachineMetrics.MEMORY_HEAP_USED, ofSeconds(60)).orElse(0) > 0);
        assertTrue(metrics.getStore().getAverage(VirtualMachineMetrics.MEMORY_NON_HEAP_USED, ofSeconds(60)).orElse(0) > 0);
        assertTrue(metrics.getStore().getAverage(VirtualMachineMetrics.MEMORY_EDEN_USED, ofSeconds(60)).orElse(0) > 0);
        assertTrue(metrics.getStore().getAverage(VirtualMachineMetrics.MEMORY_TENURED_USED, ofSeconds(60)).orElse(0) > 0);
        assertTrue(metrics.getAverageEdenMemory() > 0);
        assertTrue(metrics.getAverageTenuredMemory() > 0);
        assertTrue(metrics.getAverageMetaspaceMemory() > 0);
        assertTrue(metrics.getAverageResidentMemory() > 0);
        double residentMemory = metrics.getStore().getAverage(VirtualMachineMetrics.MEMORY_RESIDENT_USED, ofSeconds(60)).orElse(0);
        double maximumMemory = metrics.getStore().getAverage(VirtualMachineMetrics.MEMORY_RESIDENT_MAX, ofSeconds(60)).orElse(0);
        Assertions.assertThat(residentMemory).isGreaterThan(0).isLessThan(maximumMemory);
        assertTrue(metrics.getHeapMemoryAverageSinceStartup() > 0);
        assertTrue(metrics.getNonHeapMemoryAverageSinceStartup() > 0);
        assertTrue(metrics.getMemoryAverage() > 0);
    }

    @Test
    public void averageCpu() {
        scrapeInLoop();
        Assertions.assertThat(metrics.getAverageCpuSinceStartup()).isBetween(10f, 50f);
    }

    @Test
    public void cpu() {
        scrapeInLoop();
        assertTrue(metrics.getStore().getAverage(VirtualMachineMetrics.CPU_TOTAL, ofSeconds(60)).orElse(0) > 0);
        assertTrue(metrics.getStore().getAverage(VirtualMachineMetrics.CPU_USER, ofSeconds(60)).orElse(0) > 0);
        assertTrue(metrics.getStore().getAverage(VirtualMachineMetrics.CPU_SYSTEM, ofSeconds(60)).orElse(0) > 0);
        assertTrue(metrics.getAverageCpuUser() > 0);
        assertTrue(metrics.getAverageCpuSystem() > 0);
    }

    @Test
    public void gc() {
        scrapeInLoop(3);
        assertTrue(metrics.getStore().getAverage(VirtualMachineMetrics.GC_EDEN_COUNT, ofSeconds(60)).orElse(0) > 0);
        assertTrue(metrics.getStore().getAverage(VirtualMachineMetrics.GC_EDEN_DURATION, ofSeconds(60)).orElse(0) > 0);
        assertTrue(metrics.getStore().getAverage(VirtualMachineMetrics.GC_TENURED_COUNT, ofSeconds(60)).orElse(0) > 0);
        assertTrue(metrics.getStore().getAverage(VirtualMachineMetrics.GC_TENURED_DURATION, ofSeconds(60)).orElse(0) > 0);
        assertTrue(metrics.getAverageGcEdenDuration().toMillis() > 0);
        assertTrue(metrics.getAverageGcTenuredDuration().toMillis() > 0);
    }

    @Test
    public void cpuUser() {
        startBusyThreads(4);
        scrapeInLoop();
        double avgCpu = metrics.getStore().getAverage(VirtualMachineMetrics.CPU_USER, ofSeconds(60)).orElse(0);
        Assertions.assertThat(avgCpu).isBetween(200d, 400d);
    }

    @Test
    public void trend() {
        scrapeInLoop(5);
        VirtualMachine vm = metrics.getTrend();
        assertNotEquals(Trend.UNKNOWN, vm.getHeapUsedMemoryTrend());
        assertNotEquals(Trend.UNKNOWN, vm.getNonHeapUsedMemoryTrend());
        assertNotEquals(Trend.UNKNOWN, vm.getEdenMemoryPool().getUsedTrend());
        assertNotEquals(Trend.UNKNOWN, vm.getTenuredMemoryPool().getUsedTrend());
        assertNotEquals(Trend.UNKNOWN, vm.getMetapaceMemoryPool().getUsedTrend());
        assertNotEquals(Trend.UNKNOWN, vm.getGarbageCollection(GarbageCollection.Type.EDEN).getDurationTrend());
        assertNotEquals(Trend.UNKNOWN, vm.getGarbageCollection(GarbageCollection.Type.TENURED).getDurationTrend());
        Process process = vm.getProcess();
        assertNotEquals(Trend.UNKNOWN, process.getCpuUserTrend());
        assertNotEquals(Trend.UNKNOWN, process.getCpuSystemTrend());
        assertNotEquals(Trend.UNKNOWN, process.getMemoryResidentTrend());
        assertNotEquals(Trend.UNKNOWN, process.getThreadsTrend());
        assertNotEquals(Trend.UNKNOWN, process.getFileDescriptorsTrend());
        assertNotEquals(Trend.UNKNOWN, process.getBytesReadTrend());
        assertNotEquals(Trend.UNKNOWN, process.getBytesWrittenTrend());

        VirtualMachine last = metrics.getLast();
        assertEquals(last.getHeapUsedMemory(), vm.getHeapUsedMemory());
        assertEquals(Trend.UNKNOWN, last.getHeapUsedMemoryTrend());
        assertEquals(Trend.UNKNOWN, last.getEdenMemoryPool().getUsedTrend());
        assertEquals(Trend.UNKNOWN, last.getProcess().getCpuUserTrend());
        assertEquals(Trend.UNKNOWN, last.getProcess().getMemoryResidentTrend());
    }

    @Test
    public void trendWithoutData() {
        assertEquals(Trend.UNKNOWN, metrics.getTrend().getHeapUsedMemoryTrend());
    }

    @Test
    public void fileDescriptors() {
        metrics.scrape();
        assertEquals(metrics.getLast().getProcess().getFileDescriptors(), metrics.getAverageFileDescriptors());
    }

    @Test
    public void growingUsageIsWorsening() {
        TimeWindowStatisticalSummary summary = metrics.createSummary();
        for (int i = 1; i <= 10; i++) {
            summary.add(i);
        }
        assertTrue(summary.getTrend().isWorsening());
    }

    @Disabled
    @Test
    public void realTimeCpu() {
        startBusyThreads(4);
        for (; ; ) {
            metrics.scrape();
            VirtualMachine vm = metrics.getLast();
            ThreadUtils.sleepSeconds(1);
            Process process = vm.getProcess();
            System.out.println("CPU: System " + formatPercent(process.getCpuSystem())
                    + ", User " + formatPercent(process.getCpuUser()));
        }
    }

    private void scrapeInLoop() {
        scrapeInLoop(20);
    }

    private void scrapeInLoop(int iterations) {
        for (int i = 0; i < iterations; i++) {
            metrics.scrape();
            sleepMillis(200);
        }
        sleepSeconds(1);
    }

}