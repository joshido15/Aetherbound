
package io.github.some_example_name;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.MapObjects;
import com.badlogic.gdx.maps.objects.EllipseMapObject;
import com.badlogic.gdx.maps.objects.PolygonMapObject;
import com.badlogic.gdx.maps.objects.RectangleMapObject;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.objects.TiledMapTileMapObject;
import com.badlogic.gdx.math.EarClippingTriangulator;
import com.badlogic.gdx.math.Intersector;
import com.badlogic.gdx.math.Polygon;
import com.badlogic.gdx.utils.ShortArray;

import java.util.ArrayList;
import java.util.List;

public class MapCollision {

    private static final int ELLIPSE_SEGMENTS = 24;
    private static final int PLAYER_OVAL_SEGMENTS = 32;

    private static final float PLAYER_OVAL_WIDTH = 9f;
    private static final float PLAYER_OVAL_HEIGHT = 10f;
    private static final float PLAYER_OVAL_OFFSET_Y = -5f;

    private final List<Polygon> solidTriangles = new ArrayList<>();
    private final List<Polygon> solidOutlines = new ArrayList<>();

    private final EarClippingTriangulator triangulator = new EarClippingTriangulator();

    public MapCollision(TiledMap map, String layerName) {

        MapLayer layer = map.getLayers().get(layerName);

        if (layer == null) {
            throw new IllegalArgumentException("Collision layer not found: " + layerName);
        }

        MapObjects objects = layer.getObjects();

        for (MapObject object : objects) {

            if (object instanceof TiledMapTileMapObject) {

                processTileCollision((TiledMapTileMapObject) object);

            } else if (object instanceof PolygonMapObject) {

                Polygon polygon = ((PolygonMapObject) object).getPolygon();

                addPolygon(
                        polygon.getVertices(),
                        polygon.getX(),
                        polygon.getY());

            } else if (object instanceof RectangleMapObject) {

                processRectangle((RectangleMapObject) object);

            } else if (object instanceof EllipseMapObject) {

                processEllipse((EllipseMapObject) object);
            }
        }
    }

    // --------------------------------------------------
    // TILE COLLISION
    // --------------------------------------------------

    private void processTileCollision(TiledMapTileMapObject tileObject) {

        MapObjects shapes = tileObject.getTile().getObjects();

        float tileX = tileObject.getX();
        float tileY = tileObject.getY();

        for (MapObject shape : shapes) {

            if (shape instanceof PolygonMapObject) {

                Polygon polygon = ((PolygonMapObject) shape).getPolygon();

                addPolygon(
                        polygon.getVertices(),
                        tileX + polygon.getX(),
                        tileY + polygon.getY());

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

    // --------------------------------------------------
    // RECTANGLE
    // --------------------------------------------------

    private void processRectangle(RectangleMapObject object) {

        processRectangle(object, 0f, 0f);
    }

    private void processRectangle(
            RectangleMapObject object,
            float offsetX,
            float offsetY) {

        float x = object.getRectangle().x + offsetX;
        float y = object.getRectangle().y + offsetY;

        float width = object.getRectangle().width;
        float height = object.getRectangle().height;

        float[] vertices = {
                x, y,
                x + width, y,
                x + width, y + height,
                x, y + height
        };

        addPolygon(vertices, 0f, 0f);
    }

    // --------------------------------------------------
    // ELLIPSE
    // --------------------------------------------------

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

    // --------------------------------------------------
    // POLYGON + TRIANGULATION
    // --------------------------------------------------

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

        // Store original outline for clean debug drawing.
        Polygon outline = new Polygon(worldVertices.clone());
        solidOutlines.add(outline);

        // Triangulate for collision detection.
        ShortArray triangles = triangulator.computeTriangles(worldVertices);

        for (int i = 0; i < triangles.size; i += 3) {

            float[] triangleVertices = new float[6];

            for (int j = 0; j < 3; j++) {

                int vertexIndex = triangles.get(i + j) * 2;

                triangleVertices[j * 2] = worldVertices[vertexIndex];

                triangleVertices[j * 2 + 1] = worldVertices[vertexIndex + 1];
            }

            solidTriangles.add(new Polygon(triangleVertices));
        }
    }

    // --------------------------------------------------
    // PLAYER COLLISION
    // --------------------------------------------------

    public boolean canMoveTo(float playerX, float playerY) {

        Polygon playerPolygon = getPlayerCollisionPolygon(playerX, playerY);

        for (Polygon solid : solidTriangles) {

            if (Intersector.overlapConvexPolygons(
                    playerPolygon,
                    solid)) {

                return false;
            }
        }

        return true;
    }

    private Polygon getPlayerCollisionPolygon(
            float playerX,
            float playerY) {

        float centerX = playerX;
        float centerY = playerY + PLAYER_OVAL_OFFSET_Y;

        float radiusX = PLAYER_OVAL_WIDTH / 2f;
        float radiusY = PLAYER_OVAL_HEIGHT / 2f;

        float[] vertices = new float[PLAYER_OVAL_SEGMENTS * 2];

        for (int i = 0; i < PLAYER_OVAL_SEGMENTS; i++) {

            float angle = (float) (Math.PI * 2 * i / PLAYER_OVAL_SEGMENTS);

            vertices[i * 2] = centerX + (float) Math.cos(angle) * radiusX;

            vertices[i * 2 + 1] = centerY + (float) Math.sin(angle) * radiusY;
        }

        return new Polygon(vertices);
    }

    // --------------------------------------------------
    // DEBUG DRAW
    // --------------------------------------------------

    public void debugDraw(
            ShapeRenderer renderer,
            float playerX,
            float playerY) {

        renderer.setColor(1f, 0f, 0f, 1f);

        // Draw original collision outlines, not triangle diagonals.
        for (Polygon outline : solidOutlines) {

            renderer.polygon(outline.getTransformedVertices());
        }

        renderer.setColor(0f, 0.5f, 1f, 1f);

        Polygon playerPolygon = getPlayerCollisionPolygon(playerX, playerY);

        renderer.polygon(playerPolygon.getTransformedVertices());

        renderer.setColor(1f, 1f, 1f, 1f);
    }
}
