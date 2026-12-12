package net.j40climb.hammer.common.item.abilities.menu;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WheelIconTest {
    @Test
    void iconsGrowWithTheWheelAndEveryFaceStaysNeutral() {
        assertEquals(16, WheelContent.iconSize(75));
        assertEquals(20, WheelContent.iconSize(90));
        assertEquals(24, WheelContent.iconSize(135));
        for (int color : new int[] { WheelContent.face(false, false, false),
                WheelContent.face(true, false, false), WheelContent.face(true, true, false),
                WheelContent.face(true, false, true) }) {
            assertEquals(color & 255, (color >>> 8) & 255);
            assertEquals(color & 255, (color >>> 16) & 255);
        }
    }

    @Test
    void allWheelChoicesHaveDistinctPixelArt() throws IOException {
        Set<List<Integer>> images = new HashSet<>();
        for (var icon : WheelIcon.values()) {
            String file = "/assets/hammer/" + icon.texture.getPath();
            try (var data = WheelIconTest.class.getResourceAsStream(file)) {
                assertNotNull(data, file);
                var image = ImageIO.read(data);
                assertEquals(16, image.getWidth(), file);
                assertEquals(16, image.getHeight(), file);
                var pixels = Arrays.stream(image.getRGB(0, 0, 16, 16, null, 0, 16)).boxed().toList();
                assertTrue(pixels.stream().anyMatch(p -> (p >>> 24) == 0), file);
                assertTrue(pixels.stream().anyMatch(p -> (p >>> 24) == 255), file);
                assertTrue(images.add(pixels), "Duplicate artwork for " + icon);
            }
        }
    }
}
