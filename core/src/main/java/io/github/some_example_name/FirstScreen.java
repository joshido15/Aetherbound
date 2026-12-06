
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
import java.util.Iterator;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

public class FirstScreen implements Screen {

    private static final float VIEW_WIDTH = 960f;
    private static final float VIEW_HEIGHT = 540f;

    private static final float CAMERA_SMOOTH_SPEED = 5f;

    private static final float TREE_WIDTH = 128f;
    private static final float TREE_HEIGHT = 212f;
    // The upper 156 pixels contain the canopy; the lower section contains the trunk.
    private static final float TREE_CANOPY_HEIGHT = 156f;

    private static final float MIN_ZOOM = 0.5f;
    private static final float MAX_ZOOM = 2.5f;
    private static final float ZOOM_SPEED = 0.1f;
    private static final float DEFAULT_CAMERA_ZOOM = 0.8f;

    private static final float CAMERA_SHAKE_DURATION = 0.12f;
    private static final float CAMERA_SHAKE_INTENSITY = 2.5f;

    // Enemy spawning for gameplay testing.
    private static final float SLIME_SPAWN_INTERVAL = 12f;
    private static final int MAX_ALIVE_SLIMES = 6;
    private static final int SLIME_SPAWN_ATTEMPTS = 24;
    private static final float SLIME_SPAWN_MIN_DISTANCE = 150f;
    private static final float SLIME_SPAWN_MAX_DISTANCE = 230f;
    private static final float SLIME_MIN_SEPARATION = 64f;
    private static final float WORLD_MIN = 40f;
    private static final float WORLD_MAX = 984f;

    private static final boolean SHOW_COLLISION = true;

    private SpriteBatch batch;
    private ShapeRenderer debugRenderer;

    private OrthographicCamera camera;
    private Viewport viewport;

    private TiledMap map;
    private OrthogonalTiledMapRenderer mapRenderer;
    private final Map<TiledMapTile, TextureRegion> treeCanopyRegions = new HashMap<>();

    private Player player;
    private final List<Slime3> slimes = new ArrayList<>();
    private float slimeSpawnTimer;

    private MapCollision mapCollision;

    private InputProcessor previousInputProcessor;

    private float cameraFollowX;
    private float cameraFollowY;
    private float cameraShakeTimer;

    private static class RenderItem {

        float y;
        TiledMapTileMapObject tree;
        Slime3 slime;
        boolean player;

        RenderItem(
                float y,
                TiledMapTileMapObject tree,
                Slime3 slime,
                boolean player) {

            this.y = y;
            this.tree = tree;
            this.slime = slime;
            this.player = player;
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

        // Map collision
        mapCollision = new MapCollision(
                map,
                "Object Layer 1");

        player.setMapCollision(mapCollision);

        // Start with one slime. Additional slimes spawn gradually during testing.
        spawnSlimeAt(650f, 512f);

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

        updateSlimes(delta);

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

        // Sort the full tree (including its trunk) with the player and enemies.
        renderDepthSortedObjects("Object Layer 1");

        // Draw only the leafy upper section again so it can cover characters
        // that are walking behind the canopy, while the trunk remains depth-sorted.
        renderTreeCanopies("Object Layer 1");

        batch.end();

        // DEBUG HITBOXES
        if (SHOW_COLLISION) {

            debugRenderer.setProjectionMatrix(camera.combined);

            debugRenderer.begin(ShapeRenderer.ShapeType.Line);

            mapCollision.debugDraw(
                    debugRenderer,
                    player.getX(),
                    player.getY());

            // Red = each slime's 12x10 combat hurtbox.
            for (Slime3 currentSlime : slimes) {
                currentSlime.debugDrawHurtbox(debugRenderer);
            }

            // Yellow = player's active knife attack hitbox.
            Slime3.debugDrawPlayerAttackHitbox(debugRenderer, player);

            debugRenderer.end();
        }
    }

    // SLIME SPAWNING + UPDATES

    private void updateSlimes(float delta) {

        // Spawn one additional enemy at each interval, up to the active limit.
        slimeSpawnTimer += delta;

        if (slimeSpawnTimer >= SLIME_SPAWN_INTERVAL
                && countLivingSlimes() < MAX_ALIVE_SLIMES) {

            if (spawnSlimeNearPlayer()) {
                slimeSpawnTimer = 0f;
            } else {
                // Retry soon if all attempted locations were blocked.
                slimeSpawnTimer = SLIME_SPAWN_INTERVAL - 2f;
            }
        }

        Iterator<Slime3> iterator = slimes.iterator();

        while (iterator.hasNext()) {

            Slime3 currentSlime = iterator.next();

            currentSlime.update(delta, player);

            // Any slime taking a registered hit triggers the camera shake.
            if (currentSlime.consumeHurtEvent()) {
                cameraShakeTimer = CAMERA_SHAKE_DURATION;
            }

            // Remove the corpse only after its death animation and fade finish.
            if (currentSlime.isCorpseExpired()) {
                currentSlime.dispose();
                iterator.remove();
            }
        }
    }

    private int countLivingSlimes() {

        int count = 0;

        for (Slime3 currentSlime : slimes) {

            if (!currentSlime.isDead()) {
                count++;
            }
        }

        return count;
    }

    private void spawnSlimeAt(float x, float y) {

        Slime3 newSlime = new Slime3();

        newSlime.setMapCollision(mapCollision);
        newSlime.setPosition(x, y);

        slimes.add(newSlime);
    }

    // Spawn around the player's current area, but not directly beside them.
    // Candidate points are checked against map collision and existing slimes.
    private boolean spawnSlimeNearPlayer() {

        for (int attempt = 0; attempt < SLIME_SPAWN_ATTEMPTS; attempt++) {

            float angle = MathUtils.random(0f, MathUtils.PI2);
            float distance = MathUtils.random(
                    SLIME_SPAWN_MIN_DISTANCE,
                    SLIME_SPAWN_MAX_DISTANCE);

            float spawnX = player.getX()
                    + (float) Math.cos(angle) * distance;

            float spawnY = player.getY()
                    + (float) Math.sin(angle) * distance;

            if (spawnX < WORLD_MIN || spawnX > WORLD_MAX
                    || spawnY < WORLD_MIN || spawnY > WORLD_MAX) {
                continue;
            }

            if (!mapCollision.canMoveSlimeTo(spawnX, spawnY)) {
                continue;
            }

            if (isTooCloseToExistingSlime(spawnX, spawnY)) {
                continue;
            }

            spawnSlimeAt(spawnX, spawnY);
            return true;
        }

        return false;
    }

    private boolean isTooCloseToExistingSlime(float x, float y) {

        for (Slime3 currentSlime : slimes) {

            float dx = currentSlime.getX() - x;
            float dy = currentSlime.getY() - y;

            float distanceSquared = dx * dx + dy * dy;

            if (distanceSquared
                    < SLIME_MIN_SEPARATION * SLIME_MIN_SEPARATION) {
                return true;
            }
        }

        return false;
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

        // Add trees.
        for (MapObject object : layer.getObjects()) {

            if (object instanceof TiledMapTileMapObject) {

                TiledMapTileMapObject tileObject = (TiledMapTileMapObject) object;

                if (isTree(tileObject)) {

                    items.add(new RenderItem(
                            tileObject.getY(),
                            tileObject,
                            null,
                            false));
                }
            }
        }

        // Add the player.
        items.add(new RenderItem(
                player.getY(),
                null,
                null,
                true));

        // Add every living slime and every corpse that is still fading.
        for (Slime3 currentSlime : slimes) {

            items.add(new RenderItem(
                    currentSlime.getY(),
                    null,
                    currentSlime,
                    false));
        }

        // Higher Y values are drawn first.
        items.sort(
                Comparator.comparingDouble(
                        (RenderItem item) -> item.y).reversed());

        for (RenderItem item : items) {

            if (item.tree != null) {

                drawTileObject(item.tree);

            } else if (item.player) {

                player.render(batch);

            } else if (item.slime != null) {

                item.slime.render(batch);
            }
        }
    }

    // TREE CANOPY OCCLUSION

    private void renderTreeCanopies(String layerName) {

        MapLayer layer = map.getLayers().get(layerName);

        if (layer == null) {
            return;
        }

        for (MapObject object : layer.getObjects()) {

            if (!(object instanceof TiledMapTileMapObject)) {
                continue;
            }

            TiledMapTileMapObject tileObject = (TiledMapTileMapObject) object;

            if (!isTree(tileObject)) {
                continue;
            }

            TiledMapTile tile = tileObject.getTile();
            TextureRegion canopy = treeCanopyRegions.get(tile);

            // Cache the cropped canopy region so no new region is allocated each frame.
            if (canopy == null) {
                TextureRegion fullRegion = tile.getTextureRegion();
                canopy = new TextureRegion(
                        fullRegion,
                        0,
                        0,
                        (int) TREE_WIDTH,
                        (int) TREE_CANOPY_HEIGHT);
                treeCanopyRegions.put(tile, canopy);
            }

            float x = tileObject.getX();
            float y = tileObject.getY();
            float width = TREE_WIDTH;
            float height = TREE_CANOPY_HEIGHT;
            float fullHeight = tile.getTextureRegion().getRegionHeight();

            // Keep the cropped top portion aligned with the original full tree.
            batch.draw(
                    canopy,
                    x,
                    y + fullHeight - height,
                    width / 2f,
                    height / 2f,
                    width,
                    height,
                    1f,
                    1f,
                    tileObject.getRotation());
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

        for (Slime3 currentSlime : slimes) {
            currentSlime.dispose();
        }

        slimes.clear();

        if (batch != null)
            batch.dispose();

        if (debugRenderer != null)
            debugRenderer.dispose();

        Gdx.input.setInputProcessor(previousInputProcessor);
    }
}
