package net.microfalx.jvm;

import net.microfalx.jvm.model.MemoryPool;
import net.microfalx.jvm.model.VirtualMachine;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The names of the memory pools depend on the garbage collector, which cannot be changed in a running JVM: collects
 * the pools in a new JVM for each garbage collector.
 */
class VirtualMachineMemoryPoolTest {

    private static final String POOL_PREFIX = "pool=";

    @TempDir
    private Path directory;

    @ParameterizedTest
    @ValueSource(strings = {"-XX:+UseSerialGC", "-XX:+UseParallelGC", "-XX:+UseG1GC"})
    void generations(String gc) throws Exception {
        assertThat(collectPools(gc))
                .contains("EDEN", "SURVIVOR", "TENURED", "METASPACE")
                .doesNotContain("UNKNOWN");
    }

    @ParameterizedTest
    @ValueSource(strings = {"-XX:-SegmentedCodeCache", "-XX:+SegmentedCodeCache"})
    void codeCache(String option) throws Exception {
        assertThat(collectPools(option))
                .contains(option.contains("-Segmented") ? "CODE_CACHE" : "CODE_HEAP")
                .doesNotContain("UNKNOWN");
    }

    private List<String> collectPools(String option) throws Exception {
        File output = directory.resolve("output.txt").toFile();
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        ProcessBuilder builder = new ProcessBuilder(java, "-Xmx128m", option, PoolPrinter.class.getName())
                .redirectErrorStream(true).redirectOutput(output);
        // not an argument, the class path can exceed the maximum length of a command line
        builder.environment().put("CLASSPATH", System.getProperty("java.class.path"));
        // would change the garbage collector or the output
        builder.environment().keySet().removeAll(List.of("JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS", "JDK_JAVA_OPTIONS"));
        Process process = builder.start();
        try {
            assertThat(process.waitFor(60, TimeUnit.SECONDS)).as("JVM finished").isTrue();
        } finally {
            process.destroyForcibly();
        }
        List<String> lines = Files.readAllLines(output.toPath());
        assertThat(process.exitValue()).as(String.join("\n", lines)).isZero();
        List<String> pools = new ArrayList<>();
        for (String line : lines) {
            if (line.startsWith(POOL_PREFIX)) pools.add(line.substring(POOL_PREFIX.length()));
        }
        return pools;
    }

    public static class PoolPrinter {

        public static void main(String[] args) {
            VirtualMachine virtualMachine = new VirtualMachineCollector(VirtualMachineMBeanServer.local()).execute();
            for (MemoryPool memoryPool : virtualMachine.getMemoryPools()) {
                System.out.println(POOL_PREFIX + memoryPool.getType().name());
            }
        }
    }
}
