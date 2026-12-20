package com.plotmap;

import com.plotmap.model.PointData;
import com.plotmap.model.StyleConfig;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DomainModelTest {

    private PointData createPoint() {

        return new PointData(
                "Établissement scolaire",
                2.4310,
                6.3700,
                "École primaire",
                "Éducation",
                "Public",
                "350 élèves",
                "Actif"
        );
    }

    @Test
    void createsValidPoint() {

        PointData point = createPoint();

        assertEquals(
                "Établissement scolaire",
                point.getName()
        );

        assertEquals(2.4310, point.getLongitude(), 0.000001);

        assertEquals(6.3700, point.getLatitude(), 0.000001);

        assertEquals("École primaire", point.getDescription());
        assertEquals("Éducation", point.getType());
        assertEquals("Public", point.getGenre());
        assertEquals("350 élèves", point.getInfo1());
        assertEquals("Actif", point.getInfo2());
    }

    @Test
    void rejectsEmptyName() {

        PointData point = createPoint();

        assertThrows(
                IllegalArgumentException.class,
                () -> point.setName(" ")
        );
    }

    @Test
    void rejectsNullName() {

        PointData point = createPoint();

        assertThrows(
                IllegalArgumentException.class,
                () -> point.setName(null)
        );
    }

    @Test
    void rejectsInvalidLongitude() {

        PointData point = createPoint();

        assertThrows(
                IllegalArgumentException.class,
                () -> point.setLongitude(181)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> point.setLongitude(-181)
        );
    }

    @Test
    void rejectsInvalidLatitude() {

        PointData point = createPoint();

        assertThrows(
                IllegalArgumentException.class,
                () -> point.setLatitude(91)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> point.setLatitude(-91)
        );
    }

    @Test
    void acceptsGeographicBoundaries() {

        PointData point = createPoint();

        point.setLongitude(180);
        point.setLatitude(90);

        assertEquals(180.0, point.getLongitude());
        assertEquals(90.0, point.getLatitude());

        point.setLongitude(-180);
        point.setLatitude(-90);

        assertEquals(-180.0, point.getLongitude());
        assertEquals(-90.0, point.getLatitude());
    }

    @Test
    void rejectsNonFiniteCoordinates() {

        PointData point = createPoint();

        assertThrows(
                IllegalArgumentException.class,
                () -> point.setLongitude(Double.NaN)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> point.setLatitude(
                        Double.POSITIVE_INFINITY
                )
        );
    }

    @Test
    void normalizesOptionalTextFields() {

        PointData point = createPoint();

        point.setDescription(null);
        point.setType(null);
        point.setGenre(null);
        point.setInfo1(null);
        point.setInfo2(null);

        assertEquals("", point.getDescription());
        assertEquals("", point.getType());
        assertEquals("", point.getGenre());
        assertEquals("", point.getInfo1());
        assertEquals("", point.getInfo2());
    }

    @Test
    void createsValidStyle() {

        StyleConfig style = new StyleConfig(
                "Éducation",
                "Public",
                "",
                "#2563EB",
                "#334155"
        );

        assertEquals("Éducation", style.getType());
        assertEquals("Public", style.getGenre());
        assertEquals("", style.getIconPath());
        assertEquals("#2563EB", style.getIconColor());
        assertEquals("#334155", style.getLabelColor());
    }

    @Test
    void normalizesColorFormat() {

        StyleConfig style = new StyleConfig(
                "Santé",
                "Privé",
                "",
                "#abcdef",
                "#aabbcc"
        );

        assertEquals("#ABCDEF", style.getIconColor());
        assertEquals("#AABBCC", style.getLabelColor());
    }

    @Test
    void rejectsInvalidIconColor() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new StyleConfig(
                        "Santé",
                        "Public",
                        "",
                        "BLUE",
                        "#FFFFFF"
                )
        );
    }

    @Test
    void rejectsInvalidLabelColor() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new StyleConfig(
                        "Santé",
                        "Public",
                        "",
                        "#FFFFFF",
                        "#XYZ123"
                )
        );
    }
}