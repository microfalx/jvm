package net.microfalx.jvm.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import net.microfalx.lang.Identifiable;
import net.microfalx.lang.Nameable;
import net.microfalx.lang.StringUtils;
import net.microfalx.lang.Timestampable;

import java.io.Serial;
import java.io.Serializable;
import java.time.temporal.Temporal;
import java.util.ArrayList;
import java.util.Collection;

import static net.microfalx.lang.TimeUtils.fromMillis;

/**
 * A physical disk, as seen by the hardware.
 * <p>
 * Unlike {@link FileSystem}, which describes what the process can see (and it is different inside a container),
 * a disk describes the storage device attached to the host.
 */
@Data
@NoArgsConstructor
public class Disk implements Identifiable<String>, Nameable, Timestampable, Serializable {

    @Serial private static final long serialVersionUID = 4127735910846203371L;

    private String id = StringUtils.NA_STRING;
    private long timestamp = System.currentTimeMillis();

    private String name;
    private String model;
    private String serial;
    /**
     * The size of the disk, in bytes.
     */
    private long size;
    private long reads;
    private long readBytes;
    private long writes;
    private long writeBytes;
    private long queueLength;
    /**
     * The time spent reading or writing, in milliseconds.
     */
    private long transferTime;

    private Collection<Partition> partitions = new ArrayList<>();

    @Override
    public Temporal getCreatedAt() {
        return fromMillis(timestamp);
    }

    /**
     * A partition of a physical disk.
     */
    @Data
    @NoArgsConstructor
    public static class Partition implements Identifiable<String>, Nameable, Serializable {

        @Serial private static final long serialVersionUID = 2968114075532918846L;

        private String id = StringUtils.NA_STRING;
        private String name;
        private String typeName;
        private String uuid;
        /**
         * The size of the partition, in bytes.
         */
        private long size;
        /**
         * The mount point, empty if the partition is not mounted (or the mount is not visible to the process).
         */
        private String mount;
    }
}
