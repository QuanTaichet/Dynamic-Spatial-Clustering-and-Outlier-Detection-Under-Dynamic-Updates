package benchmark;

import algorithm.DBSCAN;
import algorithm.KMeansBaseline;
import dynamic.DynamicClusterEngine;
import dynamic.DynamicUpdateResult;
import generator.DatasetGenerator;
import index.KDTree;
import index.LinearIndex;
import index.SpatialGrid;
import index.SpatialIndex;
import model.ClusterResult;
import model.Point2D;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class BenchmarkRunner {

    public static void runStaticScalingBenchmark(String csvPath, int[] sizes, double eps, int minPts) throws IOException {
        try (PrintWriter out = new PrintWriter(new FileWriter(csvPath))) {
            out.println("N,Algorithm,Index,Clusters,Outliers,DistOps,BuildMs,RunMs,ApproxMemKB");

            for (int n : sizes) {
                List<Point2D> dataset = DatasetGenerator.concentricRingsWithNoise(n, 0.04, 1000L + n);

                SpatialIndex[] indices = {
                    new LinearIndex(),
                    new SpatialGrid(eps),
                    new KDTree()
                };

                for (SpatialIndex idx : indices) {
                    // Warm-up nhẹ ở size nhỏ để giảm nhiễu JIT
                    if (n <= 2000) {
                        DBSCAN.run(dataset, eps, minPts, idx);
                    }
                    ClusterResult res = DBSCAN.run(dataset, eps, minPts, idx);
                    double buildMs = res.buildTimeNanos / 1_000_000.0;
                    double runMs = res.queryClusterTimeNanos / 1_000_000.0;
                    long approxMemKB = estimateIndexMemoryKB(idx.getName(), n);

                    out.printf(Locale.US, "%d,DBSCAN,%s,%d,%d,%d,%.4f,%.4f,%d%n",
                            n, idx.getName(), res.clusterCount, res.outlierCount,
                            res.distanceComputations, buildMs, runMs, approxMemKB);
                }

                ClusterResult km = KMeansBaseline.run(dataset, 3, 100, 1.5, 42L);
                out.printf(Locale.US, "%d,KMeans++,Centroid,%d,%d,%d,%.4f,%.4f,%d%n",
                        n, km.clusterCount, km.outlierCount, km.distanceComputations,
                        km.buildTimeNanos / 1_000_000.0, km.queryClusterTimeNanos / 1_000_000.0,
                        estimateIndexMemoryKB("Centroid", n));
            }
        }
    }

    public static void runDynamicUpdateBenchmark(String csvPath, int baseN, int updatesCount, double eps, int minPts) throws IOException {
        try (PrintWriter out = new PrintWriter(new FileWriter(csvPath))) {
            out.println("Step,Operation,Mode,Index,TotalPoints,AffectedPoints,Clusters,Outliers,DistOps,ElapsedMs");

            List<Point2D> initial = DatasetGenerator.concentricRingsWithNoise(baseN, 0.04, 2026L);
            String[] indexNames = {"SpatialGrid", "KDTree"};

            for (String idxName : indexNames) {
                SpatialIndex fullIdx = createIndex(idxName, eps);
                SpatialIndex localIdx = createIndex(idxName, eps);

                DynamicClusterEngine fullEngine = new DynamicClusterEngine(eps, minPts, fullIdx);
                DynamicClusterEngine localEngine = new DynamicClusterEngine(eps, minPts, localIdx);

                fullEngine.fullRecompute(initial);
                localEngine.fullRecompute(initial);

                Random rand = new Random(999L);
                for (int step = 1; step <= updatesCount; step++) {
                    boolean isInsert = (step % 2 == 1) || fullEngine.getPoints().size() <= 20;
                    double x = rand.nextDouble() * 10.0;
                    double y = rand.nextDouble() * 10.0;

                    DynamicUpdateResult rFull = isInsert
                            ? fullEngine.insertPoint(x, y, false)
                            : fullEngine.deleteNearestPoint(x, y, false);

                    DynamicUpdateResult rLocal = isInsert
                            ? localEngine.insertPoint(x, y, true)
                            : localEngine.deleteNearestPoint(x, y, true);

                    out.printf(Locale.US, "%d,%s,FULL_RECOMPUTE,%s,%d,%d,%d,%d,%d,%.4f%n",
                            step, rFull.operation, idxName, rFull.totalPointsAfter, rFull.affectedRegionSize,
                            rFull.clusterCount, rFull.outlierCount, rFull.distanceComputations,
                            rFull.elapsedNanos / 1_000_000.0);

                    out.printf(Locale.US, "%d,%s,LOCAL_UPDATE,%s,%d,%d,%d,%d,%d,%.4f%n",
                            step, rLocal.operation, idxName, rLocal.totalPointsAfter, rLocal.affectedRegionSize,
                            rLocal.clusterCount, rLocal.outlierCount, rLocal.distanceComputations,
                            rLocal.elapsedNanos / 1_000_000.0);
                }
            }
        }
    }

    private static SpatialIndex createIndex(String name, double eps) {
        if ("KDTree".equals(name)) return new KDTree();
        return new SpatialGrid(eps);
    }

    // Ước lượng bộ nhớ tham chiếu theo số phần tử (bytes/node xấp xỉ)
    private static long estimateIndexMemoryKB(String indexName, int n) {
        long bytes;
        switch (indexName) {
            case "KDTree":
                bytes = n * 64L; // node object + pointers + fields
                break;
            case "SpatialGrid":
                bytes = n * 48L + (n / 4L) * 32L; // bucket entries + hash map overhead
                break;
            default:
                bytes = n * 32L;
                break;
        }
        return Math.max(1L, bytes / 1024L);
    }
}