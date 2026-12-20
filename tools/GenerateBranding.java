import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

public final class GenerateBranding {

    private static final Color BLUE = Color.decode("#245EDB");

    private static final Path DIRECTORY = Path.of(
            "src/main/resources/com/plotmap/images"
    );

    private GenerateBranding() {
    }

    public static void main(String[] args) throws IOException {

        Files.createDirectories(DIRECTORY);

        ImageIO.write(
                render(1024),
                "png",
                DIRECTORY.resolve("logo.png").toFile()
        );

        ImageIO.write(
                render(256),
                "png",
                DIRECTORY.resolve("app-icon.png").toFile()
        );

        createIco();

        createSvg();

        System.out.println("Ressources graphiques generees.");

        System.out.println(DIRECTORY.toAbsolutePath());
    }

    private static BufferedImage render(int size) {

        int resolution = size * 3;

        BufferedImage canvas = new BufferedImage(
                resolution,
                resolution,
                BufferedImage.TYPE_INT_ARGB
        );

        Graphics2D g = canvas.createGraphics();

        g.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
        );

        g.scale(
                resolution / 256.0,
                resolution / 256.0
        );

        g.setColor(BLUE);

        g.fill(new RoundRectangle2D.Double(
                6, 6, 244, 244, 54, 54
        ));

        Path2D marker = new Path2D.Double();

        marker.moveTo(128, 214);

        marker.curveTo(
                111, 194,
                54, 143,
                54, 112
        );

        marker.curveTo(
                54, 71,
                87, 42,
                128, 42
        );

        marker.curveTo(
                169, 42,
                202, 71,
                202, 112
        );

        marker.curveTo(
                202, 143,
                145, 194,
                128, 214
        );

        marker.closePath();

        Area symbol = new Area(marker);

        for (int row = 0; row < 2; row++) {

            for (int column = 0; column < 2; column++) {

                Area cell = new Area(
                        new RoundRectangle2D.Double(
                                93 + column * 37,
                                79 + row * 37,
                                33,
                                33,
                                5,
                                5
                        )
                );

                symbol.subtract(cell);
            }
        }

        g.setColor(Color.WHITE);

        g.fill(symbol);

        g.dispose();

        BufferedImage output = new BufferedImage(
                size,
                size,
                BufferedImage.TYPE_INT_ARGB
        );

        Graphics2D resized = output.createGraphics();

        resized.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BICUBIC
        );

        resized.drawImage(
                canvas,
                0,
                0,
                size,
                size,
                null
        );

        resized.dispose();

        return output;
    }

    private static void createIco() throws IOException {

        int[] sizes = {
                16, 24, 32, 48, 64, 128, 256
        };

        byte[][] frames = new byte[sizes.length][];

        int headerSize = 6 + 16 * sizes.length;

        int totalSize = headerSize;

        for (int i = 0; i < sizes.length; i++) {

            BufferedImage image = render(sizes[i]);

            if (sizes[i] == 256) {

                ByteArrayOutputStream output =
                        new ByteArrayOutputStream();

                ImageIO.write(image, "png", output);

                frames[i] = output.toByteArray();

            } else {

                frames[i] = createBitmap(image);
            }

            totalSize += frames[i].length;
        }

        ByteBuffer ico = ByteBuffer.allocate(totalSize)
                .order(ByteOrder.LITTLE_ENDIAN);

        ico.putShort((short) 0);
        ico.putShort((short) 1);
        ico.putShort((short) sizes.length);

        int offset = headerSize;

        for (int i = 0; i < sizes.length; i++) {

            ico.put((byte) sizes[i]);
            ico.put((byte) sizes[i]);

            ico.put((byte) 0);
            ico.put((byte) 0);

            ico.putShort((short) 1);
            ico.putShort((short) 32);

            ico.putInt(frames[i].length);
            ico.putInt(offset);

            offset += frames[i].length;
        }

        for (byte[] frame : frames) {

            ico.put(frame);
        }

        Files.write(
                DIRECTORY.resolve("app-icon.ico"),
                ico.array()
        );
    }

    private static byte[] createBitmap(
            BufferedImage image
    ) {

        int size = image.getWidth();

        int stride = ((size + 31) / 32) * 4;

        ByteBuffer buffer = ByteBuffer.allocate(
                40 + size * size * 4 + stride * size
        ).order(ByteOrder.LITTLE_ENDIAN);

        buffer.putInt(40);
        buffer.putInt(size);
        buffer.putInt(size * 2);

        buffer.putShort((short) 1);
        buffer.putShort((short) 32);

        for (int i = 0; i < 6; i++) {

            buffer.putInt(0);
        }

        for (int y = size - 1; y >= 0; y--) {

            for (int x = 0; x < size; x++) {

                buffer.putInt(image.getRGB(x, y));
            }
        }

        for (int y = size - 1; y >= 0; y--) {

            byte[] mask = new byte[stride];

            for (int x = 0; x < size; x++) {

                if ((image.getRGB(x, y) >>> 24) == 0) {

                    mask[x / 8] |=
                            (byte) (128 >>> (x % 8));
                }
            }

            buffer.put(mask);
        }

        return buffer.array();
    }

    private static void createSvg() throws IOException {

        String svg = """
                <svg xmlns="http://www.w3.org/2000/svg"
                     viewBox="0 0 256 256">

                  <rect x="6" y="6" width="244" height="244"
                        rx="27" fill="#245EDB"/>

                  <defs>
                    <mask id="grid">
                      <rect width="256" height="256" fill="white"/>

                      <rect x="93" y="79" width="33" height="33"
                            rx="2.5" fill="black"/>

                      <rect x="130" y="79" width="33" height="33"
                            rx="2.5" fill="black"/>

                      <rect x="93" y="116" width="33" height="33"
                            rx="2.5" fill="black"/>

                      <rect x="130" y="116" width="33" height="33"
                            rx="2.5" fill="black"/>
                    </mask>
                  </defs>

                  <path fill="white" mask="url(#grid)"
                        d="M128 214
                           C111 194 54 143 54 112
                           C54 71 87 42 128 42
                           C169 42 202 71 202 112
                           C202 143 145 194 128 214 Z"/>
                </svg>
                """;

        Files.writeString(
                DIRECTORY.resolve("logo.svg"),
                svg,
                StandardCharsets.UTF_8
        );
    }
}