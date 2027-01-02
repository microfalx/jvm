package net.microfalx.jvm.model;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The model is published as JSON and Jackson 3 writes an enum with {@code toString()} (Jackson 2 used {@code name()}):
 * both must be the same, since the consumers match the names.
 */
class ModelEnumTest {

    @ParameterizedTest
    @ValueSource(classes = {MemoryPool.Type.class, BufferPool.Type.class, GarbageCollection.Type.class, FileSystem.Type.class})
    void toStringIsName(Class<? extends Enum<?>> type) {
        for (Enum<?> value : type.getEnumConstants()) {
            assertThat(value.toString()).isEqualTo(value.name());
        }
    }
}
