package com.plotmap;

import com.plotmap.model.PointData;
import com.plotmap.util.HtmlBuilder;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HtmlBuilderTest {

    @Test
    void generatesHtmlTable() {

        PointData point = new PointData(
                "École A",
                2.4310,
                6.3700,
                "École primaire",
                "Éducation",
                "Public",
                "350 élèves",
                "Actif"
        );

        String html = HtmlBuilder.buildDescription(point);

        assertTrue(html.contains("<table"));
        assertTrue(html.contains("</table>"));
        assertTrue(html.contains("École A"));
        assertTrue(html.contains("Longitude"));
        assertTrue(html.contains("Latitude"));
        assertTrue(html.contains("École primaire"));
        assertTrue(html.contains("Éducation"));
        assertTrue(html.contains("Public"));
        assertTrue(html.contains("350 élèves"));
        assertTrue(html.contains("Actif"));
    }

    @Test
    void includesAllEightFields() {

        PointData point = new PointData(
                "Centre B",
                2.4500,
                6.3800,
                "Centre médical",
                "Santé",
                "Privé",
                "25 lits",
                "Disponible"
        );

        String html = HtmlBuilder.buildDescription(point);

        String[] expectedFields = {
                "Name",
                "Longitude",
                "Latitude",
                "Description",
                "type",
                "genre",
                "info1",
                "info2"
        };

        for (String field : expectedFields) {

            assertTrue(
                    html.contains(">" + field + "<"),
                    "Champ manquant : " + field
            );
        }
    }

    @Test
    void escapesSpecialCharacters() {

        PointData point = new PointData(
                "École & Formation",
                2.4310,
                6.3700,
                "<Information>",
                "Éducation",
                "Public",
                "\"Exemple\"",
                "L'établissement"
        );

        String html = HtmlBuilder.buildDescription(point);

        assertTrue(html.contains("&amp;"));
        assertTrue(html.contains("&lt;Information&gt;"));
        assertTrue(html.contains("&quot;Exemple&quot;"));
        assertTrue(html.contains("&#39;"));
    }

    @Test
    void handlesEmptyOptionalFields() {

        PointData point = new PointData(
                "Point A",
                2.4310,
                6.3700,
                null,
                null,
                null,
                null,
                null
        );

        String html = HtmlBuilder.buildDescription(point);

        assertNotNull(html);
        assertTrue(html.contains("<table"));
        assertFalse(html.contains(">null<"));
    }
}