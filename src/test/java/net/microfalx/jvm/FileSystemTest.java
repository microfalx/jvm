package net.microfalx.jvm;

import net.microfalx.jvm.model.FileSystem;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileSystemTest {

    @Test
    void realFileSystems() {
        assertFalse(create("/", "ext4", 100).isVirtual());
        assertFalse(create("/", "overlay", 100).isVirtual());
        assertFalse(create("/data", "xfs", 100).isVirtual());
        assertFalse(create("/mnt/share", "nfs4", 100).isVirtual());
        assertFalse(create("/etcd", "ext4", 100).isVirtual());
        assertFalse(create("C:\\", "NTFS", 100).isVirtual());
    }

    @Test
    void virtualFileSystems() {
        assertTrue(create("/etc", "ext4", 100).isVirtual());
        assertTrue(create("/etc/hosts", "ext4", 100).isVirtual());
        assertTrue(create("/dev/termination-log", "xfs", 100).isVirtual());
        assertTrue(create("/run", "tmpfs", 100).isVirtual());
        assertTrue(create("/snap/core/1", "squashfs", 100).isVirtual());
        assertTrue(create("D:\\", "", 0).isVirtual());
    }

    private FileSystem create(String mount, String type, long totalSpace) {
        FileSystem fileSystem = new FileSystem();
        fileSystem.setMount(mount);
        fileSystem.setTypeName(type);
        fileSystem.setType(FileSystem.Type.fromString(type));
        fileSystem.setTotalSpace(totalSpace);
        return fileSystem;
    }
}
