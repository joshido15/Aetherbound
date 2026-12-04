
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
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class FirstScreen implements Screen {

    private static final float VIEW_WIDTH = 960f;
    private static final float VIEW_HEIGHT = 540f;

    private static final float CAMERA_SMOOTH_SPEED = 5f;

    private static final float TREE_WIDTH = 128f;
    private static final float TREE_HEIGHT = 212f;

    private static final float MIN_ZOOM = 0.5f;
    private static final float MAX_ZOOM = 2.5f;
    private static final float ZOOM_SPEED = 0.1f;
    private static final float DEFAULT_CAMERA_ZOOM = 0.8f;

    private static final float CAMERA_SHAKE_DURATION = 0.12f;
    private static final float CAMERA_SHAKE_INTENSITY = 2.5f;

    private static final boolean SHOW_COLLISION = true;

    private SpriteBatch batch;
    private ShapeRenderer debugRenderer;

    private OrthographicCamera camera;
    private Viewport viewport;

    private TiledMap map;
    private OrthogonalTiledMapRenderer mapRenderer;

    private Player player;
    private Slime slime;

    private MapCollision mapCollision;

    private InputProcessor previousInputProcessor;

    private float cameraFollowX;
    private float cameraFollowY;
    private float cameraShakeTimer;

    private static class RenderItem {

        float y;
        TiledMapTileMapObject tree;
        int actor;

        RenderItem(float y, TiledMapTileMapObject tree, int actor) {
            this.y = y;
            this.tree = tree;
            this.actor = actor;
        }
    }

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

        // Start with a closer view of the game world.
        camera.zoom = DEFAULT_CAMERA_ZOOM;

        cameraFollowX = camera.position.x;
        cameraFollowY = camera.position.y;

        camera.update();

        map = new com.badlogic.gdx.maps.tiled.TmxMapLoader()
                .load("Maps/Base.tmx");

        mapRenderer = new OrthogonalTiledMapRenderer(map, 1f);

        mapRenderer.setView(camera);

        // Player
        player = new Player();
        player.setPosition(512f, 512f);

        // Slime
        slime = new Slime();
        slime.setPosition(650f, 512f);

        // Map collision
        mapCollision = new MapCollision(
                map,
                "Object Layer 1");

        player.setMapCollision(mapCollision);
        slime.setMapCollision(mapCollision);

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

                camera.zoom = MathUtils.clamp(
                        camera.zoom,
                        MIN_ZOOM,
                        MAX_ZOOM);

                camera.update();

                return true;
            }
        });
    }

    @Override
    public void render(float delta) {

        player.update(delta);

        slime.update(delta, player);

        // A registered slime hit triggers a short camera shake.
        if (slime.consumeHurtEvent()) {
            cameraShakeTimer = CAMERA_SHAKE_DURATION;
        }

        // Smooth camera follow
        float smooth = 1f - (float) Math.exp(
                -CAMERA_SMOOTH_SPEED * delta);

        cameraFollowX += (player.getX() - cameraFollowX) * smooth;

        cameraFollowY += (player.getY() - cameraFollowY) * smooth;

        float shakeX = 0f;
        float shakeY = 0f;

        if (cameraShakeTimer > 0f) {

            cameraShakeTimer = Math.max(
                    0f,
                    cameraShakeTimer - delta);

            float shakeStrength = CAMERA_SHAKE_INTENSITY
                    * (cameraShakeTimer / CAMERA_SHAKE_DURATION);

            shakeX = MathUtils.random(-shakeStrength, shakeStrength);
            shakeY = MathUtils.random(-shakeStrength, shakeStrength);
        }

        // Apply shake to the camera without disturbing its follow target.
        camera.position.set(
                cameraFollowX + shakeX,
                cameraFollowY + shakeY,
                0f);

        camera.update();

        // Render map
        mapRenderer.setView(camera);
        mapRenderer.render();

        batch.setProjectionMatrix(camera.combined);
        batch.begin();

        renderNonTreeObjects("Object Layer 1");

        renderDepthSortedObjects("Object Layer 1");

        batch.end();

        // DEBUG HITBOXES
        if (SHOW_COLLISION) {

            debugRenderer.setProjectionMatrix(camera.combined);

            debugRenderer.begin(ShapeRenderer.ShapeType.Line);

            mapCollision.debugDraw(
                    debugRenderer,
                    player.getX(),
                    player.getY());

            debugRenderer.end();
        }
    }

    // NON-TREE OBJECTS

    private void renderNonTreeObjects(String layerName) {

        MapLayer layer = map.getLayers().get(layerName);

        if (layer == null) {
            return;
        }

        MapObjects objects = layer.getObjects();

        for (MapObject object : objects) {

            if (object instanceof TiledMapTileMapObject) {

                TiledMapTileMapObject tileObject = (TiledMapTileMapObject) object;

                if (!isTree(tileObject)) {
                    drawTileObject(tileObject);
                }
            }
        }
    }

    // DEPTH SORTING

    private void renderDepthSortedObjects(String layerName) {

        MapLayer layer = map.getLayers().get(layerName);

        if (layer == null) {
            return;
        }

        List<RenderItem> items = new ArrayList<>();

        // Add trees
        for (MapObject object : layer.getObjects()) {

            if (object instanceof TiledMapTileMapObject) {

                TiledMapTileMapObject tileObject = (TiledMapTileMapObject) object;

                if (isTree(tileObject)) {

                    items.add(new RenderItem(
                            tileObject.getY(),
                            tileObject,
                            -1));
                }
            }
        }

        // Add player and slime
        items.add(new RenderItem(player.getY(), null, 0));
        items.add(new RenderItem(slime.getY(), null, 1));

        // Higher Y values are drawn first.
        items.sort(
                Comparator.comparingDouble(
                        (RenderItem item) -> item.y).reversed());

        for (RenderItem item : items) {

            if (item.tree != null) {

                drawTileObject(item.tree);

            } else if (item.actor == 0) {

                player.render(batch);

            } else if (item.actor == 1) {

                slime.render(batch);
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

        if (slime != null)
            slime.dispose();

        if (batch != null)
            batch.dispose();

        if (debugRenderer != null)
            debugRenderer.dispose();

        Gdx.input.setInputProcessor(previousInputProcessor);
    }
}
