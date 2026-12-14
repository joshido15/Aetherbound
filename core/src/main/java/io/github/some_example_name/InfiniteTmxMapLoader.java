package io.github.some_example_name;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.maps.MapLayers;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TiledMapTile;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.badlogic.gdx.maps.tiled.TiledMapTileSets;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.utils.GdxRuntimeException;
import com.badlogic.gdx.utils.XmlReader.Element;

/**
 * TmxMapLoader variant that reads Tiled infinite-map CSV chunks.
 * Chunk coordinates are preserved in world space, including negative coordinates.
 */
public class InfiniteTmxMapLoader extends TmxMapLoader {

    private static final float WORLD_CENTER_X = 504f;
    private static final float WORLD_CENTER_Y = 496f;

    private int minChunkX;
    private int maxChunkX;
    private int maxChunkY;

    @Override
    protected void loadTileLayer(TiledMap map, MapLayers parentLayers, Element element) {
        Element data = element.getChildByName("data");
        if (data == null || !"csv".equals(data.getAttribute("encoding", null))) {
            super.loadTileLayer(map, parentLayers, element);
            return;
        }

        Element[] chunks = data.getChildrenByName("chunk").toArray(Element.class);
        if (chunks.length == 0) {
            super.loadTileLayer(map, parentLayers, element);
            return;
        }

        findGlobalChunkBounds();
        int tileWidth = map.getProperties().get("tilewidth", Integer.class);
        int tileHeight = map.getProperties().get("tileheight", Integer.class);
        int width = maxChunkX - minChunkX;
        int height = maxChunkY - getGlobalMinY();

        TiledMapTileLayer layer = new TiledMapTileLayer(width, height, tileWidth, tileHeight);
        loadBasicLayerInfo(layer, element);
        // Center the converted finite layer bounds around the existing 512,512 spawn.
        layer.setOffsetX(layer.getOffsetX() + WORLD_CENTER_X - width * tileWidth / 2f);
        layer.setOffsetY(layer.getOffsetY() + WORLD_CENTER_Y - height * tileHeight / 2f);

        TiledMapTileSets tileSets = map.getTileSets();
        for (Element chunk : chunks) {
            int chunkX = chunk.getIntAttribute("x");
            int chunkY = chunk.getIntAttribute("y");
            int chunkWidth = chunk.getIntAttribute("width");
            int chunkHeight = chunk.getIntAttribute("height");
            String[] values = chunk.getText().trim().split(",");
            if (values.length != chunkWidth * chunkHeight) {
                throw new GdxRuntimeException("Invalid CSV chunk in layer: " + element.getAttribute("name"));
            }

            for (int row = 0; row < chunkHeight; row++) {
                for (int col = 0; col < chunkWidth; col++) {
                    long raw = Long.parseLong(values[row * chunkWidth + col].trim());
                    int gid = (int) raw;
                    if (gid == 0) continue;

                    boolean flipH = (gid & FLAG_FLIP_HORIZONTALLY) != 0;
                    boolean flipV = (gid & FLAG_FLIP_VERTICALLY) != 0;
                    boolean flipD = (gid & FLAG_FLIP_DIAGONALLY) != 0;
                    TiledMapTile tile = tileSets.getTile(gid & ~MASK_CLEAR);
                    if (tile == null) continue;

                    TiledMapTileLayer.Cell cell = createTileLayerCell(flipH, flipV, flipD);
                    cell.setTile(tile);

                    int globalX = chunkX + col;
                    int globalY = chunkY + row;
                    int localX = globalX - minChunkX;
                    int localY = maxChunkY - 1 - globalY;
                    layer.setCell(localX, localY, cell);
                }
            }
        }

        // MAP_TILE_DIAGNOSTICS: temporary runtime check for invisible terrain tiles.
        int populatedCells = 0;
        int missingRegions = 0;
        String firstTileInfo = "none";
        for (int x = 0; x < layer.getWidth(); x++) {
            for (int y = 0; y < layer.getHeight(); y++) {
                TiledMapTileLayer.Cell diagnosticCell = layer.getCell(x, y);
                if (diagnosticCell == null || diagnosticCell.getTile() == null) continue;
                populatedCells++;
                TiledMapTile diagnosticTile = diagnosticCell.getTile();
                if (diagnosticTile.getTextureRegion() == null) {
                    missingRegions++;
                } else if ("none".equals(firstTileInfo)) {
                    firstTileInfo = diagnosticTile.getTextureRegion().getRegionWidth()
                            + "x" + diagnosticTile.getTextureRegion().getRegionHeight()
                            + " texture="
                            + diagnosticTile.getTextureRegion().getTexture().getWidth()
                            + "x" + diagnosticTile.getTextureRegion().getTexture().getHeight();
                }
            }
        }
        Gdx.app.log("MapTileDiagnostics", element.getAttribute("name")
                + " cells=" + populatedCells
                + " missingRegions=" + missingRegions
                + " visible=" + layer.isVisible()
                + " opacity=" + layer.getOpacity()
                + " offset=" + layer.getRenderOffsetX() + "," + layer.getRenderOffsetY()
                + " firstTile=" + firstTileInfo);

        parentLayers.add(layer);
    }

    private void findGlobalChunkBounds() {
        minChunkX = 0;
        maxChunkX = 0;
        maxChunkY = Integer.MIN_VALUE;
        int minY = Integer.MAX_VALUE;

        for (Element chunk : root.getChildrenByNameRecursively("chunk")) {
            int x = chunk.getIntAttribute("x");
            int y = chunk.getIntAttribute("y");
            int width = chunk.getIntAttribute("width");
            int height = chunk.getIntAttribute("height");
            minChunkX = Math.min(minChunkX, x);
            maxChunkX = Math.max(maxChunkX, x + width);
            minY = Math.min(minY, y);
            maxChunkY = Math.max(maxChunkY, y + height);
        }

        if (maxChunkY == Integer.MIN_VALUE || minY == Integer.MAX_VALUE) {
            throw new GdxRuntimeException("Infinite TMX map contains no chunks.");
        }
        globalMinY = minY;
    }

    private int globalMinY;

    private int getGlobalMinY() {
        return globalMinY;
    }
}
