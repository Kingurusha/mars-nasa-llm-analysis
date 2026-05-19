package cz.cvut.fel.mars.servicedata.ingestion.etl.load;

import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.HashSet;
import java.util.Set;

@Component
public class ImageQualityValidator {

    private static final int MIN_WIDTH = 128;
    private static final int MIN_HEIGHT = 128;

    private static final double MIN_LUMINANCE_STDDEV = 3.0;
    private static final int MIN_UNIQUE_SAMPLE_COLORS = 8;

    public record ImageQualityResult(
            boolean valid,
            String reason,
            int width,
            int height,
            double luminanceStdDev,
            int uniqueSampleColors
    ) {
    }

    public ImageQualityResult validate(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return new ImageQualityResult(false, "EMPTY_IMAGE", 0, 0, 0, 0);
        }

        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));

            if (image == null) {
                return new ImageQualityResult(false, "UNSUPPORTED_IMAGE_FORMAT", 0, 0, 0, 0);
            }

            int width = image.getWidth();
            int height = image.getHeight();

            if (width < MIN_WIDTH || height < MIN_HEIGHT) {
                return new ImageQualityResult(false, "IMAGE_TOO_SMALL", width, height, 0, 0);
            }

            Stats stats = sampleStats(image);

            if (stats.uniqueColors < MIN_UNIQUE_SAMPLE_COLORS || stats.stddev < MIN_LUMINANCE_STDDEV) {
                return new ImageQualityResult(
                        false,
                        "LOW_VISUAL_VARIANCE",
                        width,
                        height,
                        stats.stddev,
                        stats.uniqueColors
                );
            }

            return new ImageQualityResult(
                    true,
                    "OK",
                    width,
                    height,
                    stats.stddev,
                    stats.uniqueColors
            );
        } catch (Exception e) {
            return new ImageQualityResult(false, "IMAGE_DECODE_FAILED", 0, 0, 0, 0);
        }
    }

    private Stats sampleStats(BufferedImage image) {
        int stepX = Math.max(1, image.getWidth() / 64);
        int stepY = Math.max(1, image.getHeight() / 64);

        long n = 0;
        double sum = 0;
        double sumSq = 0;

        Set<Integer> uniqueColors = new HashSet<>();

        for (int y = 0; y < image.getHeight(); y += stepY) {
            for (int x = 0; x < image.getWidth(); x += stepX) {
                int rgb = image.getRGB(x, y);

                int r = (rgb >> 16) & 0xff;
                int g = (rgb >> 8) & 0xff;
                int b = rgb & 0xff;

                double lum = 0.2126 * r + 0.7152 * g + 0.0722 * b;

                sum += lum;
                sumSq += lum * lum;

                uniqueColors.add(quantizeColor(r, g, b));
                n++;
            }
        }

        double safeN = Math.max(1, n);
        double mean = sum / safeN;
        double variance = Math.max(0, sumSq / safeN - mean * mean);

        return new Stats(Math.sqrt(variance), uniqueColors.size());
    }

    private int quantizeColor(int r, int g, int b) {
        int qr = r / 16;
        int qg = g / 16;
        int qb = b / 16;

        return (qr << 8) | (qg << 4) | qb;
    }

    private record Stats(double stddev, int uniqueColors) {
    }
}
