package index;

import model.Point2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class KDTree implements SpatialIndex {
    private static class Node {
        Point2D point;
        Node left, right;
        int axis; // 0 = x, 1 = y

        Node(Point2D point, int axis) {
            this.point = point;
            this.axis = axis;
        }
    }

    private Node root;
    private long distanceOps = 0;

    @Override
    public String getName() { return "KD-Tree"; }

    @Override
    public void build(List<Point2D> points) {
        List<Point2D> copy = new ArrayList<>(points);
        root = buildRecursive(copy, 0, copy.size() - 1, 0);
    }

    private Node buildRecursive(List<Point2D> pts, int left, int right, int depth) {
        if (left > right) return null;
        int axis = depth % 2;
        int mid = left + (right - left) / 2;

        pts.subList(left, right + 1).sort(
            axis == 0 ? Comparator.comparingDouble(p -> p.x) : Comparator.comparingDouble(p -> p.y)
        );

        Node node = new Node(pts.get(mid), axis);
        node.left = buildRecursive(pts, left, mid - 1, depth + 1);
        node.right = buildRecursive(pts, mid + 1, right, depth + 1);
        return node;
    }

    @Override
    public List<Point2D> rangeQuery(Point2D target, double eps) {
        List<Point2D> result = new ArrayList<>();
        if (root == null || eps < 0) return result;
        searchRecursive(root, target, eps, eps * eps, result);
        return result;
    }

    private void searchRecursive(Node node, Point2D target, double eps, double epsSq, List<Point2D> result) {
        if (node == null) return;

        distanceOps++;
        if (target.distanceSquaredTo(node.point) <= epsSq) {
            result.add(node.point);
        }

        double diff = (node.axis == 0) ? (target.x - node.point.x) : (target.y - node.point.y);
        Node first = (diff <= 0) ? node.left : node.right;
        Node second = (diff <= 0) ? node.right : node.left;

        searchRecursive(first, target, eps, epsSq, result);
        if (Math.abs(diff) <= eps) {
            searchRecursive(second, target, eps, epsSq, result);
        }
    }

    @Override
    public long getDistanceComputations() { return distanceOps; }

    @Override
    public void resetMetrics() { distanceOps = 0; }
}