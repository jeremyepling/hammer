package net.j40climb.hammer.client;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class HammerIconTest {
    @Test
    void guiKeepsTheSideViewWithTheHeadPointingUpAndRight() throws IOException {
        try (var model = getClass().getResourceAsStream("/assets/hammer/models/item/hammer.json")) {
            assertNotNull(model);
            var json = JsonParser.parseReader(new InputStreamReader(model, StandardCharsets.UTF_8)).getAsJsonObject();
            var rotation = json.getAsJsonObject("display").getAsJsonObject("gui").getAsJsonArray("rotation");
            var pose = new Quaternionf().rotationXYZ(
                    (float) Math.toRadians(rotation.get(0).getAsFloat()),
                    (float) Math.toRadians(rotation.get(1).getAsFloat()),
                    (float) Math.toRadians(rotation.get(2).getAsFloat()));

            // Local +Y runs from the grip to the head. The original broad face looks along -X.
            var shaft = pose.transform(new Vector3f(0, 1, 0));
            assertEquals(Math.sqrt(0.5), shaft.x, 1e-5);
            assertEquals(Math.sqrt(0.5), shaft.y, 1e-5);
            assertEquals(1, pose.transform(new Vector3f(-1, 0, 0)).z, 1e-5);
        }
    }
}
