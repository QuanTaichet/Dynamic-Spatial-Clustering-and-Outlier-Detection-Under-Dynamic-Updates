package index;

import model.Point2D;
import java.util.List;

public interface SpatialIndex {
    String getName();
    void build(List<Point2D> points);
    List<Point2D> rangeQuery(Point2D target, double eps);
    long getDistanceComputations();
    void resetMetrics();
}