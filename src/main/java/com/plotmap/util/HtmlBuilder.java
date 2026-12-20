package com.plotmap.util;

import com.plotmap.model.PointData;

public final class HtmlBuilder {

    private HtmlBuilder() {
    }

    public static String buildDescription(PointData point) {

        return """
                <div style="font-family:Arial,sans-serif;
                            color:#0F172A;">

                    <h2 style="color:#1D4ED8;">
                        %s
                    </h2>

                    <table style="border-collapse:collapse;
                                  width:100%%;
                                  font-size:13px;">

                        %s
                        %s
                        %s
                        %s
                        %s
                        %s
                        %s
                        %s

                    </table>
                </div>
                """.formatted(

                escape(point.getName()),

                row("Name", point.getName()),
                row("Longitude", String.valueOf(point.getLongitude())),
                row("Latitude", String.valueOf(point.getLatitude())),
                row("Description", point.getDescription()),
                row("type", point.getType()),
                row("genre", point.getGenre()),
                row("info1", point.getInfo1()),
                row("info2", point.getInfo2())
        );
    }

    private static String row(String label, String value) {

        return """
                <tr>
                    <th style="padding:9px;
                               border:1px solid #E2E8F0;
                               background:#F1F5F9;
                               text-align:left;">%s</th>

                    <td style="padding:9px;
                               border:1px solid #E2E8F0;">%s</td>
                </tr>
                """.formatted(
                escape(label),
                escape(value)
        );
    }

    private static String escape(String value) {

        if (value == null) {
            return "";
        }

        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}