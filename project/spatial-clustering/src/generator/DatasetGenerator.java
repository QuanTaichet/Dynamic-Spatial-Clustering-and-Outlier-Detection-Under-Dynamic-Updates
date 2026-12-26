package generator;

import model.Point2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class DatasetGenerator {
    // Kịch bản 1: 3 vòng đồng tâm + điểm nhiễu (giống biểu đồ đối chiếu)
    public static List<Point2D> concentricRingsWithNoise(int totalPoints, double noiseRatio, long seed) {
        Random rand = new Random(seed);
        List<Point2D> pts = new ArrayList<>();
        int noiseCount = (int) (totalPoints * noiseRatio);
        int ringPoints = (totalPoints - noiseCount) / 3;
        int id = 1;

        double[] radii = {0.5, 2.3, 4.5};
        double[] spreads = {0.25, 0.22, 0.15};

        for (int r = 0; r < 3; r++) {
            for (int i = 0; i < ringPoints; i++) {
                double angle = rand.nextDouble() * 2 * Math.PI;
                double rad = (r == 0)
                        ? rand.nextDouble() * radii[r]
                        : radii[r] + rand.nextGaussian() * spreads[r];
                pts.add(new Point2D(id++, 5.0 + rad * Math.cos(angle), 5.0 + rad * Math.sin(angle)));
            }
        }

        while (pts.size() < totalPoints) {
            pts.add(new Point2D(id++, rand.nextDouble() * 10.0, rand.nextDouble() * 10.0));
        }
        return pts;
    }

    // Kịch bản 2: Ca biên trùng tọa độ
    public static List<Point2D> duplicatePoints(int count, double x, double y) {
        List<Point2D> pts = new ArrayList<>();
        for (int i = 1; i <= count; i++) pts.add(new Point2D(i, x, y));
        return pts;
    }
}