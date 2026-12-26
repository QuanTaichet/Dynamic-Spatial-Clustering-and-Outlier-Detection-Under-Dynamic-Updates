package index;

import model.Point2D;
import java.util.ArrayList;
import java.util.List;

public class LinearIndex implements SpatialIndex {
    private List<Point2D> points = new ArrayList<>();
    private long distanceOps = 0;

    @Override
    public String getName() { return "LinearScan"; }

    @Override
    public void build(List<Point2D> points) {
        this.points = points;
    }

    @Override
    public List<Point2D> rangeQuery(Point2D target, double eps) {
        List<Point2D> result = new ArrayList<>();
        double epsSq = eps * eps;
        for (Point2D p : points) {
            distanceOps++;
            if (target.distanceSquaredTo(p) <= epsSq) {
                result.add(p);
            }
        }
        return result;
    }

    @Override
    public long getDistanceComputations() { return distanceOps; }

    @Override
    public void resetMetrics() { distanceOps = 0; }
}