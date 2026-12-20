import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

public class GenerateBranding {

    public static void main(String[] args) throws IOException {

        Path directory = Path.of(
                "src/main/resources/com/plotmap/images"
        );

        Files.createDirectories(directory);

        ImageIO.write(
                draw(512),
                "png",
                directory.resolve("logo.png").toFile()
        );

        ImageIO.write(
                draw(256),
                "png",
                directory.resolve("app-icon.png").toFile()
        );

        int[] sizes = {16, 24, 32, 48, 64, 128, 256};

        byte[][] frames = new byte[sizes.length][];

        int headerSize = 6 + 16 * sizes.length;

        int totalSize = headerSize;

        for (int i = 0; i < sizes.length; i++) {

            BufferedImage image = draw(sizes[i]);

            if (sizes[i] == 256) {

                ByteArrayOutputStream png =
                        new ByteArrayOutputStream();

                ImageIO.write(image, "png", png);

                frames[i] = png.toByteArray();

            } else {

                frames[i] = dib(image);
            }

            totalSize += frames[i].length;
        }

        ByteBuffer ico = ByteBuffer
                .allocate(totalSize)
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
                directory.resolve("app-icon.ico"),
                ico.array()
        );

        System.out.println(
                "Logo et icones crees : "
                        + directory.toAbsolutePath()
        );
    }

    private static BufferedImage draw(int size) {

        BufferedImage image = new BufferedImage(
                size,
                size,
                BufferedImage.TYPE_INT_ARGB
        );

        Graphics2D graphics = image.createGraphics();

        try {

            graphics.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            graphics.scale(
                    size / 256.0,
                    size / 256.0
            );

            graphics.setColor(
                    Color.decode("#2563EB")
            );

            graphics.fillRoundRect(
                    8, 8,
                    240, 240,
                    56, 56
            );

            Path2D pin = new Path2D.Double();

            pin.moveTo(128, 212);

            pin.curveTo(
                    110, 192,
                    53, 139,
                    53, 111
            );

            pin.curveTo(
                    53, 69,
                    86, 43,
                    128, 43
            );

            pin.curveTo(
                    170, 43,
                    203, 69,
                    203, 111
            );

            pin.curveTo(
                    203, 139,
                    146, 192,
                    128, 212
            );

            pin.closePath();

            graphics.setColor(Color.WHITE);

            graphics.fill(pin);

            graphics.setColor(
                    Color.decode("#1D4ED8")
            );

            for (int y = 82; y <= 116; y += 34) {

                for (int x = 96; x <= 130; x += 34) {

                    graphics.fillRoundRect(
                            x, y,
                            30, 30,
                            5, 5
                    );
                }
            }

        } finally {

            graphics.dispose();
        }

        return image;
    }

    private static byte[] dib(BufferedImage image) {

        int size = image.getWidth();

        int maskStride = ((size + 31) / 32) * 4;

        ByteBuffer data = ByteBuffer.allocate(
                40
                        + 4 * size * size
                        + maskStride * size
        ).order(ByteOrder.LITTLE_ENDIAN);

        data.putInt(40);
        data.putInt(size);
        data.putInt(size * 2);

        data.putShort((short) 1);
        data.putShort((short) 32);

        for (int i = 0; i < 6; i++) {

            data.putInt(0);
        }

        for (int y = size - 1; y >= 0; y--) {

            for (int x = 0; x < size; x++) {

                data.putInt(
                        image.getRGB(x, y)
                );
            }
        }

        for (int y = size - 1; y >= 0; y--) {

            byte[] mask = new byte[maskStride];

            for (int x = 0; x < size; x++) {

                if ((image.getRGB(x, y) >>> 24) == 0) {

                    mask[x / 8] |=
                            (byte) (0x80 >>> (x % 8));
                }
            }

            data.put(mask);
        }

        return data.array();
    }
}