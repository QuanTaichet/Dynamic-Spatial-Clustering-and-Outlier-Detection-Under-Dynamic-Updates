package index;

import model.Point2D;
import java.util.*;

public class SpatialGrid implements SpatialIndex {
    private final double cellSize;
    private final Map<Long, List<Point2D>> grid = new HashMap<>();
    private long distanceOps = 0;

    public SpatialGrid(double cellSize) {
        if (cellSize <= 0) throw new IllegalArgumentException("cellSize must be > 0");
        this.cellSize = cellSize;
    }

    @Override
    public String getName() { return "SpatialGrid"; }

    private long encodeCell(int gx, int gy) {
        return (((long) gx) << 32) ^ (gy & 0xffffffffL);
    }

    @Override
    public void build(List<Point2D> points) {
        grid.clear();
        for (Point2D p : points) {
            int gx = (int) Math.floor(p.x / cellSize);
            int gy = (int) Math.floor(p.y / cellSize);
            grid.computeIfAbsent(encodeCell(gx, gy), k -> new ArrayList<>()).add(p);
        }
    }

    @Override
    public List<Point2D> rangeQuery(Point2D target, double eps) {
        List<Point2D> result = new ArrayList<>();
        if (eps < 0) return result;
        double epsSq = eps * eps;

        int minGx = (int) Math.floor((target.x - eps) / cellSize);
        int maxGx = (int) Math.floor((target.x + eps) / cellSize);
        int minGy = (int) Math.floor((target.y - eps) / cellSize);
        int maxGy = (int) Math.floor((target.y + eps) / cellSize);

        for (int gx = minGx; gx <= maxGx; gx++) {
            for (int gy = minGy; gy <= maxGy; gy++) {
                List<Point2D> bucket = grid.get(encodeCell(gx, gy));
                if (bucket == null) continue;
                for (Point2D p : bucket) {
                    distanceOps++;
                    if (target.distanceSquaredTo(p) <= epsSq) {
                        result.add(p);
                    }
                }
            }
        }
        return result;
    }

    @Override
    public long getDistanceComputations() { return distanceOps; }

    @Override
    public void resetMetrics() { distanceOps = 0; }
}