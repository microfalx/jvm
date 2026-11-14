package net.microfalx.jvm;

import net.microfalx.lang.ThreadUtils;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static net.microfalx.jvm.VirtualMachineUtils.*;
import static org.assertj.core.api.Assertions.assertThat;

class VirtualMachineUtilsTest {

    @Test
    void underUsed() {
        long startTime = System.nanoTime();
        ThreadUtils.sleepMillis(100);
        Assertions.assertThat(getUsageAtNow(startTime, 10)).isBetween(5f, 15f);
    }

    @Test
    void overUsed() {
        long startTime = System.nanoTime();
        ThreadUtils.sleepMillis(100);
        Assertions.assertThat(getUsageAtNow(startTime, 200)).isBetween(150f, 250f);
    }

    @Test
    void maximumCores() {
        int cores = VirtualMachineUtils.getMaximumCores();
        assertThat(cores).isPositive().isLessThanOrEqualTo(Runtime.getRuntime().availableProcessors());
    }

    @Test
    void maximumMemory() {
        long memory = VirtualMachineUtils.getMaximumMemory();
        assertThat(memory).isPositive().isGreaterThanOrEqualTo(Runtime.getRuntime().maxMemory());
    }

    @Test
    void containerCoresWithoutCgroup(@TempDir Path root) {
        assertThat(getContainerCores(root)).isEqualTo(-1);
    }

    @Test
    void containerCoresV2Unlimited(@TempDir Path root) throws IOException {
        write(root, "cpu.max", "max 100000\n");
        assertThat(getContainerCores(root)).isEqualTo(-1);
    }

    @Test
    void containerCoresV2Quota(@TempDir Path root) throws IOException {
        write(root, "cpu.max", "200000 100000\n");
        assertThat(getContainerCores(root)).isEqualTo(2);
    }

    @Test
    void containerCoresV2FractionalQuotaRoundsUp(@TempDir Path root) throws IOException {
        write(root, "cpu.max", "150000 100000\n");
        assertThat(getContainerCores(root)).isEqualTo(2);
        write(root, "cpu.max", "10000 100000\n");
        assertThat(getContainerCores(root)).isEqualTo(1);
    }

    @Test
    void containerCoresV2CpuSet(@TempDir Path root) throws IOException {
        write(root, "cpu.max", "max 100000\n");
        write(root, "cpuset.cpus.effective", "0-2,5\n");
        assertThat(getContainerCores(root)).isEqualTo(4);
    }

    @Test
    void containerCoresV2UsesMinimumOfQuotaAndCpuSet(@TempDir Path root) throws IOException {
        write(root, "cpu.max", "800000 100000\n");
        write(root, "cpuset.cpus.effective", "0-3\n");
        assertThat(getContainerCores(root)).isEqualTo(4);
        write(root, "cpu.max", "200000 100000\n");
        assertThat(getContainerCores(root)).isEqualTo(2);
    }

    @Test
    void containerCoresV1Quota(@TempDir Path root) throws IOException {
        write(root, "cpu/cpu.cfs_quota_us", "300000\n");
        write(root, "cpu/cpu.cfs_period_us", "100000\n");
        assertThat(getContainerCores(root)).isEqualTo(3);
    }

    @Test
    void containerCoresV1Unlimited(@TempDir Path root) throws IOException {
        write(root, "cpu/cpu.cfs_quota_us", "-1\n");
        write(root, "cpu/cpu.cfs_period_us", "100000\n");
        assertThat(getContainerCores(root)).isEqualTo(-1);
    }

    @Test
    void containerCoresV1CpuSet(@TempDir Path root) throws IOException {
        write(root, "cpu/cpu.cfs_quota_us", "-1\n");
        write(root, "cpu/cpu.cfs_period_us", "100000\n");
        write(root, "cpuset/cpuset.cpus", "0-7\n");
        assertThat(getContainerCores(root)).isEqualTo(8);
    }

    @Test
    void containerMemoryWithoutCgroup(@TempDir Path root) {
        assertThat(getContainerMemory(root)).isEqualTo(-1);
    }

    @Test
    void containerMemoryV2(@TempDir Path root) throws IOException {
        write(root, "memory.max", "536870912\n");
        assertThat(getContainerMemory(root)).isEqualTo(536870912L);
    }

    @Test
    void containerMemoryV2Unlimited(@TempDir Path root) throws IOException {
        write(root, "memory.max", "max\n");
        assertThat(getContainerMemory(root)).isEqualTo(-1);
    }

    @Test
    void containerMemoryV1(@TempDir Path root) throws IOException {
        write(root, "memory/memory.limit_in_bytes", "1073741824\n");
        assertThat(getContainerMemory(root)).isEqualTo(1073741824L);
    }

    @Test
    void containerMemoryV1Unlimited(@TempDir Path root) throws IOException {
        write(root, "memory/memory.limit_in_bytes", "9223372036854771712\n");
        assertThat(getContainerMemory(root)).isEqualTo(-1);
    }

    @Test
    void containerMemoryInvalid(@TempDir Path root) throws IOException {
        write(root, "memory.max", "garbage\n");
        assertThat(getContainerMemory(root)).isEqualTo(-1);
    }

    @Test
    void cpuSetCount() {
        assertThat(countCpuSet("0")).isEqualTo(1);
        assertThat(countCpuSet("0-3")).isEqualTo(4);
        assertThat(countCpuSet("0-1,4,6-7")).isEqualTo(5);
        assertThat(countCpuSet(" 0-1 , 3 ")).isEqualTo(3);
    }

    @Test
    void cpuSetCountInvalid() {
        assertThat(countCpuSet(null)).isEqualTo(-1);
        assertThat(countCpuSet("")).isEqualTo(-1);
        assertThat(countCpuSet("a-b")).isEqualTo(-1);
        assertThat(countCpuSet("3-1")).isEqualTo(-1);
    }

    private static void write(Path root, String name, String content) throws IOException {
        Path file = root.resolve(name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }

}