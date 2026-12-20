package com.plotmap;

import com.plotmap.util.KmlColorConverter;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class KmlColorConverterTest {

    @Test
    void convertsRed() {
        assertEquals(
                "ff0000ff",
                KmlColorConverter.toKmlColor("#FF0000")
        );
    }

    @Test
    void convertsGreen() {
        assertEquals(
                "ff00ff00",
                KmlColorConverter.toKmlColor("#00FF00")
        );
    }

    @Test
    void convertsBlue() {
        assertEquals(
                "ffff0000",
                KmlColorConverter.toKmlColor("#0000FF")
        );
    }

    @Test
    void rejectsInvalidColor() {

        assertThrows(
                IllegalArgumentException.class,
                () -> KmlColorConverter.toKmlColor("RED")
        );
    }
}