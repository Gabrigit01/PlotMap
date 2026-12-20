package com.plotmap;

import com.plotmap.model.StyleConfig;
import com.plotmap.service.StyleManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class DefaultMarkerTest {
    @TempDir Path directory;

    @Test void installsTransparentHighResolutionMarker() throws Exception {
        StyleManager manager = new StyleManager(directory);
        BufferedImage marker = ImageIO.read(manager.getStandardIcon().toFile());
        assertEquals(256, marker.getWidth());
        assertEquals(256, marker.getHeight());
        assertTrue(marker.getColorModel().hasAlpha());
        assertEquals(0, marker.getRGB(0, 0) >>> 24);
        assertEquals(manager.getStandardIcon(), manager.resolveIcon(manager.getDefaultStyle()));
    }

    @Test void updatesBuiltInMarkerWithoutChangingCustomPreferences() throws Exception {
        StyleManager manager = new StyleManager(directory);
        Path custom = manager.importIcon(manager.getStandardIcon());
        byte[] original = Files.readAllBytes(custom);
        manager.setDefaultStyle(new StyleConfig("", "", custom.toString(), "#FF0000", "#334155"));
        manager.saveStyles();
        Files.write(manager.getStandardIcon(), new byte[] {1, 2, 3});
        StyleManager restored = new StyleManager(directory);
        restored.loadStyles();
        assertEquals(256, ImageIO.read(restored.getStandardIcon().toFile()).getWidth());
        assertEquals(custom, restored.resolveIcon(restored.getDefaultStyle()));
        assertEquals("#FF0000", restored.getDefaultStyle().getIconColor());
        assertArrayEquals(original, Files.readAllBytes(custom));
    }

    @Test void blankIconUsesStandardMarker() throws Exception {
        StyleManager manager = new StyleManager(directory);
        manager.setDefaultStyle(new StyleConfig("", "", "", "#245EDB", "#334155"));
        manager.saveStyles();
        StyleManager restored = new StyleManager(directory);
        restored.loadStyles();
        assertEquals(restored.getStandardIcon(), restored.resolveIcon(restored.getDefaultStyle()));
    }
}
