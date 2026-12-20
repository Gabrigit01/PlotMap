package com.plotmap;

import com.plotmap.model.StyleConfig;
import com.plotmap.service.StyleManager;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.*;

class StyleManagerTest {

    @TempDir
    Path tempDir;

    @Test
    void findsMatchingStyle() throws Exception {

        StyleManager manager = new StyleManager(tempDir);

        StyleConfig style = new StyleConfig(
                "Éducation",
                "Public",
                "",
                "#FF0000",
                "#000000"
        );

        manager.addOrUpdateStyle(style);

        assertEquals(
                "#FF0000",
                manager.getStyle("Éducation", "Public")
                        .getIconColor()
        );
    }

    @Test
    void usesDefaultStyle() throws Exception {

        StyleManager manager = new StyleManager(tempDir);

        assertSame(
                manager.getDefaultStyle(),
                manager.getStyle("Inconnu", "Inconnu")
        );
    }

    @Test
    void savesAndRestoresPreferences() throws Exception {

        StyleManager manager = new StyleManager(tempDir);

        manager.addOrUpdateStyle(
                new StyleConfig(
                        "Santé",
                        "Privé",
                        "",
                        "#00FF00",
                        "#334155"
                )
        );

        manager.saveStyles();

        assertTrue(
                Files.exists(tempDir.resolve("styles.json"))
        );

        StyleManager restored = new StyleManager(tempDir);

        restored.loadStyles();

        assertEquals(
                "#00FF00",
                restored.getStyle("Santé", "Privé")
                        .getIconColor()
        );
    }

    @Test
    void normalizesStyleKeys() throws Exception {

        StyleManager manager = new StyleManager(tempDir);

        manager.addOrUpdateStyle(
                new StyleConfig(
                        "Santé",
                        "Public",
                        "",
                        "#DC2626",
                        "#000000"
                )
        );

        assertEquals(
                "#DC2626",
                manager.getStyle(" SANTÉ ", "public")
                        .getIconColor()
        );
    }
}