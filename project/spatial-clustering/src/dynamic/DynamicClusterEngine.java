package dynamic;

import algorithm.DBSCAN;
import index.SpatialIndex;
import model.ClusterResult;
import model.Point2D;
import java.util.*;

public class DynamicClusterEngine {
    private final List<Point2D> points = new ArrayList<>();
    private final double eps;
    private final int minPts;
    private final SpatialIndex index;
    private int nextId = 1;
    private int lastClusterCount = 0;
    private int lastOutlierCount = 0;

    public DynamicClusterEngine(double eps, int minPts, SpatialIndex index) {
        this.eps = eps;
        this.minPts = minPts;
        this.index = index;
    }

    public List<Point2D> getPoints() {
        return points;
    }

    public int getLastClusterCount() {
        return lastClusterCount;
    }

    public int getLastOutlierCount() {
        return lastOutlierCount;
    }

    public ClusterResult fullRecompute(List<Point2D> initialPoints) {
        points.clear();
        nextId = 1;
        for (Point2D p : initialPoints) {
            Point2D copy = new Point2D(nextId++, p.x, p.y);
            points.add(copy);
        }
        ClusterResult res = DBSCAN.run(points, eps, minPts, index);
        syncLabelsFromResult(res);
        return res;
    }

    public DynamicUpdateResult insertPoint(double x, double y, boolean useLocalUpdate) {
        long t0 = System.nanoTime();
        Point2D newPt = new Point2D(nextId++, x, y);
        points.add(newPt);

        if (!useLocalUpdate) {
            ClusterResult res = DBSCAN.run(points, eps, minPts, index);
            syncLabelsFromResult(res);
            long elapsed = System.nanoTime() - t0;
            return new DynamicUpdateResult("FULL_RECOMPUTE", "INSERT", points.size(),
                    points.size(), lastClusterCount, lastOutlierCount,
                    res.distanceComputations, elapsed);
        }

        // Cập nhật cục bộ trên vùng ảnh hưởng bán kính 2 * eps quanh điểm mới
        index.resetMetrics();
        index.build(points);
        List<Point2D> affected = index.rangeQuery(newPt, 2.0 * eps);
        long distOps = index.getDistanceComputations() + localRecluster(affected);
        recountClustersAndOutliers();

        long elapsed = System.nanoTime() - t0;
        return new DynamicUpdateResult("LOCAL_UPDATE", "INSERT", points.size(),
                affected.size(), lastClusterCount, lastOutlierCount, distOps, elapsed);
    }

    public DynamicUpdateResult deleteNearestPoint(double x, double y, boolean useLocalUpdate) {
        if (points.isEmpty()) {
            return new DynamicUpdateResult(useLocalUpdate ? "LOCAL_UPDATE" : "FULL_RECOMPUTE",
                    "DELETE", 0, 0, 0, 0, 0, 0);
        }

        long t0 = System.nanoTime();
        Point2D target = new Point2D(-1, x, y);
        Point2D nearest = points.get(0);
        double bestDist = target.distanceSquaredTo(nearest);
        long distOps = 1;

        for (int i = 1; i < points.size(); i++) {
            distOps++;
            double d = target.distanceSquaredTo(points.get(i));
            if (d < bestDist) {
                bestDist = d;
                nearest = points.get(i);
            }
        }
        points.remove(nearest);

        if (!useLocalUpdate) {
            ClusterResult res = DBSCAN.run(points, eps, minPts, index);
            syncLabelsFromResult(res);
            long elapsed = System.nanoTime() - t0;
            return new DynamicUpdateResult("FULL_RECOMPUTE", "DELETE", points.size(),
                    points.size(), lastClusterCount, lastOutlierCount,
                    distOps + res.distanceComputations, elapsed);
        }

        index.resetMetrics();
        index.build(points);
        List<Point2D> affected = index.rangeQuery(nearest, 2.0 * eps);
        distOps += index.getDistanceComputations() + localRecluster(affected);
        recountClustersAndOutliers();

        long elapsed = System.nanoTime() - t0;
        return new DynamicUpdateResult("LOCAL_UPDATE", "DELETE", points.size(),
                affected.size(), lastClusterCount, lastOutlierCount, distOps, elapsed);
    }

    private long localRecluster(List<Point2D> affected) {
        if (affected.isEmpty()) return 0;

        Set<Integer> affectedIds = new HashSet<>();
        int maxExistingCluster = 0;
        for (Point2D p : points) {
            if (p.clusterId > maxExistingCluster) maxExistingCluster = p.clusterId;
        }
        for (Point2D p : affected) {
            affectedIds.add(p.id);
            p.clusterId = Point2D.UNCLASSIFIED;
            p.isOutlier = false;
        }

        long ops = 0;
        int nextClusterId = maxExistingCluster + 1;
        Map<Integer, Boolean> visited = new HashMap<>();

        for (Point2D p : affected) {
            if (p.clusterId != Point2D.UNCLASSIFIED) continue;

            index.resetMetrics();
            List<Point2D> neighbors = index.rangeQuery(p, eps);
            ops += index.getDistanceComputations();

            if (neighbors.size() < minPts) {
                p.clusterId = Point2D.NOISE;
                p.isOutlier = true;
                continue;
            }

            int cid = nextClusterId++;
            p.clusterId = cid;
            p.isOutlier = false;
            ArrayDeque<Point2D> queue = new ArrayDeque<>();
            for (Point2D nb : neighbors) {
                if (nb.id != p.id && !Boolean.TRUE.equals(visited.get(nb.id))) {
                    queue.add(nb);
                    visited.put(nb.id, true);
                }
            }

            while (!queue.isEmpty()) {
                Point2D curr = queue.poll();
                if (!affectedIds.contains(curr.id) && curr.clusterId > 0) {
                    continue;
                }
                if (curr.clusterId == Point2D.NOISE) {
                    curr.clusterId = cid;
                    curr.isOutlier = false;
                }
                if (curr.clusterId == Point2D.UNCLASSIFIED) {
                    curr.clusterId = cid;
                    curr.isOutlier = false;
                    index.resetMetrics();
                    List<Point2D> currNb = index.rangeQuery(curr, eps);
                    ops += index.getDistanceComputations();
                    if (currNb.size() >= minPts) {
                        for (Point2D next : currNb) {
                            if (!Boolean.TRUE.equals(visited.get(next.id))) {
                                queue.add(next);
                                visited.put(next.id, true);
                            }
                        }
                    }
                }
            }
        }
        return ops;
    }

    private void syncLabelsFromResult(ClusterResult res) {
        Map<Integer, Point2D> map = new HashMap<>();
        for (Point2D p : res.points) map.put(p.id, p);
        for (Point2D p : points) {
            Point2D updated = map.get(p.id);
            if (updated != null) {
                p.clusterId = updated.clusterId;
                p.isOutlier = updated.isOutlier;
            }
        }
        lastClusterCount = res.clusterCount;
        lastOutlierCount = res.outlierCount;
    }

    private void recountClustersAndOutliers() {
        Set<Integer> clusterIds = new HashSet<>();
        int outliers = 0;
        for (Point2D p : points) {
            if (p.isOutlier || p.clusterId == Point2D.NOISE) {
                outliers++;
            } else if (p.clusterId > 0) {
                clusterIds.add(p.clusterId);
            }
        }
        lastClusterCount = clusterIds.size();
        lastOutlierCount = outliers;
    }
}