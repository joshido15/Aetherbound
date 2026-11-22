
package io.github.some_example_name;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.MapObjects;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TiledMapTile;
import com.badlogic.gdx.maps.tiled.objects.TiledMapTileMapObject;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

public class FirstScreen implements Screen {

    private static final float VIEW_WIDTH = 960f;
    private static final float VIEW_HEIGHT = 540f;

    private static final float CAMERA_SMOOTH_SPEED = 5f;

    private static final float TREE_WIDTH = 128f;
    private static final float TREE_HEIGHT = 212f;

    private static final float MIN_ZOOM = 0.5f;
    private static final float MAX_ZOOM = 2.5f;
    private static final float ZOOM_SPEED = 0.1f;

    private SpriteBatch batch;
    private ShapeRenderer debugRenderer;

    private OrthographicCamera camera;
    private Viewport viewport;

    private TiledMap map;
    private OrthogonalTiledMapRenderer mapRenderer;

    private Player player;
    private MapCollision mapCollision;

    private InputProcessor previousInputProcessor;

    @Override
    public void show() {

        batch = new SpriteBatch();

        debugRenderer = new ShapeRenderer();

        camera = new OrthographicCamera();

        viewport = new ExtendViewport(
                VIEW_WIDTH,
                VIEW_HEIGHT,
                camera);

        viewport.apply();

        camera.position.set(
                VIEW_WIDTH / 2f,
                VIEW_HEIGHT / 2f,
                0f);

        camera.update();

        map = new com.badlogic.gdx.maps.tiled.TmxMapLoader()
                .load("Maps/Base.tmx");

        mapRenderer = new OrthogonalTiledMapRenderer(map, 1f);

        mapRenderer.setView(camera);

        // Load player
        player = new Player();

        player.setPosition(512f, 512f);

        // Load map collisions
        mapCollision = new MapCollision(map, "Object Layer 1");

        // Connect collision system to player
        player.setMapCollision(mapCollision);

        // Mouse wheel zoom
        previousInputProcessor = Gdx.input.getInputProcessor();

        Gdx.input.setInputProcessor(new InputAdapter() {

            @Override
            public boolean scrolled(float amountX, float amountY) {

                if (amountY > 0) {
                    camera.zoom += ZOOM_SPEED;
                }

                if (amountY < 0) {
                    camera.zoom -= ZOOM_SPEED;
                }

                camera.zoom = Math.max(
                        MIN_ZOOM,
                        Math.min(MAX_ZOOM, camera.zoom));

                camera.update();

                return true;
            }
        });
    }

    @Override
    public void render(float delta) {

        player.update(delta);

        // Smooth camera follow
        float smooth = 1f - (float) Math.exp(
                -CAMERA_SMOOTH_SPEED * delta);

        camera.position.x += (player.getX() - camera.position.x) * smooth;

        camera.position.y += (player.getY() - camera.position.y) * smooth;

        camera.update();

        // Render map
        mapRenderer.setView(camera);
        mapRenderer.render();

        // Render player and depth-sorted objects
        batch.setProjectionMatrix(camera.combined);
        batch.begin();

        renderNonTreeObjects("Object Layer 1");

        renderTreesBehindPlayer("Object Layer 1");

        player.render(batch);

        renderTreesInFrontOfPlayer("Object Layer 1");

        batch.end();

        // DEBUG HITBOXES
        debugRenderer.setProjectionMatrix(camera.combined);

        debugRenderer.begin(ShapeRenderer.ShapeType.Line);

        mapCollision.debugDraw(
                debugRenderer,
                player.getX(),
                player.getY());

        debugRenderer.end();
    }

    private void renderNonTreeObjects(String layerName) {

        MapLayer layer = map.getLayers().get(layerName);

        if (layer == null)
            return;

        MapObjects objects = layer.getObjects();

        for (MapObject object : objects) {

            if (object instanceof TiledMapTileMapObject) {

                TiledMapTileMapObject tileObject = (TiledMapTileMapObject) object;

                if (isTree(tileObject))
                    continue;

                drawTileObject(tileObject);
            }
        }
    }

    private void renderTreesBehindPlayer(String layerName) {

        MapLayer layer = map.getLayers().get(layerName);

        if (layer == null)
            return;

        MapObjects objects = layer.getObjects();

        float playerY = player.getY();

        for (MapObject object : objects) {

            if (object instanceof TiledMapTileMapObject) {

                TiledMapTileMapObject tileObject = (TiledMapTileMapObject) object;

                if (!isTree(tileObject))
                    continue;

                float treeY = tileObject.getY();

                if (playerY < treeY) {
                    drawTileObject(tileObject);
                }
            }
        }
    }

    private void renderTreesInFrontOfPlayer(String layerName) {

        MapLayer layer = map.getLayers().get(layerName);

        if (layer == null)
            return;

        MapObjects objects = layer.getObjects();

        float playerY = player.getY();

        for (MapObject object : objects) {

            if (object instanceof TiledMapTileMapObject) {

                TiledMapTileMapObject tileObject = (TiledMapTileMapObject) object;

                if (!isTree(tileObject))
                    continue;

                float treeY = tileObject.getY();

                if (playerY >= treeY) {
                    drawTileObject(tileObject);
                }
            }
        }
    }

    private boolean isTree(TiledMapTileMapObject tileObject) {

        TextureRegion region = tileObject.getTile().getTextureRegion();

        return region.getRegionWidth() == TREE_WIDTH
                && region.getRegionHeight() == TREE_HEIGHT;
    }

    private void drawTileObject(TiledMapTileMapObject tileObject) {

        TiledMapTile tile = tileObject.getTile();

        TextureRegion region = tile.getTextureRegion();

        float x = tileObject.getX();
        float y = tileObject.getY();

        float width = region.getRegionWidth();
        float height = region.getRegionHeight();

        batch.draw(
                region,
                x,
                y,
                width / 2f,
                height / 2f,
                width,
                height,
                1f,
                1f,
                tileObject.getRotation());
    }

    @Override
    public void resize(int width, int height) {

        viewport.update(width, height, false);

        camera.update();
    }

    @Override
    public void pause() {
    }

    @Override
    public void resume() {
    }

    @Override
    public void hide() {

        Gdx.input.setInputProcessor(previousInputProcessor);
    }

    @Override
    public void dispose() {

        if (mapRenderer != null)
            mapRenderer.dispose();

        if (map != null)
            map.dispose();

        if (player != null)
            player.dispose();

        if (batch != null)
            batch.dispose();

        if (debugRenderer != null)
            debugRenderer.dispose();

        Gdx.input.setInputProcessor(previousInputProcessor);
    }
}
