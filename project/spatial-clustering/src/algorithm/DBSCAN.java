package algorithm;

import index.SpatialIndex;
import model.ClusterResult;
import model.Point2D;
import java.util.*;

public class DBSCAN {
    public static ClusterResult run(List<Point2D> inputPoints, double eps, int minPts, SpatialIndex index) {
        List<Point2D> points = new ArrayList<>(inputPoints.size());
        for (Point2D p : inputPoints) points.add(p.copy());

        index.resetMetrics();
        long t0 = System.nanoTime();
        index.build(points);
        long tBuild = System.nanoTime() - t0;

        long t1 = System.nanoTime();
        int clusterId = 0;
        boolean[] inQueue = new boolean[points.size()];
        Map<Integer, Integer> idToIdx = new HashMap<>();
        for (int i = 0; i < points.size(); i++) idToIdx.put(points.get(i).id, i);

        for (Point2D p : points) {
            if (p.clusterId != Point2D.UNCLASSIFIED) continue;

            List<Point2D> neighbors = index.rangeQuery(p, eps);
            if (neighbors.size() < minPts) {
                p.clusterId = Point2D.NOISE;
                p.isOutlier = true;
                continue;
            }

            clusterId++;
            p.clusterId = clusterId;
            p.isOutlier = false;

            ArrayDeque<Point2D> queue = new ArrayDeque<>();
            for (Point2D nb : neighbors) {
                int idx = idToIdx.get(nb.id);
                if (nb.id != p.id && !inQueue[idx]) {
                    queue.add(nb);
                    inQueue[idx] = true;
                }
            }

            while (!queue.isEmpty()) {
                Point2D curr = queue.poll();
                if (curr.clusterId == Point2D.NOISE) {
                    curr.clusterId = clusterId;
                    curr.isOutlier = false;
                }
                if (curr.clusterId != Point2D.UNCLASSIFIED) continue;

                curr.clusterId = clusterId;
                curr.isOutlier = false;

                List<Point2D> currNeighbors = index.rangeQuery(curr, eps);
                if (currNeighbors.size() >= minPts) {
                    for (Point2D next : currNeighbors) {
                        int nextIdx = idToIdx.get(next.id);
                        if ((next.clusterId == Point2D.UNCLASSIFIED || next.clusterId == Point2D.NOISE) && !inQueue[nextIdx]) {
                            queue.add(next);
                            inQueue[nextIdx] = true;
                        }
                    }
                }
            }
        }
        long tRun = System.nanoTime() - t1;

        int outliers = 0;
        for (Point2D p : points) if (p.isOutlier) outliers++;

        return new ClusterResult("DBSCAN", index.getName(), points, clusterId, outliers,
                index.getDistanceComputations(), tBuild, tRun);
    }
}