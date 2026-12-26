package dynamic;

public class DynamicUpdateResult {
    public final String mode; // "FULL_RECOMPUTE" hoặc "LOCAL_UPDATE"
    public final String operation; // "INSERT" hoặc "DELETE"
    public final int totalPointsAfter;
    public final int affectedRegionSize;
    public final int clusterCount;
    public final int outlierCount;
    public final long distanceComputations;
    public final long elapsedNanos;

    public DynamicUpdateResult(String mode, String operation, int totalPointsAfter,
                               int affectedRegionSize, int clusterCount, int outlierCount,
                               long distanceComputations, long elapsedNanos) {
        this.mode = mode;
        this.operation = operation;
        this.totalPointsAfter = totalPointsAfter;
        this.affectedRegionSize = affectedRegionSize;
        this.clusterCount = clusterCount;
        this.outlierCount = outlierCount;
        this.distanceComputations = distanceComputations;
        this.elapsedNanos = elapsedNanos;
    }

    @Override
    public String toString() {
        return String.format("%-14s | %-6s | N=%5d | Affected=%4d | Clusters=%2d | Outliers=%4d | DistOps=%7d | Time=%6.2f ms",
                mode, operation, totalPointsAfter, affectedRegionSize, clusterCount, outlierCount,
                distanceComputations, elapsedNanos / 1_000_000.0);
    }
}