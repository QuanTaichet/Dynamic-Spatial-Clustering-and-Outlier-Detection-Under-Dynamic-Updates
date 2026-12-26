package model;

public class Point2D {
    public static final int UNCLASSIFIED = -2;
    public static final int NOISE = -1;

    public final int id;
    public final double x;
    public final double y;
    public int clusterId;
    public boolean isOutlier;

    public Point2D(int id, double x, double y) {
        this.id = id;
        this.x = x;
        this.y = y;
        this.clusterId = UNCLASSIFIED;
        this.isOutlier = false;
    }

    public Point2D copy() {
        return new Point2D(this.id, this.x, this.y);
    }

    public double distanceSquaredTo(Point2D other) {
        double dx = this.x - other.x;
        double dy = this.y - other.y;
        return dx * dx + dy * dy;
    }

    @Override
    public String toString() {
        return String.format("P%d(%.2f, %.2f) [C=%d, outlier=%b]", id, x, y, clusterId, isOutlier);
    }
}