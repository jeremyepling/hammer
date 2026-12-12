package net.j40climb.florafauna_hammer.common.item.abilities.data;

import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ThrowableAbilityDataTest {
    @ParameterizedTest
    @ValueSource(floats = {0.0f, -2.0f, Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY})
    void invalidReturnSpeedsUseTheDefaultOnConstructionSaveAndWire(float speed) {
        var expected = ThrowableAbilityData.DEFAULT.withBreakBlocks(true).withMaxRange(12.0f);
        assertEquals(expected, expected.withReturnSpeed(speed));

        var saved = ThrowableAbilityData.CODEC.encodeStart(JsonOps.INSTANCE, expected).getOrThrow().getAsJsonObject();
        saved.addProperty("returnSpeed", speed);
        assertEquals(expected, ThrowableAbilityData.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow());

        var buffer = Unpooled.buffer();
        try {
            ThrowableAbilityData.STREAM_CODEC.encode(buffer, expected);
            // Simulate an older sender whose record constructor accepted an invalid speed.
            buffer.setFloat(buffer.writerIndex() - Float.BYTES, speed);
            assertEquals(expected, ThrowableAbilityData.STREAM_CODEC.decode(buffer));
            assertEquals(0, buffer.readableBytes());
        } finally {
            buffer.release();
        }
    }

    @Test
    void missingSpeedLoadsWithDefaultAndValidCustomSpeedSurvives() {
        var custom = ThrowableAbilityData.DEFAULT.withReturnSpeed(0.75f);
        var saved = ThrowableAbilityData.CODEC.encodeStart(JsonOps.INSTANCE, custom).getOrThrow().getAsJsonObject();
        assertEquals(custom, ThrowableAbilityData.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow());

        saved.remove("returnSpeed");
        assertEquals(ThrowableAbilityData.DEFAULT, ThrowableAbilityData.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow());
    }
}
