package net.microfalx.jvm;

import net.microfalx.jvm.model.Disk;
import net.microfalx.jvm.model.Server;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ServerCollectorTest {

    private ServerCollector collector;

    @BeforeEach
    public void setup() {
        collector = new ServerCollector();
    }

    @Test
    void collectMetadata() {
        collector.setMetadata(true);
        collectAndAssert();
    }

    @Test
    void collectAll() {
        collectAndAssert();
    }

    @Test
    void collectDisks() {
        // the host might not expose any physical disk (some containers), but the collection is always present
        Server server = collector.execute();
        assertNotNull(server.getDisks());
        for (Disk disk : server.getDisks()) {
            assertNotNull(disk.getId());
            assertNotNull(disk.getName());
            assertNotNull(disk.getPartitions());
        }
        assertEquals(server.getIoReadBytes(), server.getDisks().stream().mapToLong(Disk::getReadBytes).sum());
        assertEquals(server.getIoWriteBytes(), server.getDisks().stream().mapToLong(Disk::getWriteBytes).sum());
    }

    private void collectAndAssert() {
        Server server = collector.execute();
        for (int i = 0; i < 2; i++) {
            server = collector.execute();
        }
        assertNotNull(server);
    }

}