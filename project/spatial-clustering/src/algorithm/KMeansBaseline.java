package algorithm;

import model.ClusterResult;
import model.Point2D;
import java.util.*;

public class KMeansBaseline {
    public static ClusterResult run(List<Point2D> inputPoints, int k, int maxIter, double outlierThreshold, long seed) {
        List<Point2D> points = new ArrayList<>(inputPoints.size());
        for (Point2D p : inputPoints) points.add(p.copy());

        if (points.isEmpty() || k <= 0) {
            return new ClusterResult("KMeans++", "Centroid", points, 0, 0, 0, 0, 0);
        }
        k = Math.min(k, points.size());
        Random rand = new Random(seed);
        long distOps = 0;

        long t0 = System.nanoTime();
        // Khởi tạo tâm kiểu K-Means++
        double[] cx = new double[k];
        double[] cy = new double[k];
        Point2D first = points.get(rand.nextInt(points.size()));
        cx[0] = first.x;
        cy[0] = first.y;

        double[] minDistSq = new double[points.size()];
        for (int c = 1; c < k; c++) {
            double total = 0;
            for (int i = 0; i < points.size(); i++) {
                Point2D p = points.get(i);
                double best = Double.MAX_VALUE;
                for (int j = 0; j < c; j++) {
                    distOps++;
                    double d = (p.x - cx[j]) * (p.x - cx[j]) + (p.y - cy[j]) * (p.y - cy[j]);
                    if (d < best) best = d;
                }
                minDistSq[i] = best;
                total += best;
            }
            if (total == 0) {
                Point2D fallback = points.get(rand.nextInt(points.size()));
                cx[c] = fallback.x;
                cy[c] = fallback.y;
            } else {
                double r = rand.nextDouble() * total;
                double acc = 0;
                for (int i = 0; i < points.size(); i++) {
                    acc += minDistSq[i];
                    if (acc >= r) {
                        cx[c] = points.get(i).x;
                        cy[c] = points.get(i).y;
                        break;
                    }
                }
            }
        }
        long tBuild = System.nanoTime() - t0;

        long t1 = System.nanoTime();
        for (int iter = 0; iter < maxIter; iter++) {
            boolean changed = false;
            double[] sumX = new double[k];
            double[] sumY = new double[k];
            int[] count = new int[k];

            for (Point2D p : points) {
                int bestCluster = 0;
                double bestDist = Double.MAX_VALUE;
                for (int j = 0; j < k; j++) {
                    distOps++;
                    double d = (p.x - cx[j]) * (p.x - cx[j]) + (p.y - cy[j]) * (p.y - cy[j]);
                    if (d < bestDist) {
                        bestDist = d;
                        bestCluster = j;
                    }
                }
                int label = bestCluster + 1;
                if (p.clusterId != label) {
                    p.clusterId = label;
                    changed = true;
                }
                sumX[bestCluster] += p.x;
                sumY[bestCluster] += p.y;
                count[bestCluster]++;
            }

            for (int j = 0; j < k; j++) {
                if (count[j] > 0) {
                    cx[j] = sumX[j] / count[j];
                    cy[j] = sumY[j] / count[j];
                }
            }
            if (!changed) break;
        }

        // Gắn cờ outlier theo ngưỡng khoảng cách tới tâm cụm
        int outliers = 0;
        double threshSq = outlierThreshold * outlierThreshold;
        for (Point2D p : points) {
            int j = p.clusterId - 1;
            distOps++;
            double d = (p.x - cx[j]) * (p.x - cx[j]) + (p.y - cy[j]) * (p.y - cy[j]);
            if (d > threshSq) {
                p.isOutlier = true;
                outliers++;
            }
        }
        long tRun = System.nanoTime() - t1;

        return new ClusterResult("KMeans++", "Centroid", points, k, outliers, distOps, tBuild, tRun);
    }
}