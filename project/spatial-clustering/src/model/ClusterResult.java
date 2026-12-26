package model;

import java.util.List;

public class ClusterResult {
    public final String algorithmName;
    public final String indexName;
    public final List<Point2D> points;
    public final int clusterCount;
    public final int outlierCount;
    public final long distanceComputations;
    public final long buildTimeNanos;
    public final long queryClusterTimeNanos;

    public ClusterResult(String algorithmName, String indexName, List<Point2D> points,
                         int clusterCount, int outlierCount, long distanceComputations,
                         long buildTimeNanos, long queryClusterTimeNanos) {
        this.algorithmName = algorithmName;
        this.indexName = indexName;
        this.points = points;
        this.clusterCount = clusterCount;
        this.outlierCount = outlierCount;
        this.distanceComputations = distanceComputations;
        this.buildTimeNanos = buildTimeNanos;
        this.queryClusterTimeNanos = queryClusterTimeNanos;
    }

    @Override
    public String toString() {
        return String.format("%-10s | %-12s | Clusters: %2d | Outliers: %4d | DistOps: %8d | Build: %6.2f ms | Run: %6.2f ms",
                algorithmName, indexName, clusterCount, outlierCount, distanceComputations,
                buildTimeNanos / 1_000_000.0, queryClusterTimeNanos / 1_000_000.0);
    }
}