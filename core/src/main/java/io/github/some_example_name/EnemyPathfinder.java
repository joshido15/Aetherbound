package io.github.some_example_name;

import com.badlogic.gdx.math.Vector2;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Small, collision-aware A* pathfinder used by chasing enemies.
 * It searches a local area around the enemy and returns walkable world-space
 * waypoints. Paths are intentionally local because enemies only chase nearby
 * players and recalculate as the player moves.
 */
final class EnemyPathfinder {

    private static final float GRID_STEP = 12f;
    private static final int SEARCH_RADIUS = 24;
    private static final int MAX_VISITED_NODES = 650;

    private static final int[][] DIRECTIONS = {
            { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 },
            { 1, 1 }, { 1, -1 }, { -1, 1 }, { -1, -1 }
    };

    private EnemyPathfinder() {
    }

    static List<Vector2> findPath(
            MapCollision collision,
            float startX,
            float startY,
            float targetX,
            float targetY) {

        if (collision == null) return Collections.emptyList();

        int startCellX = Math.round(startX / GRID_STEP);
        int startCellY = Math.round(startY / GRID_STEP);
        int targetCellX = Math.round(targetX / GRID_STEP);
        int targetCellY = Math.round(targetY / GRID_STEP);

        // Cache collision samples during this search. MapCollision builds temporary
        // polygons and nearby-triangle collections, so repeated checks are expensive.
        Map<Long, Boolean> walkabilityCache = new HashMap<>();

        // Choose a nearby walkable goal cell. The exact player cell can be
        // obstructed by a wall or a narrow collision edge.
        int goalX = targetCellX;
        int goalY = targetCellY;
        float bestGoalDistance = Float.MAX_VALUE;
        boolean foundGoal = false;

        for (int radius = 0; radius <= 4 && !foundGoal; radius++) {
            for (int offsetY = -radius; offsetY <= radius; offsetY++) {
                for (int offsetX = -radius; offsetX <= radius; offsetX++) {
                    if (Math.max(Math.abs(offsetX), Math.abs(offsetY)) != radius) {
                        continue;
                    }

                    int candidateX = targetCellX + offsetX;
                    int candidateY = targetCellY + offsetY;
                    float worldX = candidateX * GRID_STEP;
                    float worldY = candidateY * GRID_STEP;
                    if (!isWalkable(collision, candidateX, candidateY, walkabilityCache)) continue;

                    float dx = worldX - targetX;
                    float dy = worldY - targetY;
                    float distanceSquared = dx * dx + dy * dy;
                    if (distanceSquared < bestGoalDistance) {
                        bestGoalDistance = distanceSquared;
                        goalX = candidateX;
                        goalY = candidateY;
                        foundGoal = true;
                    }
                }
            }
        }

        if (!foundGoal || (startCellX == goalX && startCellY == goalY)) {
            return Collections.emptyList();
        }

        final int finalGoalX = goalX;
        final int finalGoalY = goalY;
        PriorityQueue<Node> open = new PriorityQueue<>(
                Comparator.comparingDouble(node -> node.f));
        Map<Long, Node> bestNodes = new HashMap<>();

        Node start = new Node(startCellX, startCellY, 0f,
                heuristic(startCellX, startCellY, goalX, goalY), null);
        open.add(start);
        bestNodes.put(key(startCellX, startCellY), start);

        Node reached = null;
        int visited = 0;

        while (!open.isEmpty() && visited < MAX_VISITED_NODES) {
            Node current = open.poll();
            if (current.closed) continue;
            current.closed = true;
            visited++;

            if (current.x == finalGoalX && current.y == finalGoalY) {
                reached = current;
                break;
            }

            for (int[] direction : DIRECTIONS) {
                int nextX = current.x + direction[0];
                int nextY = current.y + direction[1];

                if (Math.abs(nextX - startCellX) > SEARCH_RADIUS
                        || Math.abs(nextY - startCellY) > SEARCH_RADIUS) {
                    continue;
                }

                float worldX = nextX * GRID_STEP;
                float worldY = nextY * GRID_STEP;
                if (!isWalkable(collision, nextX, nextY, walkabilityCache)) continue;

                // Prevent diagonal movement through the corner of two walls.
                if (direction[0] != 0 && direction[1] != 0) {
                    if (!isWalkable(collision, current.x + direction[0], current.y, walkabilityCache)
                            || !isWalkable(collision, current.x, current.y + direction[1], walkabilityCache)) {
                        continue;
                    }
                }

                float stepCost = direction[0] != 0 && direction[1] != 0
                        ? 1.41421356f : 1f;
                float nextCost = current.g + stepCost;
                long nextKey = key(nextX, nextY);
                Node existing = bestNodes.get(nextKey);

                if (existing != null && nextCost >= existing.g) continue;

                Node next = new Node(
                        nextX,
                        nextY,
                        nextCost,
                        heuristic(nextX, nextY, goalX, goalY),
                        current);
                bestNodes.put(nextKey, next);
                open.add(next);
            }
        }

        if (reached == null) return Collections.emptyList();

        List<Vector2> path = new ArrayList<>();
        Node step = reached;
        while (step != null && step.parent != null) {
            path.add(new Vector2(
                    step.x * GRID_STEP,
                    step.y * GRID_STEP));
            step = step.parent;
        }
        Collections.reverse(path);
        return path;
    }

    private static boolean isWalkable(
            MapCollision collision,
            int cellX,
            int cellY,
            Map<Long, Boolean> cache) {
        long cellKey = key(cellX, cellY);
        Boolean cached = cache.get(cellKey);
        if (cached != null) return cached;

        boolean walkable = collision.canMoveSlimeTo(
                cellX * GRID_STEP,
                cellY * GRID_STEP);
        cache.put(cellKey, walkable);
        return walkable;
    }

    private static float heuristic(int x, int y, int goalX, int goalY) {
        int dx = Math.abs(goalX - x);
        int dy = Math.abs(goalY - y);
        int diagonal = Math.min(dx, dy);
        int straight = Math.max(dx, dy) - diagonal;
        return diagonal * 1.41421356f + straight;
    }

    private static long key(int x, int y) {
        return (((long) x) << 32) ^ (y & 0xffffffffL);
    }

    private static final class Node {
        final int x;
        final int y;
        final float g;
        final float f;
        final Node parent;
        boolean closed;

        Node(int x, int y, float g, float h, Node parent) {
            this.x = x;
            this.y = y;
            this.g = g;
            this.f = g + h;
            this.parent = parent;
        }
    }
}
