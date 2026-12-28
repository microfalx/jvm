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
import java.util.HashSet;
import java.util.Set;

import static net.microfalx.lang.NumberUtils.percent;
import static net.microfalx.lang.TimeUtils.fromMillis;

@Data
@NoArgsConstructor
public class FileSystem implements Identifiable<String>, Nameable, Timestampable, Serializable {

    @Serial private static final long serialVersionUID = -6550711624662428549L;

    private String id = StringUtils.NA_STRING;
    private long timestamp = System.currentTimeMillis();

    private String name;
    private String mount;
    private String description;
    private Type type;
    private String typeName;
    private long freeSpace;
    private long usableSpace;
    private long totalSpace;
    private long freeInodes;
    private long totalInodes;

    @Override
    public Temporal getCreatedAt() {
        return fromMillis(timestamp);
    }

    public float getUsedPercent() {
        return percent(totalSpace - freeSpace, totalSpace);
    }

    public boolean isDisk() {
        return type == Type.DISK;
    }

    public enum Type {

        UNKNOWN,
        TMP,
        OVERLAY,
        DISK;

        public static Type fromString(String value) {
            if (value == null) return UNKNOWN;
            value = value.toLowerCase();
            if (diskTypes.contains(value)) {
                return DISK;
            } else if (tmpTypes.contains(value)) {
                return TMP;
            } else if (overlayTypes.contains(value)) {
                return OVERLAY;
            }
            return Type.UNKNOWN;
        }
    }

    private static final Set<String> diskTypes = new HashSet<>();
    private static final Set<String> tmpTypes = new HashSet<>();
    private static final Set<String> overlayTypes = new HashSet<>();

    static {
        diskTypes.add("ext2");
        diskTypes.add("ext3");
        diskTypes.add("ext4");
        diskTypes.add("xfs");
        diskTypes.add("btrfs");
        diskTypes.add("zfs");
        diskTypes.add("ntfs");

        tmpTypes.add("tmpfs");
        overlayTypes.add("overlay");
    }
}
