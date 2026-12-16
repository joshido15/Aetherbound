
package io.github.some_example_name;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.MapObjects;
import com.badlogic.gdx.maps.objects.EllipseMapObject;
import com.badlogic.gdx.maps.objects.PolygonMapObject;
import com.badlogic.gdx.maps.objects.RectangleMapObject;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TiledMapTile;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.badlogic.gdx.maps.tiled.objects.TiledMapTileMapObject;
import com.badlogic.gdx.math.EarClippingTriangulator;
import com.badlogic.gdx.math.Intersector;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Polygon;
import com.badlogic.gdx.utils.ShortArray;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.badlogic.gdx.math.Rectangle;

public class MapCollision {

    private static final int ELLIPSE_SEGMENTS = 24;
    private static final int PLAYER_OVAL_SEGMENTS = 32;

    private static final float PLAYER_OVAL_WIDTH = 9f;
    private static final float PLAYER_OVAL_HEIGHT = 10f;
    private static final float PLAYER_OVAL_OFFSET_Y = -5f;

    // Slime collision dimensions
    private static final float SLIME_OVAL_WIDTH = 20f;
    private static final float SLIME_OVAL_HEIGHT = 12f;
    private static final float SLIME_OVAL_OFFSET_Y = -26f;

    private final TiledMap map;
    private static final float COLLISION_GRID_CELL_SIZE = 64f;

    private final List<Polygon> solidTriangles = new ArrayList<>();
    private final List<Polygon> solidOutlines = new ArrayList<>();
    // Spatial buckets let movement checks inspect only triangles near the actor.
    private final Map<Long, List<Polygon>> collisionGrid = new HashMap<>();
    private final Map<Polygon, String> triangleLayers = new IdentityHashMap<>();
    // Triangles created from the same Tiled collision shape share one outline identity.
    private final Map<Polygon, Polygon> triangleShapes = new IdentityHashMap<>();
    private final Map<String, Map<Long, List<Polygon>>> tileCollisionTriangles = new HashMap<>();
    private final Map<String, Map<Long, List<Polygon>>> tileCollisionOutlines = new HashMap<>();
    private String currentLayerName;
    private Long currentTileCollisionKey;

    private final EarClippingTriangulator triangulator = new EarClippingTriangulator();

    public MapCollision(TiledMap map, String... layerNames) {
        this.map = map;
        boolean foundLayer = false;

        for (String layerName : layerNames) {
            currentLayerName = layerName;
            MapLayer layer = map.getLayers().get(layerName);
            if (layer == null) continue;
            foundLayer = true;

            if (layer instanceof TiledMapTileLayer) {
                processTileLayer((TiledMapTileLayer) layer);
                continue;
            }

            MapObjects objects = layer.getObjects();
            for (MapObject object : objects) {
                if (object instanceof TiledMapTileMapObject) {
                    processTileCollision((TiledMapTileMapObject) object);
                } else if (object instanceof PolygonMapObject) {
                    Polygon polygon = ((PolygonMapObject) object).getPolygon();
                    addPolygon(polygon.getVertices(), polygon.getX(), polygon.getY());
                } else if (object instanceof RectangleMapObject) {
                    processRectangle((RectangleMapObject) object);
                } else if (object instanceof EllipseMapObject) {
                    processEllipse((EllipseMapObject) object);
                }
            }
        }

        currentLayerName = null;

        if (!foundLayer) {
            throw new IllegalArgumentException(
                    "None of the collision layers were found: " + String.join(", ", layerNames));
        }
    }

    private void processTileLayer(TiledMapTileLayer layer) {
        float tileWidth = layer.getTileWidth();
        float tileHeight = layer.getTileHeight();

        for (int x = 0; x < layer.getWidth(); x++) {
            for (int y = 0; y < layer.getHeight(); y++) {
                TiledMapTileLayer.Cell cell = layer.getCell(x, y);
                if (cell == null || cell.getTile() == null) continue;

                TiledMapTile tile = cell.getTile();
                currentTileCollisionKey = (((long) x) << 32) ^ (y & 0xffffffffL);
                float tileX = x * tileWidth + layer.getRenderOffsetX() + tile.getOffsetX();
                // Terrain layers use the tile's bottom-left as the collision origin.
                // Background_Objects keeps the renderer-aligned origin used by the
                // tree/object collisions before the terrain-only alignment correction.
                float tileBaseY = "Background_Objects".equals(layer.getName())
                        ? (y + 1) * tileHeight
                        : y * tileHeight;
                float tileY = tileBaseY
                        - layer.getRenderOffsetY() + tile.getOffsetY();

                for (MapObject shape : tile.getObjects()) {
                    if (shape instanceof PolygonMapObject) {
                        Polygon polygon = ((PolygonMapObject) shape).getPolygon();

                        // TmxMapLoader flips the polygon object's origin Y, but leaves
                        // its local polygon points in Tiled's downward-positive coordinates.
                        // Negate local Y while keeping the already-converted object origin.
                        addTilePolygon(polygon, tileX, tileY);
                    } else if (shape instanceof RectangleMapObject) {
                        RectangleMapObject rectangle = (RectangleMapObject) shape;
                        // TmxMapLoader converts the source Tiled Y=-0.762278
                        // to runtime Y=5.4986773. Match the converted value so
                        // this one rectangle uses the correct rotation direction.
                        boolean fixTile1292Rectangle = tile.getId() == 7877
                                && Math.abs(rectangle.getRectangle().x - 8.788f) < 0.01f
                                && Math.abs(rectangle.getRectangle().y - 5.4986773f) < 0.01f;
                        processRectangle(rectangle, tileX, tileY, fixTile1292Rectangle);
                    } else if (shape instanceof EllipseMapObject) {
                        processEllipse((EllipseMapObject) shape, tileX, tileY);
                    }
                }
                currentTileCollisionKey = null;
            }
        }
    }

    // Remove the collision generated by one tile-layer cell after that tile is chopped.
    public void removeTileCollision(String layerName, int cellX, int cellY) {
        long key = (((long) cellX) << 32) ^ (cellY & 0xffffffffL);
        Map<Long, List<Polygon>> layerTriangles = tileCollisionTriangles.get(layerName);
        Map<Long, List<Polygon>> layerOutlines = tileCollisionOutlines.get(layerName);
        if (layerTriangles == null) return;

        List<Polygon> triangles = layerTriangles.remove(key);
        List<Polygon> outlines = layerOutlines == null ? null : layerOutlines.remove(key);
        if (triangles == null) return;

        solidTriangles.removeAll(triangles);
        for (Iterator<Map.Entry<Long, List<Polygon>>> iterator =
                collisionGrid.entrySet().iterator(); iterator.hasNext();) {
            Map.Entry<Long, List<Polygon>> entry = iterator.next();
            entry.getValue().removeAll(triangles);
            if (entry.getValue().isEmpty()) iterator.remove();
        }

        for (Polygon triangle : triangles) {
            triangleLayers.remove(triangle);
            triangleShapes.remove(triangle);
        }
        if (outlines != null) solidOutlines.removeAll(outlines);
    }

    // TILE COLLISION

    private void processTileCollision(TiledMapTileMapObject tileObject) {

        MapObjects shapes = tileObject.getTile().getObjects();

        float tileX = tileObject.getX();
        float tileY = tileObject.getY();

        for (MapObject shape : shapes) {

            if (shape instanceof PolygonMapObject) {

                Polygon polygon = ((PolygonMapObject) shape).getPolygon();

                addTilePolygon(polygon, tileX, tileY);

            } else if (shape instanceof RectangleMapObject) {

                processRectangle(
                        (RectangleMapObject) shape,
                        tileX,
                        tileY);

            } else if (shape instanceof EllipseMapObject) {

                processEllipse(
                        (EllipseMapObject) shape,
                        tileX,
                        tileY);
            }
        }
    }

    // TmxMapLoader already converts tile polygon points to LibGDX's
    // y-up coordinate system and flips the polygon origin. Keep the local
    // vertices unchanged; flipping them again displaces the collision shape.
    private void addTilePolygon(Polygon polygon, float tileX, float tileY) {
        addPolygon(
                polygon.getVertices(),
                tileX + polygon.getX(),
                tileY + polygon.getY());
    }

    // RECTANGLE

    private void processRectangle(RectangleMapObject object) {
        processRectangle(object, 0f, 0f);
    }

    private void processRectangle(
            RectangleMapObject object,
            float offsetX,
            float offsetY) {
        processRectangle(object, offsetX, offsetY, false);
    }

    private void processRectangle(
            RectangleMapObject object,
            float offsetX,
            float offsetY,
            boolean preserveTiledRotationDirection) {

        float x = object.getRectangle().x + offsetX;
        // Raise only tile 1292's specially corrected rectangle by 1 pixel.
        float y = object.getRectangle().y + offsetY
                + (preserveTiledRotationDirection ? 3f : 0f);

        float width = object.getRectangle().width;
        float height = object.getRectangle().height;

        float[] vertices = {
                x, y,
                x + width, y,
                x + width, y + height,
                x, y + height
        };

        // Tiled stores rectangle rotation in degrees. Its origin is the
        // rectangle's top-left in map coordinates, which becomes bottom-left
        // after TmxMapLoader converts the map to LibGDX's y-up coordinates.
        Object rotationValue = object.getProperties().get("rotation");
        float rotationDegrees = rotationValue instanceof Number
                ? ((Number) rotationValue).floatValue()
                : 0f;

        if (rotationDegrees != 0f) {
            double radians = Math.toRadians(
                    preserveTiledRotationDirection ? rotationDegrees : -rotationDegrees);
            float cos = (float) Math.cos(radians);
            float sin = (float) Math.sin(radians);

            for (int i = 0; i < vertices.length; i += 2) {
                float localX = vertices[i] - x;
                float localY = vertices[i + 1] - y;

                vertices[i] = x + localX * cos - localY * sin;
                vertices[i + 1] = y + localX * sin + localY * cos;
            }

            // The tile 1292 rectangle now has the correct position and angle,
            // but its horizontal direction is mirrored. Reflect only this
            // rectangle across its own bounding-box center, preserving its
            // exact occupied bounds and leaving every other collision unchanged.
            if (preserveTiledRotationDirection) {
                float minX = vertices[0];
                float maxX = vertices[0];
                for (int i = 2; i < vertices.length; i += 2) {
                    minX = Math.min(minX, vertices[i]);
                    maxX = Math.max(maxX, vertices[i]);
                }
                for (int i = 0; i < vertices.length; i += 2) {
                    vertices[i] = minX + maxX - vertices[i];
                }
            }
        }

        addPolygon(vertices, 0f, 0f);
    }

    // ELLIPSE

    private void processEllipse(EllipseMapObject object) {
        processEllipse(object, 0f, 0f);
    }

    private void processEllipse(
            EllipseMapObject object,
            float offsetX,
            float offsetY) {

        float x = object.getEllipse().x + offsetX;
        float y = object.getEllipse().y + offsetY;

        float width = object.getEllipse().width;
        float height = object.getEllipse().height;

        float centerX = x + width / 2f;
        float centerY = y + height / 2f;

        float[] vertices = new float[ELLIPSE_SEGMENTS * 2];

        for (int i = 0; i < ELLIPSE_SEGMENTS; i++) {

            float angle = (float) (Math.PI * 2 * i / ELLIPSE_SEGMENTS);

            vertices[i * 2] = centerX + (float) Math.cos(angle) * width / 2f;

            vertices[i * 2 + 1] = centerY + (float) Math.sin(angle) * height / 2f;
        }

        addPolygon(vertices, 0f, 0f);
    }

    // POLYGON + TRIANGULATION

    private void addPolygon(
            float[] vertices,
            float offsetX,
            float offsetY) {

        if (vertices == null || vertices.length < 6) {
            return;
        }

        float[] worldVertices = vertices.clone();

        for (int i = 0; i < worldVertices.length; i += 2) {

            worldVertices[i] += offsetX;
            worldVertices[i + 1] += offsetY;
        }

        Polygon outline = new Polygon(worldVertices.clone());
        solidOutlines.add(outline);
        if (currentLayerName != null && currentTileCollisionKey != null) {
            tileCollisionOutlines
                    .computeIfAbsent(currentLayerName, ignored -> new HashMap<>())
                    .computeIfAbsent(currentTileCollisionKey, ignored -> new ArrayList<>())
                    .add(outline);
        }

        ShortArray triangles = triangulator.computeTriangles(worldVertices);

        for (int i = 0; i < triangles.size; i += 3) {

            float[] triangleVertices = new float[6];

            for (int j = 0; j < 3; j++) {

                int vertexIndex = triangles.get(i + j) * 2;

                triangleVertices[j * 2] = worldVertices[vertexIndex];

                triangleVertices[j * 2 + 1] = worldVertices[vertexIndex + 1];
            }

            Polygon triangle = new Polygon(triangleVertices);
            solidTriangles.add(triangle);
            addTriangleToCollisionGrid(triangle);
            triangleShapes.put(triangle, outline);
            if (currentLayerName != null) {
                triangleLayers.put(triangle, currentLayerName);
            }
            if (currentLayerName != null && currentTileCollisionKey != null) {
                tileCollisionTriangles
                        .computeIfAbsent(currentLayerName, ignored -> new HashMap<>())
                        .computeIfAbsent(currentTileCollisionKey, ignored -> new ArrayList<>())
                        .add(triangle);
            }
        }
    }


    private long getCollisionGridKey(int cellX, int cellY) {
        return (((long) cellX) << 32) ^ (cellY & 0xffffffffL);
    }

    private void addTriangleToCollisionGrid(Polygon triangle) {
        Rectangle bounds = triangle.getBoundingRectangle();
        int minCellX = (int) Math.floor(bounds.x / COLLISION_GRID_CELL_SIZE);
        int maxCellX = (int) Math.floor((bounds.x + bounds.width) / COLLISION_GRID_CELL_SIZE);
        int minCellY = (int) Math.floor(bounds.y / COLLISION_GRID_CELL_SIZE);
        int maxCellY = (int) Math.floor((bounds.y + bounds.height) / COLLISION_GRID_CELL_SIZE);

        for (int cellX = minCellX; cellX <= maxCellX; cellX++) {
            for (int cellY = minCellY; cellY <= maxCellY; cellY++) {
                long key = getCollisionGridKey(cellX, cellY);
                List<Polygon> bucket = collisionGrid.get(key);
                if (bucket == null) {
                    bucket = new ArrayList<>();
                    collisionGrid.put(key, bucket);
                }
                bucket.add(triangle);
            }
        }
    }

    // Returns unique collision triangles whose grid cells intersect this area.
    // This is only a broad-phase filter; exact polygon overlap checks still decide collisions.
    private List<Polygon> getNearbyTriangles(Polygon area) {
        Rectangle bounds = area.getBoundingRectangle();
        int minCellX = (int) Math.floor(bounds.x / COLLISION_GRID_CELL_SIZE);
        int maxCellX = (int) Math.floor((bounds.x + bounds.width) / COLLISION_GRID_CELL_SIZE);
        int minCellY = (int) Math.floor(bounds.y / COLLISION_GRID_CELL_SIZE);
        int maxCellY = (int) Math.floor((bounds.y + bounds.height) / COLLISION_GRID_CELL_SIZE);

        List<Polygon> nearby = new ArrayList<>();
        Set<Polygon> visited = Collections.newSetFromMap(new IdentityHashMap<>());

        for (int cellX = minCellX; cellX <= maxCellX; cellX++) {
            for (int cellY = minCellY; cellY <= maxCellY; cellY++) {
                List<Polygon> bucket = collisionGrid.get(getCollisionGridKey(cellX, cellY));
                if (bucket == null) continue;

                for (Polygon triangle : bucket) {
                    if (visited.add(triangle)) {
                        nearby.add(triangle);
                    }
                }
            }
        }
        return nearby;
    }

    // Returns whether a terrain layer has a tile beneath this world position.
    // The player's collision-center Y is supplied by Player.
    public boolean hasTerrainAt(String layerName, float worldX, float worldY) {
        MapLayer mapLayer = map.getLayers().get(layerName);
        if (!(mapLayer instanceof TiledMapTileLayer)) {
            return false;
        }

        TiledMapTileLayer layer = (TiledMapTileLayer) mapLayer;
        int cellX = (int) Math.floor(
                (worldX - layer.getRenderOffsetX()) / layer.getTileWidth());
        int cellY = (int) Math.floor(
                (worldY + PLAYER_OVAL_OFFSET_Y + layer.getRenderOffsetY())
                        / layer.getTileHeight());

        if (cellX < 0 || cellY < 0
                || cellX >= layer.getWidth() || cellY >= layer.getHeight()) {
            return false;
        }

        TiledMapTileLayer.Cell cell = layer.getCell(cellX, cellY);
        return cell != null && cell.getTile() != null;
    }

    // True while the player's collision oval still overlaps elevated terrain.
    // Used to finish a crossing that was initiated on the jump apex frame.
    public boolean overlapsElevationShape(float playerX, float playerY) {
        Polygon playerPolygon = getOvalPolygon(
                playerX,
                playerY + PLAYER_OVAL_OFFSET_Y,
                PLAYER_OVAL_WIDTH,
                PLAYER_OVAL_HEIGHT,
                PLAYER_OVAL_SEGMENTS);

        for (Polygon solid : getNearbyTriangles(playerPolygon)) {
            if (isElevationLayer(triangleLayers.get(solid))
                    && Intersector.overlapConvexPolygons(playerPolygon, solid)) {
                return true;
            }
        }
        return false;
    }

    // Return every elevated-terrain collision shape within the temporary
    // collision-clear area around the player.
    public List<Object> getNearbyElevationShapes(
            float playerX, float playerY, float radius) {
        Polygon nearbyArea = getOvalPolygon(
                playerX,
                playerY + PLAYER_OVAL_OFFSET_Y,
                PLAYER_OVAL_WIDTH + radius * 2f,
                PLAYER_OVAL_HEIGHT + radius * 2f,
                PLAYER_OVAL_SEGMENTS);

        List<Object> nearbyShapes = new ArrayList<>();
        for (Polygon solid : getNearbyTriangles(nearbyArea)) {
            if (!isElevationLayer(triangleLayers.get(solid))
                    || !Intersector.overlapConvexPolygons(nearbyArea, solid)) {
                continue;
            }
            Polygon shape = triangleShapes.get(solid);
            if (shape != null && !nearbyShapes.contains(shape)) {
                nearbyShapes.add(shape);
            }
        }
        return nearbyShapes;
    }

    // Keep the collision disabled while its shape remains inside the local area.
    public boolean isElevationShapeNear(
            float playerX, float playerY, Object shape, float radius) {
        if (!(shape instanceof Polygon)) return false;
        Polygon nearbyArea = getOvalPolygon(
                playerX,
                playerY + PLAYER_OVAL_OFFSET_Y,
                PLAYER_OVAL_WIDTH + radius * 2f,
                PLAYER_OVAL_HEIGHT + radius * 2f,
                PLAYER_OVAL_SEGMENTS);
        for (Polygon solid : solidTriangles) {
            if (triangleShapes.get(solid) == shape
                    && Intersector.overlapConvexPolygons(nearbyArea, solid)) {
                return true;
            }
        }
        return false;
    }

    // Check movement while ignoring only the elevated-terrain shapes
    // temporarily disabled at the jump apex.
    public boolean canMoveToIgnoringElevationShapes(
            float playerX, float playerY, Set<Object> ignoredShapes) {
        Polygon playerPolygon = getOvalPolygon(
                playerX,
                playerY + PLAYER_OVAL_OFFSET_Y,
                PLAYER_OVAL_WIDTH,
                PLAYER_OVAL_HEIGHT,
                PLAYER_OVAL_SEGMENTS);
        for (Polygon solid : getNearbyTriangles(playerPolygon)) {
            if (ignoredShapes.contains(triangleShapes.get(solid))
                    && isElevationLayer(triangleLayers.get(solid))) {
                continue;
            }
            if (Intersector.overlapConvexPolygons(playerPolygon, solid)) {
                return false;
            }
        }
        return true;
    }

    private boolean isElevationLayer(String layerName) {
        return "2ndLayer_Land".equals(layerName)
                || "3rdLayer_Land".equals(layerName)
                || "4rthLayer_Land".equals(layerName);
    }

    // Enemy-only elevated-terrain crossing helpers. BaseLand and object
    // collisions remain solid while an enemy performs an elevation hop.
    public boolean isSlimeBlockedOnlyByElevation(float slimeX, float slimeY) {
        Polygon enemyPolygon = getOvalPolygon(slimeX, slimeY + SLIME_OVAL_OFFSET_Y,
                SLIME_OVAL_WIDTH, SLIME_OVAL_HEIGHT, PLAYER_OVAL_SEGMENTS);
        boolean overlapsElevation = false;
        for (Polygon solid : getNearbyTriangles(enemyPolygon)) {
            if (!Intersector.overlapConvexPolygons(enemyPolygon, solid)) continue;
            if (!isElevationLayer(triangleLayers.get(solid))) return false;
            overlapsElevation = true;
        }
        return overlapsElevation;
    }

    public List<Object> getNearbySlimeElevationShapes(float slimeX, float slimeY, float radius) {
        Polygon area = getOvalPolygon(slimeX, slimeY + SLIME_OVAL_OFFSET_Y,
                SLIME_OVAL_WIDTH + radius * 2f, SLIME_OVAL_HEIGHT + radius * 2f,
                PLAYER_OVAL_SEGMENTS);
        List<Object> shapes = new ArrayList<>();
        for (Polygon solid : getNearbyTriangles(area)) {
            if (!isElevationLayer(triangleLayers.get(solid))
                    || !Intersector.overlapConvexPolygons(area, solid)) continue;
            Polygon shape = triangleShapes.get(solid);
            if (shape != null && !shapes.contains(shape)) shapes.add(shape);
        }
        return shapes;
    }

    public boolean isSlimeElevationShapeNear(float slimeX, float slimeY, Object shape, float radius) {
        if (!(shape instanceof Polygon)) return false;
        Polygon area = getOvalPolygon(slimeX, slimeY + SLIME_OVAL_OFFSET_Y,
                SLIME_OVAL_WIDTH + radius * 2f, SLIME_OVAL_HEIGHT + radius * 2f,
                PLAYER_OVAL_SEGMENTS);
        for (Polygon solid : solidTriangles) {
            if (triangleShapes.get(solid) == shape
                    && Intersector.overlapConvexPolygons(area, solid)) return true;
        }
        return false;
    }

    public boolean canMoveSlimeToIgnoringElevationShapes(float slimeX, float slimeY,
                                                          Set<Object> ignoredShapes) {
        Polygon enemyPolygon = getOvalPolygon(slimeX, slimeY + SLIME_OVAL_OFFSET_Y,
                SLIME_OVAL_WIDTH, SLIME_OVAL_HEIGHT, PLAYER_OVAL_SEGMENTS);
        for (Polygon solid : getNearbyTriangles(enemyPolygon)) {
            if (ignoredShapes.contains(triangleShapes.get(solid))
                    && isElevationLayer(triangleLayers.get(solid))) continue;
            if (Intersector.overlapConvexPolygons(enemyPolygon, solid)) return false;
        }
        return true;
    }

    // PLAYER COLLISION

    public boolean canMoveTo(float playerX, float playerY) {
        return canMoveToIgnoringLayer(playerX, playerY, null);
    }

    // True only when the player's feet reach the upper edge of this tile's
    // collision shape. Side contact and contact from below do not count.
    public boolean isPlayerOverlappingTileCollision(
            String layerName, int cellX, int cellY,
            float playerX, float playerY) {
        Map<Long, List<Polygon>> layerOutlines = tileCollisionOutlines.get(layerName);
        if (layerOutlines == null) return false;

        long key = (((long) cellX) << 32) ^ (cellY & 0xffffffffL);
        List<Polygon> outlines = layerOutlines.get(key);
        if (outlines == null || outlines.isEmpty()) return false;

        // The player's collision oval bottom is the actual feet position.
        // Test that single point against only the top-facing edge segments;
        // do not use the full oval, which also detects side and lower contact.
        float feetX = playerX;
        float feetY = playerY + PLAYER_OVAL_OFFSET_Y - PLAYER_OVAL_HEIGHT * 0.5f;
        final float topEdgeBand = 4.5f;
        final float horizontalTolerance = 2.5f;
        final float belowEdgeTolerance = 2.5f;
        final float aboveEdgeTolerance = 6f;

        for (Polygon outline : outlines) {
            float[] vertices = outline.getTransformedVertices();
            if (vertices == null || vertices.length < 6) continue;

            float highestY = Float.NEGATIVE_INFINITY;
            for (int i = 1; i < vertices.length; i += 2) {
                highestY = Math.max(highestY, vertices[i]);
            }

            int vertexCount = vertices.length / 2;
            for (int i = 0; i < vertexCount; i++) {
                int next = (i + 1) % vertexCount;
                float x1 = vertices[i * 2];
                float y1 = vertices[i * 2 + 1];
                float x2 = vertices[next * 2];
                float y2 = vertices[next * 2 + 1];

                // Ignore side and bottom edges. Only segments near the
                // polygon's highest boundary can trigger tree transparency.
                if ((y1 + y2) * 0.5f < highestY - topEdgeBand) continue;

                float minX = Math.min(x1, x2) - horizontalTolerance;
                float maxX = Math.max(x1, x2) + horizontalTolerance;
                if (feetX < minX || feetX > maxX) continue;

                float edgeX;
                float edgeY;
                float dx = x2 - x1;
                if (Math.abs(dx) < 0.001f) {
                    edgeX = x1;
                    edgeY = Math.max(y1, y2);
                } else {
                    float t = MathUtils.clamp((feetX - x1) / dx, 0f, 1f);
                    edgeX = x1 + dx * t;
                    edgeY = y1 + (y2 - y1) * t;
                }

                if (Math.abs(feetX - edgeX) > horizontalTolerance) continue;
                float verticalOffset = feetY - edgeY;
                if (verticalOffset >= -belowEdgeTolerance
                        && verticalOffset <= aboveEdgeTolerance) {
                    return true;
                }
            }
        }
        return false;
    }

    // During a jump, the player may cross one elevated terrain layer's
    // boundary. Every other terrain and object collision remains solid.
    public boolean canMoveToIgnoringLayer(
            float playerX,
            float playerY,
            String ignoredLayer) {

        Polygon playerPolygon = getOvalPolygon(
                playerX,
                playerY + PLAYER_OVAL_OFFSET_Y,
                PLAYER_OVAL_WIDTH,
                PLAYER_OVAL_HEIGHT,
                PLAYER_OVAL_SEGMENTS);

        return isPositionClear(playerPolygon, ignoredLayer);
    }

    // SLIME COLLISION

    public boolean canMoveSlimeTo(float slimeX, float slimeY) {

        Polygon slimePolygon = getOvalPolygon(
                slimeX,
                slimeY + SLIME_OVAL_OFFSET_Y,
                SLIME_OVAL_WIDTH,
                SLIME_OVAL_HEIGHT,
                PLAYER_OVAL_SEGMENTS);

        return isPositionClear(slimePolygon);
    }

    private boolean isPositionClear(Polygon polygon) {
        return isPositionClear(polygon, null);
    }

    private boolean isPositionClear(Polygon polygon, String ignoredLayer) {
        for (Polygon solid : getNearbyTriangles(polygon)) {
            if (ignoredLayer != null
                    && ignoredLayer.equals(triangleLayers.get(solid))) {
                continue;
            }

            if (Intersector.overlapConvexPolygons(polygon, solid)) {
                return false;
            }
        }

        return true;
    }

    private Polygon getOvalPolygon(
            float centerX,
            float centerY,
            float width,
            float height,
            int segments) {

        float radiusX = width / 2f;
        float radiusY = height / 2f;

        float[] vertices = new float[segments * 2];

        for (int i = 0; i < segments; i++) {

            float angle = (float) (Math.PI * 2 * i / segments);

            vertices[i * 2] = centerX + (float) Math.cos(angle) * radiusX;

            vertices[i * 2 + 1] = centerY + (float) Math.sin(angle) * radiusY;
        }

        return new Polygon(vertices);
    }

    // DEBUG DRAW

    public void debugDraw(
            ShapeRenderer renderer,
            float playerX,
            float playerY) {

        renderer.setColor(1f, 0f, 0f, 1f);

        for (Polygon outline : solidOutlines) {
            renderer.polygon(outline.getTransformedVertices());
        }

        renderer.setColor(0f, 0.5f, 1f, 1f);

        Polygon playerPolygon = getOvalPolygon(
                playerX,
                playerY + PLAYER_OVAL_OFFSET_Y,
                PLAYER_OVAL_WIDTH,
                PLAYER_OVAL_HEIGHT,
                PLAYER_OVAL_SEGMENTS);

        renderer.polygon(playerPolygon.getTransformedVertices());

        renderer.setColor(1f, 1f, 1f, 1f);
    }
}
