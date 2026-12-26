import algorithm.DBSCAN;
import algorithm.KMeansBaseline;
import benchmark.BenchmarkRunner;
import dynamic.DynamicClusterEngine;
import dynamic.DynamicUpdateResult;
import generator.DatasetGenerator;
import index.KDTree;
import index.LinearIndex;
import index.SpatialGrid;
import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Scanner;
import javax.swing.SwingUtilities;
import model.ClusterResult;
import model.Point2D;
import ui.SpatialClusteringGUI;

public class Main {
    private static final double DEFAULT_EPS = 0.45;
    private static final int DEFAULT_MIN_PTS = 6;

    public static void main(String[] args) {
        if (args.length > 0) {
            dispatchMode(args[0].toLowerCase(), false);
            return;
        }

        Scanner scanner = new Scanner(System.in);
        System.out.println("============================================================");
        System.out.println("  DYNAMIC SPATIAL CLUSTERING & OUTLIER DETECTION (DSA)");
        System.out.println("============================================================");
        System.out.println("1. Correctness & Edge Cases Check");
        System.out.println("2. Dynamic Update Demo + Swing GUI");
        System.out.println("3. Run Benchmarks & Export CSV");
        System.out.println("4. Run All (1 -> 3 -> 2 GUI)");
        System.out.print("Select option [1-4] (default 4): ");

        String choice = scanner.hasNextLine() ? scanner.nextLine().trim() : "4";
        if (choice.isEmpty()) {
            choice = "4";
        }

        switch (choice) {
            case "1":
                runWeek1Correctness();
                break;
            case "2":
                runWeek2DynamicAndGui();
                break;
            case "3":
                runWeek3Benchmarks();
                break;
            case "4":
            default:
                runWeek1Correctness();
                System.out.println();
                runWeek3Benchmarks();
                System.out.println();
                runWeek2DynamicAndGui();
                break;
        }
    }

    private static void dispatchMode(String mode, boolean launchGui) {
        switch (mode) {
            case "1":
                runWeek1Correctness();
                break;
            case "2":
                runWeek2DynamicAndGui();
                break;
            case "3":
                runWeek3Benchmarks();
                break;
            default:
                runWeek1Correctness();
                runWeek3Benchmarks();
                if (launchGui) {
                    runWeek2DynamicAndGui();
                }
                break;
        }
    }

    public static void runWeek1Correctness() {
        System.out.println("=== CORRECTNESS & PERFORMANCE CHECK (N = 2000) ===");
        List<Point2D> rings = DatasetGenerator.concentricRingsWithNoise(2000, 0.03, 42);

        ClusterResult resLinear = DBSCAN.run(rings, DEFAULT_EPS, DEFAULT_MIN_PTS, new LinearIndex());
        ClusterResult resGrid = DBSCAN.run(rings, DEFAULT_EPS, DEFAULT_MIN_PTS, new SpatialGrid(DEFAULT_EPS));
        ClusterResult resKd = DBSCAN.run(rings, DEFAULT_EPS, DEFAULT_MIN_PTS, new KDTree());
        ClusterResult resKMeans = KMeansBaseline.run(rings, 3, 100, 1.5, 42);

        System.out.println(resLinear);
        System.out.println(resGrid);
        System.out.println(resKd);
        System.out.println(resKMeans);

        assertSameClustering(resLinear, resGrid);
        assertSameClustering(resLinear, resKd);
        System.out.println("-> PASS: LinearScan, SpatialGrid, and KD-Tree produced identical clustering.");

        System.out.println("=== [WEEK 1] EDGE CASES CHECK ===");
        System.out.println("Empty dataset : " + DBSCAN.run(Collections.emptyList(), DEFAULT_EPS, DEFAULT_MIN_PTS, new KDTree()));
        System.out.println("Single point  : " + DBSCAN.run(List.of(new Point2D(1, 5, 5)), DEFAULT_EPS, DEFAULT_MIN_PTS, new SpatialGrid(DEFAULT_EPS)));
        System.out.println("Duplicates    : " + DBSCAN.run(DatasetGenerator.duplicatePoints(10, 3.0, 3.0), DEFAULT_EPS, DEFAULT_MIN_PTS, new KDTree()));
        System.out.println("eps = 0       : " + DBSCAN.run(rings.subList(0, 50), 0.0, DEFAULT_MIN_PTS, new KDTree()));
    }

    public static void runWeek2DynamicAndGui() {
        System.out.println("=== DYNAMIC INSERT COMPARISON (FULL_RECOMPUTE vs LOCAL_UPDATE) ===");
        List<Point2D> initial = DatasetGenerator.concentricRingsWithNoise(2000, 0.04, 42);

        DynamicClusterEngine fullEngine = new DynamicClusterEngine(DEFAULT_EPS, DEFAULT_MIN_PTS, new SpatialGrid(DEFAULT_EPS));
        DynamicClusterEngine localEngine = new DynamicClusterEngine(DEFAULT_EPS, DEFAULT_MIN_PTS, new SpatialGrid(DEFAULT_EPS));
        fullEngine.fullRecompute(initial);
        localEngine.fullRecompute(initial);

        for (int i = 0; i < 5; i++) {
            double x = 2.0 + i * 1.2;
            double y = 3.0 + i * 0.8;
            DynamicUpdateResult rFull = fullEngine.insertPoint(x, y, false);
            DynamicUpdateResult rLocal = localEngine.insertPoint(x, y, true);
            System.out.println(rFull);
            System.out.println(rLocal);
        }

        System.out.println("-> Launching Swing GUI...");
        SwingUtilities.invokeLater(() -> new SpatialClusteringGUI().setVisible(true));
    }

    public static void runWeek3Benchmarks() {
        System.out.println("=== RUNNING BENCHMARKS & EXPORTING CSV ===");
        File outDir = new File("results");
        if (!outDir.exists()) {
            outDir.mkdirs();
        }

        int[] sizes = {500, 2000, 5000, 10000};
        try {
            BenchmarkRunner.runStaticScalingBenchmark("results/static_scaling.csv", sizes, DEFAULT_EPS, DEFAULT_MIN_PTS);
            BenchmarkRunner.runDynamicUpdateBenchmark("results/dynamic_updates.csv", 3000, 40, DEFAULT_EPS, DEFAULT_MIN_PTS);
            System.out.println("-> Done! CSV files saved in ./results/static_scaling.csv and ./results/dynamic_updates.csv");
        } catch (IOException e) {
            System.err.println("Benchmark IO error: " + e.getMessage());
        }
    }

    private static void assertSameClustering(ClusterResult a, ClusterResult b) {
        if (a.clusterCount != b.clusterCount || a.outlierCount != b.outlierCount) {
            throw new AssertionError("Mismatch between " + a.indexName + " and " + b.indexName);
        }
        for (int i = 0; i < a.points.size(); i++) {
            Point2D p1 = a.points.get(i);
            Point2D p2 = b.points.get(i);
            if (p1.clusterId != p2.clusterId || p1.isOutlier != p2.isOutlier) {
                throw new AssertionError("Point mismatch at id=" + p1.id);
            }
        }
    }
}