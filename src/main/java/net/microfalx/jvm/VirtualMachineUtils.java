package net.microfalx.jvm;

import net.microfalx.jvm.model.Server;
import net.microfalx.lang.JvmUtils;
import net.microfalx.lang.TimeUtils;
import net.microfalx.metrics.Metrics;
import oshi.software.common.os.linux.LinuxFileSystem;

import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;

public class VirtualMachineUtils {

    public final static Metrics JVM_METRICS = Metrics.of("JVM");
    public final static Metrics COLLECTOR_METRICS = JVM_METRICS.withGroup("Collector");
    public final static Metrics METRICS_METRICS = JVM_METRICS.withGroup("Metrics");
    public final static Metrics OBJECT_SIZE_METRICS = JVM_METRICS.withGroup("Object Size");

    /**
     * Calculate the usage time in percent based on uptime and actual usage.
     *
     * @param prevTime the previous time reference in nanos
     * @param usage    the usage in milliseconds
     * @return the usage as percentage
     */
    public static float getUsageAtNow(long prevTime, long usage) {
        return getUsage(System.nanoTime() - prevTime, usage);
    }

    /**
     * Calculate the usage time in percent based on uptime and actual usage.
     *
     * @param duration the duration of the time interval in nanos
     * @param usage    the usage in milliseconds
     * @return the usage as percentage
     */
    public static float getUsage(long duration, long usage) {
        usage *= TimeUtils.NANOSECONDS_IN_MILLISECONDS;
        return duration > 0 ? (float) (100 * (double) usage / duration) : 0;
    }

    /**
     * Returns the maximum number of cores available to the JVM.
     * <p>
     * On Linux, the container (cgroup v2 or v1) limits are used when present (CPU quota and CPU set). Otherwise,
     * the value reported by the JVM is used (which maps to the server logical processors or container limits).
     *
     * @return a positive integer
     */
    public static int getMaximumCores() {
        if (JvmUtils.isLinux()) {
            int containerCores = getContainerCores(CGROUP_ROOT);
            if (containerCores > 0) return containerCores;
        }
        return Runtime.getRuntime().availableProcessors();
    }

    /**
     * Returns the maximum memory (in bytes) available to the JVM process.
     * <p>
     * On Linux, the container (cgroup v2 or v1) memory limit is used when present. Otherwise, the physical memory
     * of the server is used, with a fallback to the physical memory reported by the JVM (or the maximum heap size).
     *
     * @return a positive number of bytes
     */
    public static long getMaximumMemory() {
        if (JvmUtils.isLinux()) {
            long containerMemory = getContainerMemory(CGROUP_ROOT);
            if (containerMemory > 0) return containerMemory;
        }
        Server server = getServer();
        long serverMemory = server != null ? server.getMemoryTotal() : 0;
        return serverMemory > 0 ? serverMemory : getJvmMemory();
    }

    private static Server getServer() {
        try {
            return ServerMetrics.get().getLast();
        } catch (Exception e) {
            return null;
        }
    }

    private static long getJvmMemory() {
        try {
            if (ManagementFactory.getOperatingSystemMXBean() instanceof com.sun.management.OperatingSystemMXBean osBean) {
                long totalMemory = osBean.getTotalMemorySize();
                if (totalMemory > 0) return totalMemory;
            }
        } catch (Throwable e) {
            // not available on this JVM, fall back to max heap
        }
        return Runtime.getRuntime().maxMemory();
    }

    static int getContainerCores(Path root) {
        double quotaCores = -1;
        int cpuSetCores = -1;
        // cgroup v2
        String cpuMax = readCgroupFile(root.resolve("cpu.max"));
        if (cpuMax != null) {
            String[] parts = cpuMax.split("\\s+");
            if (parts.length == 2 && !"max".equals(parts[0])) {
                long quota = parseLong(parts[0]);
                long period = parseLong(parts[1]);
                if (quota > 0 && period > 0) quotaCores = (double) quota / period;
            }
            cpuSetCores = countCpuSet(readCgroupFile(root.resolve("cpuset.cpus.effective")));
        } else {
            // cgroup v1
            long quota = parseLong(readCgroupFile(root.resolve("cpu/cpu.cfs_quota_us")));
            long period = parseLong(readCgroupFile(root.resolve("cpu/cpu.cfs_period_us")));
            if (quota > 0 && period > 0) quotaCores = (double) quota / period;
            cpuSetCores = countCpuSet(readCgroupFile(root.resolve("cpuset/cpuset.cpus")));
        }
        int cores = -1;
        if (quotaCores > 0) cores = Math.max(1, (int) Math.ceil(quotaCores));
        if (cpuSetCores > 0) cores = cores > 0 ? Math.min(cores, cpuSetCores) : cpuSetCores;
        return cores;
    }

    static long getContainerMemory(Path root) {
        // cgroup v2
        String memoryMax = readCgroupFile(root.resolve("memory.max"));
        if (memoryMax != null) {
            return "max".equals(memoryMax) ? -1 : parseLong(memoryMax);
        }
        // cgroup v1, "unlimited" is reported as a huge value (close to Long.MAX_VALUE, page aligned)
        long limit = parseLong(readCgroupFile(root.resolve("memory/memory.limit_in_bytes")));
        return limit > 0 && limit < CGROUP_V1_UNLIMITED_THRESHOLD ? limit : -1;
    }

    static int countCpuSet(String cpuSet) {
        if (cpuSet == null || cpuSet.isEmpty()) return -1;
        int count = 0;
        for (String range : cpuSet.split(",")) {
            range = range.trim();
            if (range.isEmpty()) continue;
            int dash = range.indexOf('-');
            if (dash < 0) {
                if (parseLong(range) < 0) return -1;
                count++;
            } else {
                long start = parseLong(range.substring(0, dash));
                long end = parseLong(range.substring(dash + 1));
                if (start < 0 || end < start) return -1;
                count += (int) (end - start + 1);
            }
        }
        return count > 0 ? count : -1;
    }

    private static String readCgroupFile(Path path) {
        try {
            if (!Files.isReadable(path)) return null;
            return Files.readString(path).trim();
        } catch (Exception e) {
            return null;
        }
    }

    private static long parseLong(String value) {
        if (value == null) return -1;
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static final Path CGROUP_ROOT = Path.of("/sys/fs/cgroup");
    private static final long CGROUP_V1_UNLIMITED_THRESHOLD = Long.MAX_VALUE / 2;

    static {
        System.setProperty(LinuxFileSystem.OSHI_LINUX_FS_PATH_EXCLUDES, "/var/lib/kubelet/**,/run/docker/**,/run/k3s/**");
    }
}
