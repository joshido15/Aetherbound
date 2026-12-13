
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

    // Slime collision dimensions
    private static final float SLIME_OVAL_WIDTH = 20f;
    private static final float SLIME_OVAL_HEIGHT = 12f;
    private static final float SLIME_OVAL_OFFSET_Y = -26f;

    private final List<Polygon> solidTriangles = new ArrayList<>();
    private final List<Polygon> solidOutlines = new ArrayList<>();

    private final EarClippingTriangulator triangulator = new EarClippingTriangulator();

    public MapCollision(TiledMap map, String... layerNames) {
        boolean foundLayer = false;

        for (String layerName : layerNames) {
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
                float tileX = x * tileWidth + layer.getOffsetX() + tile.getOffsetX();
                float tileY = y * tileHeight + layer.getOffsetY() + tile.getOffsetY();

                for (MapObject shape : tile.getObjects()) {
                    if (shape instanceof PolygonMapObject) {
                        Polygon polygon = ((PolygonMapObject) shape).getPolygon();
                        addPolygon(polygon.getVertices(),
                                tileX + polygon.getX(), tileY + polygon.getY());
                    } else if (shape instanceof RectangleMapObject) {
                        processRectangle((RectangleMapObject) shape, tileX, tileY);
                    } else if (shape instanceof EllipseMapObject) {
                        processEllipse((EllipseMapObject) shape, tileX, tileY);
                    }
                }
            }
        }
    }

