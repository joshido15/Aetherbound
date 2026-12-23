
package io.github.some_example_name;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.MapObjects;
import com.badlogic.gdx.maps.objects.PolygonMapObject;
import com.badlogic.gdx.maps.objects.RectangleMapObject;
import com.badlogic.gdx.maps.objects.EllipseMapObject;
import com.badlogic.gdx.maps.objects.PointMapObject;
import com.badlogic.gdx.math.Polygon;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TiledMapTile;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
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
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class FirstScreen implements Screen {

    private static final float VIEW_WIDTH = 960f;
    private static final float VIEW_HEIGHT = 540f;

    private static final float CAMERA_SMOOTH_SPEED = 5f;

    private static final float TREE_WIDTH = 128f;
    private static final float TREE_HEIGHT = 212f;
    private static final int CHOPPABLE_TREE_GID = 6577; // Objects tileset local ID 35.
    private static final int TREE_CHOP_HITS = 5;
    private static final float TREE_ATTACK_FORWARD_OFFSET = 7.5f;
    private static final float TREE_ATTACK_HALF_LENGTH = 7.5f;
    private static final float TREE_ATTACK_HALF_WIDTH = 10f;
    private static final float LOG_MAGNET_RADIUS = 45f;
    private static final float LOG_MAGNET_MIN_SPEED = 85f;
    private static final float LOG_MAGNET_MAX_SPEED = 260f;
    private static final float LOG_AUTO_PICKUP_RADIUS = 13f;
    private static final float LOG_BOUNCE_GRAVITY = 340f;
    private static final float LOG_BOUNCE_RESTITUTION = 0.42f;
    // Objects has firstgid 6542; local tile IDs 15-33 map to GIDs 6557-6575.
    private static final int VEGETATION_FIRST_GID = 6557;
    private static final int VEGETATION_LAST_GID = 6575;
    private static final float VEGETATION_SWAY_RADIUS = 25f;
    private static final float VEGETATION_MAX_SWAY_ANGLE = 14f;
    // The tree split is derived from the top edge of its Tiled collision shape.

    private static final float MIN_ZOOM = 0.5f;
    private static final float MAX_ZOOM = 2.5f;
    private static final float ZOOM_SPEED = 0.1f;
    private static final float DEFAULT_CAMERA_ZOOM = 0.8f;

    private static final float CAMERA_SHAKE_DURATION = 0.18f;
    private static final float CAMERA_SHAKE_INTENSITY = 3f;

    // Enemy spawning for gameplay testing.
    private static final float SLIME_SPAWN_INTERVAL = 6f;
    private static final int MAX_ALIVE_SLIMES = 8;
    // Dedicated caps keep special layer spawns independent of goblin camp guards.
    private static final int MAX_LAYER_SLIME2 = 3;
    private static final int MAX_LAYER_PLANTS = 6;
    // Keep the regular random wave modest; special enemies use their own caps.
    private static final int MAX_REGULAR_ALIVE_SLIMES = MAX_ALIVE_SLIMES - 2;
    private static final int SLIME_SPAWN_ATTEMPTS = 24;
    private static final int MAP_SPAWN_ATTEMPTS = 1600;
    private static final float SLIME_SPAWN_MIN_DISTANCE = 150f;
    private static final float SLIME_SPAWN_MAX_DISTANCE = 230f;
    // Keep newly spawned enemies inside the camera's nearby play area so
    // they are visible instead of producing sounds from far across the map.
    // Enemies appear just beyond the camera boundary, then walk into view.
    private static final float MAP_ENEMY_OFFSCREEN_MARGIN = 55f;
    private static final float MAP_ENEMY_MAX_SPAWN_DISTANCE = 620f;
    private static final float MAP_ANIMAL_MIN_PLAYER_DISTANCE = 180f;
    private static final float SLIME_MIN_SEPARATION = 64f;

    private boolean showCollision = false;
    private boolean showTreeOpacityDebug = false;
    private boolean showWorldCoordinates = false;
    private boolean showControlGuide = false;
    private boolean showFullScreenMap = false;
    private boolean waypointHoverActive = false;
    private float hoveredWaypointX;
    private float hoveredWaypointY;
    private int waypointHoverScreenX;
    private int waypointHoverScreenY;
    private boolean teleportTransitionActive = false;
    private boolean teleportApplied = false;
    private float teleportTransitionTime = 0f;
    private float teleportTargetX;
    private float teleportTargetY;
    private boolean minimapDragging = false;
    private float minimapLastDragX;
    private float minimapLastDragY;
    private float minimapPanX;
    private float minimapPanY;
    private boolean minimapPanInitialized = false;
    // F6 cycles: 0 = localized cutout, 1 = whole-object fade, 2 = transparency off.
    // Start with whole-object fade enabled by default.
    private int transparencyMode = 1;

    private SpriteBatch batch;
    private ShapeRenderer debugRenderer;
    private ShaderProgram objectCutoutShader;

    private static final String OBJECT_CUTOUT_VERTEX_SHADER =
            "attribute vec4 a_position;\n"
            + "attribute vec4 a_color;\n"
            + "attribute vec2 a_texCoord0;\n"
            + "uniform mat4 u_projTrans;\n"
            + "varying vec4 v_color;\n"
            + "varying vec2 v_texCoords;\n"
            + "varying vec2 v_worldPosition;\n"
            + "void main() {\n"
            + "    v_color = a_color;\n"
            + "    v_color.a *= 255.0 / 254.0;\n"
            + "    v_texCoords = a_texCoord0;\n"
            + "    v_worldPosition = a_position.xy;\n"
            + "    gl_Position = u_projTrans * a_position;\n"
            + "}";

    private static final String OBJECT_CUTOUT_FRAGMENT_SHADER =
            "#ifdef GL_ES\n"
            + "precision mediump float;\n"
            + "#endif\n"
            + "uniform sampler2D u_texture;\n"
            + "uniform vec4 u_cutoutRect;\n"
            + "uniform float u_cutoutEnabled;\n"
            + "varying vec4 v_color;\n"
            + "varying vec2 v_texCoords;\n"
            + "varying vec2 v_worldPosition;\n"
            + "void main() {\n"
            + "    vec4 color = texture2D(u_texture, v_texCoords) * v_color;\n"
            + "    if (u_cutoutEnabled > 0.5) {\n"
            + "        vec2 halfSize = u_cutoutRect.zw * 0.5;\n"
            + "        vec2 localPos = v_worldPosition - (u_cutoutRect.xy + halfSize);\n"
            + "        vec2 normalizedPos = localPos / halfSize;\n"
            + "        float ovalDistance = length(normalizedPos);\n"
            + "        float edgeFade = smoothstep(0.70, 1.20, ovalDistance);\n"
            + "        float centerAlpha = 0.42;\n"
            + "        float cutoutAlpha = mix(centerAlpha, 1.0, edgeFade);\n"
            + "        color.a *= cutoutAlpha;\n"
            + "    }\n"
            + "    gl_FragColor = color;\n"
            + "}";

    // Pixel-art status HUD textures.
    private Texture statusGuiTexture;
    private Texture hpBarTexture;
    private Texture manaBarTexture;
    private Texture staminaBarTexture;
    private Texture inventoryPanelTexture;
    private TextureRegion inventorySlotPanelRegion;
    private Texture pauseBoardTexture;
    private final Texture[] pauseButtonTextures = new Texture[7];
    private BitmapFont pauseFont;
    private boolean paused;
    private boolean settingsOpen;
    private float pauseMenuX;
    private float pauseMenuY;
    private float pauseMenuScale;
    private int pressedPauseButton = -1;
    private int hoveredPauseButton = -1;
    private String pauseNotice;
    private float pauseNoticeTimer;

    // Each exported button PNG keeps its original position on the shared 80x132 canvas.
    private static final float[] PAUSE_BUTTON_ROW_CENTERS = {
            25f, 39f, 53f, 67f, 81f, 95f, 109f
    };

    private OrthographicCamera camera;
    private OrthographicCamera minimapCamera;
    private FrameBuffer minimapFrameBuffer;
    private ShaderProgram minimapMaskShader;
    private TextureRegion minimapFrameRegion;
    private Texture minimapTreeIconTexture;
    private Texture minimapLandmarkIconTexture;
    private Texture minimapGoblinCampIconTexture;
    private Texture minimapWaypointIconTexture;
    private Viewport viewport;

    // Wider world dimensions show a much larger area (zoomed farther out).
    private static final float MINIMAP_WORLD_WIDTH = 960f;
    private static final float MINIMAP_WORLD_HEIGHT = 640f;

    private TiledMap map;
    private OrthogonalTiledMapRenderer mapRenderer;
    private final Map<TiledMapTile, TextureRegion> treeCanopyRegions = new HashMap<>();
    private final Map<TiledMapTile, TextureRegion> treeBaseRegions = new HashMap<>();
    private final Map<TiledMapTile, Float> treeBaseHeights = new HashMap<>();
    private final Map<Long, Integer> treeDamage = new HashMap<>();
    private final Map<Long, Integer> treeRequiredHits = new HashMap<>();
    private final Map<Long, RespawningObject> respawningObjects = new HashMap<>();
    private static final float SMALL_OBJECT_RESPAWN_SECONDS = 120f;
    private static final float SMALL_TREE_RESPAWN_SECONDS = 180f;
    private static final float MEDIUM_TREE_RESPAWN_SECONDS = 240f;
    private static final float LARGE_TREE_RESPAWN_SECONDS = 300f;
    private final List<TreeChipParticle> treeChipParticles = new ArrayList<>();
    private final List<TreeDrop> treeDrops = new ArrayList<>();
    private final Map<Long, Float> bushStepParticleCooldowns = new HashMap<>();
    private final Map<Long, Float> treeShakeTimers = new HashMap<>();
    private static final float TREE_SHAKE_DURATION = 0.20f;
    private static final float TREE_SHAKE_INTENSITY = 3.0f;
    private Texture treeLogTexture;
    private Texture fa2193DropTexture;
    // Shared 64x64-folder icons keyed by the supplied fc item ID.
    private final Map<Integer, Texture> entityDropIcons = new HashMap<>();
    private final Map<Texture, TextureRegion> inventoryIconRegions = new HashMap<>();
    private final Set<Object> dropCountedEntities = new HashSet<>();
    private int lastTreeChopAttackSequence = -1;
    private int collectedLogs;
    // Missions advance automatically after the active objective is completed.
    private static final int MISSION_TREE_GOAL = 1;
    private static final int MISSION_LOG_GOAL = 10;
    private static final int MISSION_TELEPORT_GOAL = 1;
    private static final int MISSION_ENEMY_GOAL = 10;
    private int activeMissionIndex;
    private int missionTreesChopped;
    private int missionTeleportsUsed;
    private int missionEnemiesDefeated;
    private final Set<SlimeEnemy> missionCountedEnemies = new HashSet<>();
    private static final int MAX_INVENTORY_SLOTS = 10;
    private static final int MAX_ITEMS_PER_STACK = 64;
    private final List<InventoryStack> inventoryItems = new ArrayList<>();

    private static class InventoryStack {
        final Texture texture;
        int count;

        InventoryStack(Texture texture) {
            this.texture = texture;
            this.count = 1;
        }
    }

    private boolean canAddInventoryItem(Texture texture) {
        if (texture == null) return false;

        for (InventoryStack stack : inventoryItems) {
            if (stack.texture == texture && stack.count < MAX_ITEMS_PER_STACK) {
                return true;
            }
        }
        return inventoryItems.size() < MAX_INVENTORY_SLOTS;
    }

    private boolean addInventoryItem(Texture texture) {
        if (!canAddInventoryItem(texture)) return false;

        for (InventoryStack stack : inventoryItems) {
            if (stack.texture == texture && stack.count < MAX_ITEMS_PER_STACK) {
                stack.count++;
                return true;
            }
        }

        inventoryItems.add(new InventoryStack(texture));
        return true;
    }

    private Player player;
    private final List<SlimeEnemy> slimes = new ArrayList<>();
    // Cached occupied cells avoid random misses across the large sparse layer bounds.
    private final Map<String, List<Vector2>> enemySpawnLayerCells = new HashMap<>();
    private final List<FarmAnimal> farmAnimals = new ArrayList<>();
    private final List<WildAnimal> wildAnimals = new ArrayList<>();
    private float slimeSpawnTimer;
    // Layer-based special enemies spawn less often than the regular enemy wave.
    private float slime3LayerSpawnTimer = MathUtils.random(12f, 20f);
    private float plantLayerSpawnTimer = MathUtils.random(18f, 28f);
    private float nextSlime3LayerSpawn = MathUtils.random(22f, 34f);
    private float nextPlantLayerSpawn = MathUtils.random(28f, 42f);
    private boolean autoEnemySpawning = true;
    private float respawnTimer;

    // Targeting and cinematic state for the Q-key ultimate.
    private boolean ultimateTargeting;
    private float ultimateTargetX;
    private float ultimateTargetY;
    private float ultimateCinematicTime;
    private float ultimateImpactShakeTimer;
    private boolean ultimateImpactShakeTriggered;
    private float ultimateCameraReturnTime;
    private float ultimateBaseZoom;
    private float ultimateBaseCameraX;
    private float ultimateBaseCameraY;
    private static final float ULTIMATE_SLOW_MOTION = 0.16f;
    // One-second lead-in + six opening frames + half-second post-opening hold.
    private static final float ULTIMATE_PRE_DELAY = 1.0f;
    private static final float ULTIMATE_POST_DELAY = 0.3f;
    private static final float ULTIMATE_OPENING_DURATION = 0.48f;
    private static final float ULTIMATE_CINEMATIC_DURATION =
            ULTIMATE_PRE_DELAY + ULTIMATE_OPENING_DURATION + ULTIMATE_POST_DELAY;
    private static final float ULTIMATE_ZOOM_IN_DURATION = 1.5f;
    private static final float ULTIMATE_CAMERA_RETURN_DURATION = 0.55f;
    private static final float ULTIMATE_CAMERA_ZOOM = 0.35f;

    // Screen-owned audio resources for the current gameplay test.
    private Music backgroundMusic;
    private Sound slimeAttackSound;
    private Sound slimeMoveSound;
    private Sound enemyHitSound;
    private Sound playerLandingSound;
    private Sound fireboltImpactSound;
    private Sound uiHoverSound;
    private Sound uiConfirmSound;
    private Sound uiDeclineSound;
    private Sound uiDeniedSound;
    private Sound uiPauseSound;
    private Sound uiUnpauseSound;

    private Sound playerAttackSound;
    private Sound playerDashSound;
    private Sound playerJumpSound;
    private Sound playerMoveSound;
    private Sound fireUltimateInitialSound;
    private Sound fireUltimateDurationSound;
    private long fireUltimateDurationSoundId = -1L;
    private static final float FIRE_ULTIMATE_SOUND_FADE_DURATION = 1.0f;
    private boolean fireUltimateDurationSoundFading;
    private float fireUltimateDurationSoundFadeElapsed;
    private float fireUltimateDurationSoundFadeStartVolume;

    private Stage audioStage;
    private Skin audioSkin;
    private Slider playerVolumeSlider;
    private Slider enemyVolumeSlider;
    private Slider musicVolumeSlider;

    private Slider playerAttackVolumeSlider;
    private Slider playerDashVolumeSlider;
    private Slider playerJumpVolumeSlider;
    private Slider playerMoveVolumeSlider;
    private Slider enemyAttackVolumeSlider;
    private Slider enemyMoveVolumeSlider;

    private long playerAttackSoundId = -1L;
    private long playerDashSoundId = -1L;
    private long playerJumpSoundId = -1L;
    private long playerMoveSoundId = -1L;
    private long slimeAttackSoundId = -1L;
    private long slimeMoveSoundId = -1L;

    private int previousPlayerAttackSequence;
    private boolean playerWasDashing;
    private boolean playerWasJumping;
    private float playerMoveSoundTimer;

    // Per-slime state prevents attack sounds from repeating every frame.
    private final Map<SlimeEnemy, Boolean> slimeWasAttacking = new HashMap<>();
    private final Map<SlimeEnemy, Float> slimeMoveSoundTimers = new HashMap<>();

    private static final float SLIME_MOVE_SOUND_INTERVAL = 0.55f;
    private static final float PLAYER_MOVE_SOUND_INTERVAL = 0.32f;
    private static final float PLAYER_GRASS_STEP_VOLUME = 0.35f;
    private static final float AUTO_RESPAWN_DELAY = 2f;

    // Each sound trigger randomly selects one of five playback pitches.
    private static final float[] SFX_PITCH_LEVELS = {
            1.5f, 1.25f, 1.0f, 0.85f, 0.7f
    };
    private static final float DEFAULT_PLAYER_VOLUME = 0.8f;
    private static final float DEFAULT_ENEMY_VOLUME = 0.61f;
    private static final float DEFAULT_MUSIC_VOLUME = 0.05f;

    private MapCollision mapCollision;

    private InputProcessor previousInputProcessor;

    private float cameraFollowX;
    private float cameraFollowY;
    private float cameraShakeTimer;

    // Movement sampled each frame to make nearby grass and flowers react to walking.
    private float playerStepX;
    private float playerStepY;
    private boolean playerWalking;
    private float vegetationAnimationTime;
    private final Map<TiledMapTile, TextureRegion[]> vegetationSlices = new HashMap<>();
    private static final float ULTIMATE_IMPACT_SHAKE_DURATION = 0.85f;
    private static final float ULTIMATE_IMPACT_SHAKE_INTENSITY = 18f;

    private static class TreeChipParticle {
        TextureRegion region;
        float x;
        float y;
        float velocityX;
        float velocityY;
        float rotation;
        float rotationSpeed;
        float life;
        float maxLife;

        TreeChipParticle(TextureRegion region, float x, float y,
                         float velocityX, float velocityY,
                         float rotationSpeed, float life) {
            this.region = region;
            this.x = x;
            this.y = y;
            this.velocityX = velocityX;
            this.velocityY = velocityY;
            this.rotationSpeed = rotationSpeed;
            this.life = life;
            this.maxLife = life;
        }
    }

    private static class TreeDrop {
        float x;
        float groundY;
        float bounceHeight;
        float velocityX;
        float verticalVelocity;
        float magnetDelay;
        Texture texture;

        TreeDrop(float x, float groundY, float velocityX, float verticalVelocity,
                 Texture texture) {
            this.x = x;
            this.groundY = groundY;
            this.velocityX = velocityX;
            this.verticalVelocity = verticalVelocity;
            this.texture = texture;
            this.magnetDelay = MathUtils.random(1.0f, 1.4f);
        }
    }

    private static class RespawningObject {
        final int cellX;
        final int cellY;
        final TiledMapTileLayer.Cell originalCell;
        final TiledMapTileLayer.Cell originalForegroundCell;
        float remainingSeconds;

        RespawningObject(int cellX, int cellY,
                         TiledMapTileLayer.Cell originalCell,
                         TiledMapTileLayer.Cell originalForegroundCell,
                         float remainingSeconds) {
            this.cellX = cellX;
            this.cellY = cellY;
            this.originalCell = originalCell;
            this.originalForegroundCell = originalForegroundCell;
            this.remainingSeconds = remainingSeconds;
        }
    }

    private static class RenderItem {

        float y;
        SlimeEnemy slime;
        FarmAnimal animal;
        WildAnimal wildAnimal;
        boolean player;
        TiledMapTile objectTile;
        float objectX;
        float objectY;
        boolean treeCanopy;

        RenderItem(float y, SlimeEnemy slime, boolean player) {
            this.y = y;
            this.slime = slime;
            this.animal = null;
            this.wildAnimal = null;
            this.player = player;
        }

        RenderItem(float y, FarmAnimal animal) {
            this.y = y;
            this.slime = null;
            this.animal = animal;
            this.wildAnimal = null;
            this.player = false;
        }

        RenderItem(float y, WildAnimal animal) {
            this.y = y;
            this.slime = null;
            this.animal = null;
            this.wildAnimal = animal;
            this.player = false;
        }

        RenderItem(float y, TiledMapTile objectTile, float objectX, float objectY) {
            this(y, objectTile, objectX, objectY, false);
        }

        RenderItem(float y, TiledMapTile objectTile, float objectX, float objectY,
                   boolean treeCanopy) {
            this.y = y;
            this.objectTile = objectTile;
            this.objectX = objectX;
            this.objectY = objectY;
            this.treeCanopy = treeCanopy;
        }
    }

    @Override
    public void show() {

        batch = new SpriteBatch();
        createObjectCutoutShader();
        minimapTreeIconTexture = new Texture(
                Gdx.files.internal("Maps/Map_test/Objects/Icons/64x64/fc46.png"));
        minimapLandmarkIconTexture = new Texture(
                Gdx.files.internal("Maps/Map_test/Objects/Icons/64x64/fc35.png"));
        minimapGoblinCampIconTexture = new Texture(
                Gdx.files.internal("Maps/Map_test/Objects/Icons/64x64/fc40.png"));
        minimapWaypointIconTexture = new Texture(
                Gdx.files.internal("Maps/Map_test/Objects/Icons/64x64/fc41.png"));

        statusGuiTexture = new Texture(Gdx.files.internal("ui/hud/Character Status GUI.png"));
        hpBarTexture = new Texture(Gdx.files.internal("ui/hud/HP bar.png"));
        manaBarTexture = new Texture(Gdx.files.internal("ui/hud/Mana Bar.png"));
        staminaBarTexture = new Texture(Gdx.files.internal("ui/hud/Stamina Bar.png"));
        inventoryPanelTexture = new Texture(Gdx.files.internal("ui/Game UI/Action_panel.png"));
        // Crop the horizontal inventory slot row from Action_panel.png.
        // Source rectangle: (12, 44) with a width of 167 and height of 20 pixels.
        inventorySlotPanelRegion = new TextureRegion(
                inventoryPanelTexture, 12, 44, 167, 20);
        pauseBoardTexture = new Texture(Gdx.files.internal("ui/pause/Pause_Menu-Pause.png"));
        String[] pauseButtonFiles = {
                "resume", "settings", "inventory", "equipment", "shop", "craft", "quit"
        };
        for (int i = 0; i < pauseButtonFiles.length; i++) {
            pauseButtonTextures[i] = new Texture(Gdx.files.internal(
                    "ui/pause/Pause_Menu-" + pauseButtonFiles[i] + ".png"));
        }
        pauseFont = new BitmapFont();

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

        // Load the updated Tiled map, including its infinite-map chunks.
        map = new InfiniteTmxMapLoader()
                .load("Maps/Map_test/Base.tmx");

        mapRenderer = new OrthogonalTiledMapRenderer(map, 1f);
        treeLogTexture = new Texture(Gdx.files.internal(
                "Maps/Map_test/Objects/Icons/16x16/fa109.png"));
        fa2193DropTexture = new Texture(Gdx.files.internal(
                "Maps/Map_test/Objects/Icons/16x16/fa2193.png"));

        // The fc IDs supplied for loot correspond to fc1xxx filenames in the
        // 64x64 icon folder (the folder's icon numbering starts at 1000).
        int[] entityDropIconIds = {
                675, 676, 677, 225, 231, 237, 232, 227, 234,
                233, 228, 559, 558, 543, 486, 481, 485, 488, 482
        };
        for (int iconId : entityDropIconIds) {
            String iconPath = "Maps/Map_test/Objects/Icons/64x64/fc"
                    + iconId + ".png";
            Texture icon = new Texture(Gdx.files.internal(iconPath));
            icon.setFilter(Texture.TextureFilter.Nearest,
                    Texture.TextureFilter.Nearest);
            entityDropIcons.put(iconId, icon);

            // Measure only the visible pixels so transparent padding in
            // different icon files does not change their apparent size.
            Pixmap iconPixmap = new Pixmap(Gdx.files.internal(iconPath));
            int minX = iconPixmap.getWidth();
            int minY = iconPixmap.getHeight();
            int maxX = -1;
            int maxY = -1;
            for (int y = 0; y < iconPixmap.getHeight(); y++) {
                for (int x = 0; x < iconPixmap.getWidth(); x++) {
                    if (((iconPixmap.getPixel(x, y) >>> 24) & 0xff) > 0) {
                        minX = Math.min(minX, x);
                        minY = Math.min(minY, y);
                        maxX = Math.max(maxX, x);
                        maxY = Math.max(maxY, y);
                    }
                }
            }
            if (maxX >= minX && maxY >= minY) {
                inventoryIconRegions.put(icon, new TextureRegion(
                        icon, minX, minY,
                        maxX - minX + 1, maxY - minY + 1));
            }
            iconPixmap.dispose();
        }

        // The two Tiled object layers are matching copies. Hide both from the
        // normal map pass to prevent duplicate draws; the depth-sorted object
        // pass draws the Background_Objects copy with the player and enemies.
        MapLayer backgroundTreeLayer = map.getLayers().get("Background_Objects");
        if (backgroundTreeLayer != null) {
            backgroundTreeLayer.setVisible(false);
        }

        MapLayer foregroundTreeLayer = map.getLayers().get("Foreground_Objects");
        if (foregroundTreeLayer != null) {
            foregroundTreeLayer.setVisible(false);
        }

        mapRenderer.setView(camera);

        // Load and start the provided background music.
        backgroundMusic = Gdx.audio.newMusic(
                Gdx.files.internal("Sounds/Enemy/background_music.mp3"));
        backgroundMusic.setLooping(true);
        backgroundMusic.setVolume(
                Gdx.app.getPreferences("AetherboundSettings")
                        .getFloat("musicVolume", DEFAULT_MUSIC_VOLUME));
        backgroundMusic.play();

        // Load the Slime1 sound effects for this test.
        slimeAttackSound = loadSoundSafely("Sounds/Enemy/enemy_slime_attack.wav");
        slimeMoveSound = loadSoundSafely("Sounds/Enemy/enemy_slime_move.wav");
        enemyHitSound = loadSoundSafely("Sounds/Player_Movement/61_Hit_03.wav");
        playerLandingSound = loadSoundSafely("Sounds/Player_Movement/45_Landing_01.wav");
        fireboltImpactSound = loadSoundSafely("Sounds/Atk_Magic/04_Fire_explosion_04_medium.wav");
        uiHoverSound = loadSoundSafely("Sounds/UI_Menu/001_Hover_01.wav");
        uiConfirmSound = loadSoundSafely("Sounds/UI_Menu/013_Confirm_03.wav");
        uiDeclineSound = loadSoundSafely("Sounds/UI_Menu/029_Decline_09.wav");
        uiDeniedSound = loadSoundSafely("Sounds/UI_Menu/033_Denied_03.wav");
        uiPauseSound = loadSoundSafely("Sounds/UI_Menu/092_Pause_04.wav");
        uiUnpauseSound = loadSoundSafely("Sounds/UI_Menu/098_Unpause_04.wav");

        // Load the player sound effects already provided in assets/Sounds.
        playerAttackSound = loadSoundSafely("Sounds/player_attack.wav");
        playerDashSound = loadSoundSafely("Sounds/Player_Movement/30_Jump_03.wav");
        playerJumpSound = loadSoundSafely("Sounds/Player_Movement/30_Jump_03.wav");
        playerMoveSound = loadSoundSafely("Sounds/Player_Movement/03_Step_grass_03.wav");
        fireUltimateInitialSound = loadSoundSafely("audio/skills/fire_ultimate/explosion_initial.wav");
        fireUltimateDurationSound = loadSoundSafely("audio/skills/fire_ultimate/bomb_duration.wav");

        // Player spawns at the center of Tiled tile coordinate (8, -2).
        player = new Player();
        player.setPosition(Player.SPAWN_X, Player.SPAWN_Y);

        // Start the camera directly on the player so the first frame is centered too.
        cameraFollowX = player.getX();
        cameraFollowY = player.getY();
        camera.position.set(cameraFollowX, cameraFollowY, 0f);
        camera.update();

        // Map collision
        // Include the collision edges from each elevated land layer, plus
        // the background object layer for tree trunks and other solid objects.
        mapCollision = new MapCollision(
                map,
                "BaseLand",
                "2ndLayer_Land",
                "3rdLayer_Land",
                "4rthLayer_Land",
                "Background_Objects",
                "Interactable_Objects");

        player.setMapCollision(mapCollision);
        spawnFarmAnimals();
        spawnWildAnimals();
        spawnGoblinCampGuards();

        // Goblin Camp guards are placed at startup; automatic roaming spawns
        // remain controlled separately by the existing beta-test toggle.

        // Temporary audio controls.
        createAudioControls();

        // Mouse wheel zoom. The multiplexer also lets the sliders receive input.
        previousInputProcessor = Gdx.input.getInputProcessor();
        InputAdapter targetingInput = new InputAdapter() {
            @Override
            public boolean keyDown(int keycode) {
                if (keycode == com.badlogic.gdx.Input.Keys.ESCAPE && showFullScreenMap) {
                    showFullScreenMap = false;
                    Gdx.app.log("Minimap", "Full-screen map closed");
                    return true;
                }

                if (keycode == com.badlogic.gdx.Input.Keys.M && !paused && !ultimateTargeting) {
                    showFullScreenMap = !showFullScreenMap;
                    minimapDragging = false;
                    if (showFullScreenMap) {
                        minimapPanX = player.getX();
                        minimapPanY = player.getY();
                        minimapPanInitialized = true;
                    }
                    Gdx.app.log("Minimap", showFullScreenMap
                            ? "Full-screen map ON (drag to explore; press M or ESC to close)"
                            : "Full-screen map OFF");
                    return true;
                }
                // While the map is open, block gameplay keys so no actions can
                // be queued; only M and Esc are accepted to close the map.
                if (showFullScreenMap) return true;

                if (keycode == com.badlogic.gdx.Input.Keys.H && !paused && !ultimateTargeting) {
                    showControlGuide = !showControlGuide;
                    return true;
                }

                if (keycode == com.badlogic.gdx.Input.Keys.F4 && !paused && !ultimateTargeting) {
                    showWorldCoordinates = !showWorldCoordinates;
                    Gdx.app.log("World Coordinates", showWorldCoordinates ? "ON" : "OFF");
                    return true;
                }

                if (keycode == com.badlogic.gdx.Input.Keys.F7 && !paused && !ultimateTargeting) {
                    copyPlayerWorldPosition();
                    return true;
                }

                if (keycode == com.badlogic.gdx.Input.Keys.F3 && !paused && !ultimateTargeting) {
                    showCollision = !showCollision;
                    Gdx.app.log("Collision Visuals", showCollision ? "ON" : "OFF");
                    return true;
                }

                if (keycode == com.badlogic.gdx.Input.Keys.F5 && !paused && !ultimateTargeting) {
                    showTreeOpacityDebug = !showTreeOpacityDebug;
                    Gdx.app.log("Tree Opacity Detection Visual",
                            showTreeOpacityDebug ? "ON" : "OFF");
                    return true;
                }

                if (keycode == com.badlogic.gdx.Input.Keys.F6 && !paused && !ultimateTargeting) {
                    transparencyMode = (transparencyMode + 1) % 3;
                    String modeName = transparencyMode == 0
                            ? "Localized character cutout"
                            : transparencyMode == 1
                                    ? "Whole-object fade"
                                    : "Transparency OFF";
                    Gdx.app.log("Tree Transparency Mode", modeName);
                    return true;
                }

                if (keycode == com.badlogic.gdx.Input.Keys.T && !paused && !ultimateTargeting) {
                    autoEnemySpawning = !autoEnemySpawning;
                    slimeSpawnTimer = 0f;
                    Gdx.app.log("Enemy Spawning", "Automatic spawning "
                            + (autoEnemySpawning ? "ON" : "OFF"));
                    return true;
                }

                if (!paused && !ultimateTargeting) {
                    int enemyKey = keycode - com.badlogic.gdx.Input.Keys.NUM_1;
                    if (enemyKey >= 0 && enemyKey <= 8) {
                        spawnSpecificEnemyNearPlayer(enemyKey);
                        return true;
                    }
                }

                if (keycode == com.badlogic.gdx.Input.Keys.Q && !paused
                        && !ultimateTargeting && player.canStartFireUltimate()) {
                    ultimateTargeting = true;
                    player.setUltimateTargeting(true);
                    ultimateTargetX = player.getX();
                    ultimateTargetY = player.getY();
                    return true;
                }
                if (keycode == com.badlogic.gdx.Input.Keys.ESCAPE && ultimateTargeting) {
                    ultimateTargeting = false;
                    player.setUltimateTargeting(false);
                    return true;
                }
                return false;
            }

            @Override
            public boolean mouseMoved(int screenX, int screenY) {
                if (!ultimateTargeting) return false;
                Vector2 point = viewport.unproject(new Vector2(screenX, screenY));
                ultimateTargetX = point.x;
                ultimateTargetY = point.y;
                return true;
            }

            @Override
            public boolean touchDragged(int screenX, int screenY, int pointer) {
                return mouseMoved(screenX, screenY);
            }

            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                if (!ultimateTargeting || button != com.badlogic.gdx.Input.Buttons.LEFT) return false;
                Vector2 point = viewport.unproject(new Vector2(screenX, screenY));
                ultimateTargetX = point.x;
                ultimateTargetY = point.y;
                player.castFireUltimateAt(ultimateTargetX, ultimateTargetY);
                player.suppressNextMouseAttack();
                player.setUltimateTargeting(false);
                ultimateTargeting = false;
                ultimateCinematicTime = ULTIMATE_CINEMATIC_DURATION;
                ultimateImpactShakeTimer = 0f;
                ultimateImpactShakeTriggered = false;
                ultimateCameraReturnTime = 0f;
                ultimateBaseZoom = camera.zoom;
                ultimateBaseCameraX = cameraFollowX;
                ultimateBaseCameraY = cameraFollowY;
                return true;
            }
        };

        InputAdapter cameraInput = new InputAdapter() {

            @Override
            public boolean mouseMoved(int screenX, int screenY) {
                if (!showFullScreenMap) {
                    waypointHoverActive = false;
                    return false;
                }
                updateWaypointHover(screenX, screenY);
                return waypointHoverActive;
            }

            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                if (button != com.badlogic.gdx.Input.Buttons.LEFT || paused || ultimateTargeting) {
                    return false;
                }

                float screenWidth = Gdx.graphics.getWidth();
                float screenHeight = Gdx.graphics.getHeight();
                if (showFullScreenMap) {
                    updateWaypointHover(screenX, screenY);
                    if (waypointHoverActive) {
                        teleportTargetX = hoveredWaypointX;
                        teleportTargetY = hoveredWaypointY;
                        teleportTransitionTime = 0f;
                        teleportApplied = false;
                        teleportTransitionActive = true;
                        showFullScreenMap = false;
                        minimapDragging = false;
                        waypointHoverActive = false;
                        return true;
                    }
                    waypointHoverActive = false;
                    minimapDragging = true;
                    minimapLastDragX = screenX;
                    minimapLastDragY = screenHeight - screenY;
                    return true;
                }

                float uiScale = screenHeight / VIEW_HEIGHT;
                float diameter = 174f * uiScale;
                float margin = 14f * uiScale;
                float mapX = screenWidth - diameter - margin;
                float mapY = screenHeight - diameter - margin;
                float clickX = screenX;
                float clickY = screenHeight - screenY;
                float centerX = mapX + diameter * 0.5f;
                float centerY = mapY + diameter * 0.5f;
                float dx = clickX - centerX;
                float dy = clickY - centerY;
                if (dx * dx + dy * dy <= diameter * diameter * 0.25f) {
                    showFullScreenMap = true;
                    minimapPanX = player.getX();
                    minimapPanY = player.getY();
                    minimapPanInitialized = true;
                    Gdx.app.log("Minimap", "Full-screen map opened by clicking minimap");
                    return true;
                }
                return false;
            }

            @Override
            public boolean touchDragged(int screenX, int screenY, int pointer) {
                if (!showFullScreenMap || !minimapDragging) return false;

                float screenWidth = Math.max(1f, Gdx.graphics.getWidth());
                float screenHeight = Math.max(1f, Gdx.graphics.getHeight());
                float aspect = screenWidth / screenHeight;
                float mapWorldWidth = MINIMAP_WORLD_WIDTH * 2.5f;
                float mapWorldHeight = mapWorldWidth / Math.max(0.1f, aspect);
                float currentX = screenX;
                float currentY = screenHeight - screenY;
                float deltaX = currentX - minimapLastDragX;
                float deltaY = currentY - minimapLastDragY;

                // Move the map with the pointer (grab-and-drag navigation).
                minimapPanX -= deltaX * mapWorldWidth / screenWidth;
                minimapPanY -= deltaY * mapWorldHeight / screenHeight;
                minimapLastDragX = currentX;
                minimapLastDragY = currentY;
                return true;
            }

            @Override
            public boolean touchUp(int screenX, int screenY, int pointer, int button) {
                if (!minimapDragging) return false;
                minimapDragging = false;
                return true;
            }

            @Override
            public boolean scrolled(float amountX, float amountY) {

                if (ultimateTargeting) return true;

                // After the ultimate, ultimateBaseZoom is the normal camera
                // zoom restored every frame. Update it alongside the live zoom
                // so mouse-wheel changes are not overwritten by the render loop.
                float targetZoom = ultimateBaseZoom > 0f
                        ? ultimateBaseZoom : camera.zoom;

                if (amountY > 0) {
                    targetZoom += ZOOM_SPEED;
                }

                if (amountY < 0) {
                    targetZoom -= ZOOM_SPEED;
                }

                targetZoom = MathUtils.clamp(
                        targetZoom,
                        MIN_ZOOM,
                        MAX_ZOOM);

                camera.zoom = targetZoom;
                if (ultimateBaseZoom > 0f) {
                    ultimateBaseZoom = targetZoom;
                }

                camera.update();

                return true;
            }
        };

        audioStage.getRoot().setVisible(false);

        InputAdapter pauseInput = new InputAdapter() {
            @Override
            public boolean keyDown(int keycode) {
                if (keycode == com.badlogic.gdx.Input.Keys.ESCAPE && ultimateTargeting) {
                    ultimateTargeting = false;
                    player.setUltimateTargeting(false);
                    playUiSound(uiDeclineSound);
                    return true;
                }
                if (keycode == com.badlogic.gdx.Input.Keys.ESCAPE && showFullScreenMap) {
                    showFullScreenMap = false;
                    minimapDragging = false;
                    Gdx.app.log("Minimap", "Full-screen map closed");
                    return true;
                }
                if (keycode == com.badlogic.gdx.Input.Keys.ESCAPE) {
                    paused = !paused;
                    playUiSound(paused ? uiPauseSound : uiUnpauseSound);
                    settingsOpen = false;
                    pauseNotice = null;
                    pressedPauseButton = -1;
                    hoveredPauseButton = -1;
                    audioStage.getRoot().setVisible(false);
                    return true;
                }
                return paused;
            }

            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                if (!paused) return false;

                float localX = getPauseMenuLocalX(screenX);
                float localY = getPauseMenuLocalY(screenY);

                if (isPauseCloseButton(localX, localY)) {
                    closePauseMenu();
                    return true;
                }

                pressedPauseButton = getPauseButtonAt(localX, localY);
                if (pressedPauseButton >= 0) return true;

                // Let the audio mixer receive clicks outside the pause board.
                return !settingsOpen;
            }

            @Override
            public boolean touchUp(int screenX, int screenY, int pointer, int button) {
                if (!paused) return false;

                int releasedButton = getPauseButtonAt(
                        getPauseMenuLocalX(screenX), getPauseMenuLocalY(screenY));
                if (pressedPauseButton >= 0) {
                    if (releasedButton == pressedPauseButton) {
                        activatePauseButton(pressedPauseButton);
                    }
                    pressedPauseButton = -1;
                    return true;
                }
                // Do not block slider release events in the audio mixer.
                return !settingsOpen;
            }

            @Override
            public boolean mouseMoved(int screenX, int screenY) {
                if (!paused) return false;
                int previousHover = hoveredPauseButton;
                hoveredPauseButton = getPauseButtonAt(
                        getPauseMenuLocalX(screenX), getPauseMenuLocalY(screenY));
                if (hoveredPauseButton >= 0 && hoveredPauseButton != previousHover) playUiSound(uiHoverSound);
                return hoveredPauseButton >= 0 || !settingsOpen;
            }

            @Override
            public boolean touchDragged(int screenX, int screenY, int pointer) {
                if (!paused) return false;
                int previousHover = hoveredPauseButton;
                hoveredPauseButton = getPauseButtonAt(
                        getPauseMenuLocalX(screenX), getPauseMenuLocalY(screenY));
                if (hoveredPauseButton >= 0 && hoveredPauseButton != previousHover) playUiSound(uiHoverSound);
                return hoveredPauseButton >= 0 || !settingsOpen;
            }
        };

        Gdx.input.setInputProcessor(
                new InputMultiplexer(pauseInput, targetingInput, audioStage, cameraInput));
    }

    @Override
    public void render(float delta) {

        updateTeleportTransition(delta);

        // Clear the previous frame before drawing the map and actors.
        // Without this, old pixels remain and create severe visual trails.
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        if (!paused && !showFullScreenMap && !teleportTransitionActive) {
            playerStepX = 0f;
            playerStepY = 0f;
            playerWalking = false;

            float worldDelta = (ultimateTargeting || ultimateCinematicTime > 0f)
                    ? delta * ULTIMATE_SLOW_MOTION : delta;
            if (ultimateCinematicTime > 0f) {
                ultimateCinematicTime = Math.max(0f, ultimateCinematicTime - delta);
                if (ultimateCinematicTime == 0f) {
                    // Start the camera and letterbox return only after the opening animation.
                    ultimateCameraReturnTime = ULTIMATE_CAMERA_RETURN_DURATION;
                }
            } else if (ultimateCameraReturnTime > 0f) {
                ultimateCameraReturnTime = Math.max(0f, ultimateCameraReturnTime - delta);
            }
            float previousPlayerX = player.getX();
            float previousPlayerY = player.getY();
            int previousAttackSequence = player.getAttackSequence();
            boolean wasDashing = player.isDashing();
            boolean wasJumping = player.isJumping();

            if (!ultimateTargeting) {
                updateFireboltTarget();
                player.update(worldDelta, delta);
                handleTreeChopping();
                
                playerStepX = player.getX() - previousPlayerX;
                playerStepY = player.getY() - previousPlayerY;
                float stepDistanceSquared = playerStepX * playerStepX
                        + playerStepY * playerStepY;
                playerWalking = !player.isDead()
                        && !player.isJumping()
                        && !player.isDashing()
                        && stepDistanceSquared > 0.04f;
                updateBushStepParticles(worldDelta);
            }
            vegetationAnimationTime += worldDelta;
            updateTreeChipParticles(worldDelta);
            updateTreeShakeEffects(worldDelta);
            updateTreeDrops(worldDelta);
            updateRespawningObjects(worldDelta);

            // Trigger one strong camera shake when the bomb first appears.
            if (player.isFireUltimateActive() && !ultimateImpactShakeTriggered) {
                ultimateImpactShakeTimer = ULTIMATE_IMPACT_SHAKE_DURATION;
                ultimateImpactShakeTriggered = true;
            }

            updatePlayerAudio(
                    worldDelta,
                    previousPlayerX,
                    previousPlayerY,
                    previousAttackSequence,
                    wasDashing,
                    wasJumping);

            updateSlimes(worldDelta);
            updateFarmAnimals(worldDelta);
            updateWildAnimals(worldDelta);

            // Play each ultimate sound exactly when its animation phase begins.
            if (player.consumeFireUltimateInitialSoundEvent() && fireUltimateInitialSound != null) {
                fireUltimateInitialSound.play(Math.min(1f, playerVolumeSlider.getValue() * 1.5f), getRandomSfxPitch(), 0f);
            }
            if (player.consumeFireUltimateDurationSoundEvent() && fireUltimateDurationSound != null) {
                if (fireUltimateDurationSoundId != -1L) {
                    fireUltimateDurationSound.stop(fireUltimateDurationSoundId);
                }
                fireUltimateDurationSoundFadeStartVolume =
                        playerVolumeSlider.getValue() * 0.75f;
                fireUltimateDurationSoundId = fireUltimateDurationSound.loop(
                        fireUltimateDurationSoundFadeStartVolume,
                        getRandomSfxPitch(),
                        0f);
                fireUltimateDurationSoundFading = false;
                fireUltimateDurationSoundFadeElapsed = 0f;
            }
            if (player.consumeFireUltimateStopSoundEvent()
                    && fireUltimateDurationSoundId != -1L) {
                // Let the lingering fire audio fade naturally after the visual disappears.
                fireUltimateDurationSoundFading = true;
                fireUltimateDurationSoundFadeElapsed = 0f;
            }

            if (fireUltimateDurationSoundFading
                    && fireUltimateDurationSoundId != -1L) {
                fireUltimateDurationSoundFadeElapsed += delta;
                float fadeProgress = MathUtils.clamp(
                        fireUltimateDurationSoundFadeElapsed
                                / FIRE_ULTIMATE_SOUND_FADE_DURATION,
                        0f,
                        1f);
                fireUltimateDurationSound.setVolume(
                        fireUltimateDurationSoundId,
                        fireUltimateDurationSoundFadeStartVolume * (1f - fadeProgress));

                if (fadeProgress >= 1f) {
                    fireUltimateDurationSound.stop(fireUltimateDurationSoundId);
                    fireUltimateDurationSoundId = -1L;
                    fireUltimateDurationSoundFading = false;
                }
            }

            // Pull nearby enemies toward the selected blast center during the fire duration.
            if (player.isFireUltimateActive()) {
                for (SlimeEnemy enemy : slimes) {
                    enemy.pullToward(player.getFireUltimateX(), player.getFireUltimateY(), 95f, worldDelta);
                }
            }

            // Automatically respawn two seconds after the player dies.
            if (player.isDead()) {
                respawnTimer += delta;
                if (respawnTimer >= AUTO_RESPAWN_DELAY) {
                    player.resetPlayer();
                    respawnTimer = 0f;
                }
            } else {
                respawnTimer = 0f;
            }

            // Smooth camera follow
            float smooth = 1f - (float) Math.exp(
                    -CAMERA_SMOOTH_SPEED * delta);

            if (ultimateCinematicTime > 0f) {
                float elapsed = ULTIMATE_CINEMATIC_DURATION - ultimateCinematicTime;
                float progress = MathUtils.clamp(elapsed / ULTIMATE_ZOOM_IN_DURATION, 0f, 1f);
                float eased = progress * progress * (3f - 2f * progress);
                // Move the camera toward the exact bomb location in sync with the zoom.
                cameraFollowX = MathUtils.lerp(ultimateBaseCameraX, ultimateTargetX, eased);
                cameraFollowY = MathUtils.lerp(ultimateBaseCameraY, ultimateTargetY, eased);
                camera.zoom = MathUtils.lerp(ultimateBaseZoom,
                        ULTIMATE_CAMERA_ZOOM, eased);
            } else if (ultimateCameraReturnTime > 0f) {
                float progress = 1f - ultimateCameraReturnTime / ULTIMATE_CAMERA_RETURN_DURATION;
                float eased = progress * progress * (3f - 2f * progress);
                cameraFollowX = MathUtils.lerp(ultimateTargetX, player.getX(), eased);
                cameraFollowY = MathUtils.lerp(ultimateTargetY, player.getY(), eased);
                camera.zoom = MathUtils.lerp(ULTIMATE_CAMERA_ZOOM, ultimateBaseZoom, eased);
            } else if (!ultimateTargeting) {
                cameraFollowX += (player.getX() - cameraFollowX) * smooth;
                cameraFollowY += (player.getY() - cameraFollowY) * smooth;
                camera.zoom = ultimateBaseZoom > 0f ? ultimateBaseZoom : camera.zoom;
            }

            float shakeX = 0f;
            float shakeY = 0f;

            if (ultimateImpactShakeTimer > 0f) {
                ultimateImpactShakeTimer = Math.max(0f,
                        ultimateImpactShakeTimer - delta);
                float impactProgress = ultimateImpactShakeTimer
                        / ULTIMATE_IMPACT_SHAKE_DURATION;
                float impactStrength = ULTIMATE_IMPACT_SHAKE_INTENSITY * impactProgress;
                shakeX += MathUtils.random(-impactStrength, impactStrength);
                shakeY += MathUtils.random(-impactStrength, impactStrength);
            }

            if (cameraShakeTimer > 0f) {
                cameraShakeTimer = Math.max(0f, cameraShakeTimer - delta);
                float shakeStrength = CAMERA_SHAKE_INTENSITY
                        * (cameraShakeTimer / CAMERA_SHAKE_DURATION);
                shakeX = MathUtils.random(-shakeStrength, shakeStrength);
                shakeY = MathUtils.random(-shakeStrength, shakeStrength);
            }

            camera.position.set(cameraFollowX + shakeX, cameraFollowY + shakeY, 0f);
            camera.update();
        }

        // Render map
        mapRenderer.setView(camera);
        mapRenderer.render();

        batch.setProjectionMatrix(camera.combined);
        batch.begin();

        // The map's object layer is drawn in depth order with actors.
        // Tree canopies are selectively overlaid to preserve tree occlusion.
        renderDepthSortedObjects("Background_Objects");
        renderTreeChopEffects();

        batch.end();

        if (showTreeOpacityDebug) {
            renderTreeOpacityDetectionDebug("Background_Objects");
        }

        // DEBUG HITBOXES
        if (showCollision) {

            debugRenderer.setProjectionMatrix(camera.combined);

            debugRenderer.begin(ShapeRenderer.ShapeType.Line);

            mapCollision.debugDraw(
                    debugRenderer,
                    player.getX(),
                    player.getY());

            // Red = each slime's 12x10 combat hurtbox.
            for (SlimeEnemy currentSlime : slimes) {
                currentSlime.debugDrawHurtbox(debugRenderer);
            }

            // Yellow = player's active knife attack hitbox.
            Slime2.debugDrawPlayerAttackHitbox(debugRenderer, player);

            debugRenderer.end();
        }

        if (settingsOpen) {
            audioStage.act(delta);
            audioStage.draw();
        }

        renderStatusHud();
        renderInventorySlotPanel();
        renderMiniMap();
        if (!showFullScreenMap) {
            renderUltimateOverlay();
            renderWorldCoordinateOverlay();
            renderControlGuide();
        }

        if (paused) {
            renderPauseMenu(delta);
        }

        // Keep the background music quieter while the pause menu is open.
        float pauseMusicMultiplier = (paused || showFullScreenMap) ? 0.2f : 1f;
        backgroundMusic.setVolume(musicVolumeSlider.getValue() * pauseMusicMultiplier);
        updateActiveSoundVolumes();
        renderTeleportTransition();
    }

    private void updateTeleportTransition(float delta) {
        if (!teleportTransitionActive) return;

        teleportTransitionTime += delta;
        // Move the player only once the screen has faded fully to black.
        if (!teleportApplied && teleportTransitionTime >= 0.45f) {
            player.setPosition(teleportTargetX, teleportTargetY);
            cameraFollowX = teleportTargetX;
            cameraFollowY = teleportTargetY;
            minimapPanX = teleportTargetX;
            minimapPanY = teleportTargetY;
            minimapPanInitialized = true;
            camera.position.set(teleportTargetX, teleportTargetY, 0f);
            camera.update();
            teleportApplied = true;
            if (activeMissionIndex == 2) {
                missionTeleportsUsed++;
                if (missionTeleportsUsed >= MISSION_TELEPORT_GOAL) {
                    activeMissionIndex++;
                    Gdx.app.log("Mission", "Completed: Use a minimap waypoint");
                }
            }
            Gdx.app.log("Teleport", "Player arrived at waypoint: "
                    + teleportTargetX + ", " + teleportTargetY);
        }

        if (teleportTransitionTime >= 1.25f) {
            teleportTransitionActive = false;
            teleportApplied = false;
        }
    }

    private void renderTeleportTransition() {
        if (!teleportTransitionActive) return;

        final float fadeOutDuration = 0.45f;
        final float holdDuration = 0.15f;
        final float fadeInDuration = 0.65f;
        float alpha;
        if (teleportTransitionTime < fadeOutDuration) {
            float progress = MathUtils.clamp(teleportTransitionTime / fadeOutDuration, 0f, 1f);
            alpha = progress * progress * (3f - 2f * progress);
        } else if (teleportTransitionTime < fadeOutDuration + holdDuration) {
            alpha = 1f;
        } else {
            float progress = MathUtils.clamp(
                    (teleportTransitionTime - fadeOutDuration - holdDuration) / fadeInDuration,
                    0f, 1f);
            float smoothProgress = progress * progress * (3f - 2f * progress);
            alpha = 1f - smoothProgress;
        }

        float screenWidth = Gdx.graphics.getWidth();
        float screenHeight = Gdx.graphics.getHeight();
        boolean blendingWasEnabled = Gdx.gl.glIsEnabled(GL20.GL_BLEND);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        debugRenderer.setProjectionMatrix(new Matrix4().setToOrtho2D(
                0f, 0f, screenWidth, screenHeight));
        debugRenderer.begin(ShapeRenderer.ShapeType.Filled);
        debugRenderer.setColor(0.015f, 0.02f, 0.035f, alpha);
        debugRenderer.rect(0f, 0f, screenWidth, screenHeight);
        debugRenderer.end();

        if (alpha > 0.2f) {
            float uiScale = screenHeight / VIEW_HEIGHT;
            pauseFont.getData().setScale(1.05f * uiScale);
            pauseFont.setColor(0.82f, 0.9f, 1f, alpha);
            batch.setProjectionMatrix(new Matrix4().setToOrtho2D(
                    0f, 0f, screenWidth, screenHeight));
            batch.begin();
            String message = teleportApplied ? "ARRIVING..." : "TRAVELING...";
            GlyphLayout layout = new GlyphLayout(pauseFont, message);
            pauseFont.draw(batch, layout,
                    (screenWidth - layout.width) * 0.5f,
                    screenHeight * 0.5f - 28f * uiScale);
            batch.end();
            pauseFont.getData().setScale(1f);
            pauseFont.setColor(Color.WHITE);
        }

        if (!blendingWasEnabled) {
            Gdx.gl.glDisable(GL20.GL_BLEND);
        }
    }

    private void copyPlayerWorldPosition() {
        if (player == null) return;
        String position = String.format(java.util.Locale.US,
                "Player X: %.2f, Y: %.2f", player.getX(), player.getY());
        Gdx.app.getClipboard().setContents(position);
        Gdx.app.log("Player Position", "Copied: " + position);
        playUiSound(uiConfirmSound);
    }

    private void renderWorldCoordinateOverlay() {
        if (!showWorldCoordinates || paused || ultimateTargeting) return;

        int screenX = Gdx.input.getX();
        int screenY = Gdx.input.getY();
        Vector2 world = viewport.unproject(new Vector2(screenX, screenY));

        float screenWidth = Gdx.graphics.getWidth();
        float screenHeight = Gdx.graphics.getHeight();
        float markerX = screenX;
        float markerY = screenHeight - screenY;

        // Draw a crosshair at the mouse and show the corresponding world position.
        debugRenderer.setProjectionMatrix(new Matrix4().setToOrtho2D(
                0f, 0f, screenWidth, screenHeight));
        debugRenderer.begin(ShapeRenderer.ShapeType.Line);
        debugRenderer.setColor(0.2f, 1f, 0.35f, 1f);
        debugRenderer.line(markerX - 12f, markerY, markerX + 12f, markerY);
        debugRenderer.line(markerX, markerY - 12f, markerX, markerY + 12f);
        debugRenderer.end();

        batch.setProjectionMatrix(new Matrix4().setToOrtho2D(
                0f, 0f, screenWidth, screenHeight));
        batch.begin();
        pauseFont.setColor(Color.WHITE);
        pauseFont.draw(batch,
                String.format(java.util.Locale.US, "World X: %.1f   Y: %.1f", world.x, world.y),
                12f, screenHeight - 16f);
        batch.end();
    }

    private void renderUltimateOverlay() {
        float w = Gdx.graphics.getWidth();
        float h = Gdx.graphics.getHeight();
        if (ultimateTargeting) {
            debugRenderer.setProjectionMatrix(new Matrix4().setToOrtho2D(0f, 0f, w, h));
            debugRenderer.begin(ShapeRenderer.ShapeType.Line);
            Vector2 marker = viewport.project(new Vector2(ultimateTargetX, ultimateTargetY));
            marker.y = h - marker.y; // Convert viewport screen origin to ShapeRenderer's bottom-left origin.
            debugRenderer.setColor(1f, 0.55f, 0.12f, 1f);
            debugRenderer.line(marker.x - 24f, marker.y, marker.x + 24f, marker.y);
            debugRenderer.line(marker.x, marker.y - 24f, marker.x, marker.y + 24f);
            debugRenderer.end();
        }

        // Cinematic letterbox bars slide in with the opening blast and retreat during its duration.
        float barProgress = ultimateCinematicTime > 0f
                ? 1f - ultimateCinematicTime / ULTIMATE_CINEMATIC_DURATION
                : ultimateCameraReturnTime > 0f
                    ? ultimateCameraReturnTime / ULTIMATE_CAMERA_RETURN_DURATION : 0f;
        if (barProgress > 0f) {
            float barHeight = h * 0.11f * MathUtils.clamp(barProgress, 0f, 1f);
            debugRenderer.setProjectionMatrix(new Matrix4().setToOrtho2D(0f, 0f, w, h));
            debugRenderer.begin(ShapeRenderer.ShapeType.Filled);
            debugRenderer.setColor(0f, 0f, 0f, 1f);
            debugRenderer.rect(0f, h - barHeight, w, barHeight);
            debugRenderer.rect(0f, 0f, w, barHeight);
            debugRenderer.end();
        }
    }

    private float getPauseMenuLocalX(int screenX) {
        return (screenX - pauseMenuX) / pauseMenuScale;
    }

    private float getPauseMenuLocalY(int screenY) {
        float panelTop = Gdx.graphics.getHeight()
                - pauseMenuY - 132f * pauseMenuScale;
        return (screenY - panelTop) / pauseMenuScale;
    }

    private boolean isPauseCloseButton(float x, float y) {
        return x >= 68f && x <= 78f && y >= 2f && y <= 13f;
    }

    private int getPauseButtonAt(float x, float y) {
        if (x < 13f || x > 69f) return -1;
        for (int i = 0; i < PAUSE_BUTTON_ROW_CENTERS.length; i++) {
            if (Math.abs(y - PAUSE_BUTTON_ROW_CENTERS[i]) <= 5f) return i;
        }
        return -1;
    }

    private void closePauseMenu() {
        if (paused) playUiSound(uiUnpauseSound);
        paused = false;
        settingsOpen = false;
        pauseNotice = null;
        pressedPauseButton = -1;
        hoveredPauseButton = -1;
        audioStage.getRoot().setVisible(false);
    }

    private void activatePauseButton(int index) {
        switch (index) {
            case 0: // Resume
                closePauseMenu();
                break;
            case 1: // Settings
                playUiSound(uiConfirmSound);
                settingsOpen = !settingsOpen;
                audioStage.getRoot().setVisible(settingsOpen);
                pauseNotice = null;
                break;
            case 2:
            case 3:
            case 4:
            case 5:
                playUiSound(uiDeniedSound);
                pauseNotice = "COMING SOON";
                pauseNoticeTimer = 2f;
                break;
            case 6: // Quit
                playUiSound(uiConfirmSound);
                Gdx.app.exit();
                break;
            default:
                break;
        }
    }

    private void renderPauseMenu(float delta) {
        float screenWidth = Gdx.graphics.getWidth();
        float screenHeight = Gdx.graphics.getHeight();

        pauseMenuScale = Math.min(3f, Math.max(1f, screenHeight / 180f));
        float panelWidth = 80f * pauseMenuScale;
        float panelHeight = 132f * pauseMenuScale;
        pauseMenuX = (screenWidth - panelWidth) / 2f;
        pauseMenuY = (screenHeight - panelHeight) / 2f;

        if (pauseNoticeTimer > 0f) {
            pauseNoticeTimer = Math.max(0f, pauseNoticeTimer - delta);
            if (pauseNoticeTimer == 0f) pauseNotice = null;
        }

        // Dim the paused game without advancing gameplay simulation.
        Gdx.gl.glEnable(GL20.GL_BLEND);
        debugRenderer.setProjectionMatrix(new Matrix4().setToOrtho2D(
                0f, 0f, screenWidth, screenHeight));
        debugRenderer.begin(ShapeRenderer.ShapeType.Filled);
        debugRenderer.setColor(0f, 0f, 0f, 0.58f);
        debugRenderer.rect(0f, 0f, screenWidth, screenHeight);
        debugRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batch.setProjectionMatrix(new Matrix4().setToOrtho2D(
                0f, 0f, screenWidth, screenHeight));
        batch.begin();
        batch.setColor(com.badlogic.gdx.graphics.Color.WHITE);
        batch.draw(pauseBoardTexture, pauseMenuX, pauseMenuY,
                panelWidth, panelHeight);

        // All button layers use their exported canvas coordinates; draw them without offsets.
        for (int i = 0; i < pauseButtonTextures.length; i++) {
            if (pressedPauseButton == i) {
                batch.setColor(0.72f, 0.72f, 0.72f, 1f);
            } else if (hoveredPauseButton == i) {
                batch.setColor(1.25f, 1.25f, 1.25f, 1f);
            } else {
                batch.setColor(com.badlogic.gdx.graphics.Color.WHITE);
            }

            batch.draw(pauseButtonTextures[i], pauseMenuX, pauseMenuY,
                    panelWidth, panelHeight);
        }
        batch.setColor(com.badlogic.gdx.graphics.Color.WHITE);

        if (pauseNotice != null) {
            GlyphLayout noticeLayout = new GlyphLayout(
                    pauseFont, pauseNotice);
            pauseFont.getData().setScale(pauseMenuScale * 0.55f);
            noticeLayout.setText(pauseFont, pauseNotice);
            float noticeX = pauseMenuX + (panelWidth - noticeLayout.width) / 2f;
            float noticeY = pauseMenuY + panelHeight * 0.52f;
            pauseFont.setColor(0.22f, 0.16f, 0.08f, 1f);
            pauseFont.draw(batch, pauseNotice, noticeX, noticeY);
            pauseFont.getData().setScale(1f);
            pauseFont.setColor(com.badlogic.gdx.graphics.Color.WHITE);
        }
        batch.end();
    }

    // Draw the status frame and scale each colored bar to its current resource.
    private void renderStatusHud() {
        float screenWidth = Gdx.graphics.getWidth();
        float screenHeight = Gdx.graphics.getHeight();

        // Scale with window height so the HUD keeps the same relative size
        // in windowed and fullscreen modes (2x at the 540px reference height).
        float scale = 2f * (screenHeight / VIEW_HEIGHT);
        float left = 16f * scale;
        float top = 16f * scale;
        float guiWidth = statusGuiTexture.getWidth() * scale;
        float guiHeight = statusGuiTexture.getHeight() * scale;
        float guiY = screenHeight - top - guiHeight;

        batch.setProjectionMatrix(new Matrix4().setToOrtho2D(
                0f, 0f, screenWidth, screenHeight));
        batch.begin();
        batch.draw(statusGuiTexture, left, guiY, guiWidth, guiHeight);

        float hpWidth = hpBarTexture.getWidth() * player.getHealth() / player.getMaxHealth();
        // Bar coordinates are measured from the GUI image's top-left corner.
        batch.draw(hpBarTexture, left + 28f * scale,
                screenHeight - top - 8f * scale - 2f * scale,
                hpWidth * scale, 2f * scale);

        // Crop from the left so partial bars retain their original pixel-art shape.
        float manaRatio = player.getMana() / player.getMaxMana();
        int manaPixels = Math.round(manaBarTexture.getWidth() * manaRatio);
        if (manaPixels > 0) {
            TextureRegion manaRegion = new TextureRegion(
                    manaBarTexture, 0, 0, manaPixels, manaBarTexture.getHeight());
            batch.draw(manaRegion,
                    left + 31f * scale,
                    screenHeight - top - 13f * scale - 2f * scale,
                    manaPixels * scale, 2f * scale);
        }

        float staminaRatio = player.getStamina() / player.getMaxStamina();
        int staminaPixels = Math.round(staminaBarTexture.getWidth() * staminaRatio);
        if (staminaPixels > 0) {
            TextureRegion staminaRegion = new TextureRegion(
                    staminaBarTexture, 0, 0, staminaPixels, staminaBarTexture.getHeight());
            batch.draw(staminaRegion,
                    left + 29f * scale,
                    screenHeight - top - 18f * scale - 2f * scale,
                    staminaPixels * scale, 2f * scale);
        }

        // Show one active mission at a time; completing it advances the sequence.
        pauseFont.getData().setScale(scale * 0.65f);
        pauseFont.setColor(Color.GOLD);
        String missionTitle;
        String missionStatus;
        if (activeMissionIndex == 0) {
            missionTitle = "MISSION 1: CHOP DOWN A TREE";
            missionStatus = "Progress: " + missionTreesChopped + "/" + MISSION_TREE_GOAL;
        } else if (activeMissionIndex == 1) {
            missionTitle = "MISSION 2: COLLECT 10 LOGS";
            missionStatus = "Progress: " + Math.min(collectedLogs, MISSION_LOG_GOAL) + "/" + MISSION_LOG_GOAL;
        } else if (activeMissionIndex == 2) {
            missionTitle = "MISSION 3: USE A MINIMAP WAYPOINT";
            missionStatus = "Progress: " + missionTeleportsUsed + "/" + MISSION_TELEPORT_GOAL;
        } else if (activeMissionIndex == 3) {
            missionTitle = "MISSION 4: DEFEAT 10 ENEMIES";
            missionStatus = "Progress: " + Math.min(missionEnemiesDefeated, MISSION_ENEMY_GOAL) + "/" + MISSION_ENEMY_GOAL;
        } else {
            missionTitle = "ALL MISSIONS COMPLETED!";
            missionStatus = "Well done!";
        }
        GlyphLayout missionLayout = new GlyphLayout(pauseFont, missionTitle);
        float missionX = (screenWidth - missionLayout.width) * 0.5f;
        float missionY = screenHeight - 24f * scale;
        pauseFont.draw(batch, missionTitle, missionX, missionY);
        pauseFont.setColor(Color.WHITE);
        missionLayout.setText(pauseFont, missionStatus);
        pauseFont.draw(batch, missionStatus,
                (screenWidth - missionLayout.width) * 0.5f, missionY - 17f * scale);
        pauseFont.getData().setScale(1f);
        batch.end();
    }

    // Draw the provided tree icon for every tree tile on the minimap.
    private void drawMinimapObjectSymbols(MapLayer mapLayer) {
        if (!(mapLayer instanceof TiledMapTileLayer)
                || minimapTreeIconTexture == null) return;

        TiledMapTileLayer layer = (TiledMapTileLayer) mapLayer;
        float tileWidth = layer.getTileWidth();
        float tileHeight = layer.getTileHeight();
        final float iconSize = 64f; // Default minimap object icon size.

        for (int cellX = 0; cellX < layer.getWidth(); cellX++) {
            for (int cellY = 0; cellY < layer.getHeight(); cellY++) {
                TiledMapTileLayer.Cell cell = layer.getCell(cellX, cellY);
                if (cell == null || cell.getTile() == null) continue;

                TiledMapTile tile = cell.getTile();
                if (!isTreeTile(tile)) continue;

                TextureRegion region = tile.getTextureRegion();
                if (region == null) continue;

                float tileWorldX = cellX * tileWidth
                        + layer.getRenderOffsetX() + tile.getOffsetX();
                float tileWorldY = (cellY + 1) * tileHeight
                        - layer.getRenderOffsetY() + tile.getOffsetY();
                float centerX = tileWorldX + region.getRegionWidth() * 0.5f;
                float centerY = tileWorldY + region.getRegionHeight() * 0.58f;

                batch.draw(minimapTreeIconTexture,
                        centerX - iconSize * 0.5f,
                        centerY - iconSize * 0.5f,
                        iconSize, iconSize);
            }
        }
    }

    // Find the fc41 waypoint under the pointer on the expanded map.
    private void updateWaypointHover(int screenX, int screenY) {
        waypointHoverActive = false;
        if (!showFullScreenMap || minimapCamera == null || map == null) return;

        MapLayer mapLayer = map.getLayers().get("Interactable_Objects");
        if (!(mapLayer instanceof TiledMapTileLayer)) return;
        TiledMapTileLayer layer = (TiledMapTileLayer) mapLayer;

        float screenWidth = Math.max(1f, Gdx.graphics.getWidth());
        float screenHeight = Math.max(1f, Gdx.graphics.getHeight());
        float worldX = minimapCamera.position.x - minimapCamera.viewportWidth * 0.5f
                + screenX * minimapCamera.viewportWidth / screenWidth;
        float worldY = minimapCamera.position.y - minimapCamera.viewportHeight * 0.5f
                + (screenHeight - screenY) * minimapCamera.viewportHeight / screenHeight;

        for (int cellX = 0; cellX < layer.getWidth(); cellX++) {
            for (int cellY = 0; cellY < layer.getHeight(); cellY++) {
                TiledMapTileLayer.Cell cell = layer.getCell(cellX, cellY);
                if (cell == null || cell.getTile() == null) continue;

                TiledMapTile tile = cell.getTile();
                TextureRegion region = tile.getTextureRegion();
                if (region == null) continue;

                float tileWorldX = cellX * layer.getTileWidth()
                        + layer.getRenderOffsetX() + tile.getOffsetX();
                float tileWorldY = (cellY + 1) * layer.getTileHeight()
                        - layer.getRenderOffsetY() + tile.getOffsetY();
                float centerX = tileWorldX + region.getRegionWidth() * 0.5f;
                float centerY = tileWorldY + region.getRegionHeight() * 0.5f;

                if (Math.abs(worldX - centerX) <= 34f
                        && Math.abs(worldY - centerY) <= 34f) {
                    waypointHoverActive = true;
                    hoveredWaypointX = centerX;
                    hoveredWaypointY = centerY;
                    waypointHoverScreenX = screenX;
                    waypointHoverScreenY = screenY;
                    return;
                }
            }
        }
    }

    // Draw fc41 waypoint symbols at every occupied cell in the Tiled interactable layer.
    private void drawWaypointMinimapIcons(MapLayer mapLayer) {
        if (!(mapLayer instanceof TiledMapTileLayer)
                || minimapWaypointIconTexture == null) return;

        TiledMapTileLayer layer = (TiledMapTileLayer) mapLayer;
        float tileWidth = layer.getTileWidth();
        float tileHeight = layer.getTileHeight();
        final float iconSize = showFullScreenMap ? 64f : 128f;

        for (int cellX = 0; cellX < layer.getWidth(); cellX++) {
            for (int cellY = 0; cellY < layer.getHeight(); cellY++) {
                TiledMapTileLayer.Cell cell = layer.getCell(cellX, cellY);
                if (cell == null || cell.getTile() == null) continue;

                TiledMapTile tile = cell.getTile();
                TextureRegion region = tile.getTextureRegion();
                if (region == null) continue;

                float tileWorldX = cellX * tileWidth
                        + layer.getRenderOffsetX() + tile.getOffsetX();
                float tileWorldY = (cellY + 1) * tileHeight
                        - layer.getRenderOffsetY() + tile.getOffsetY();
                float centerX = tileWorldX + region.getRegionWidth() * 0.5f;
                float centerY = tileWorldY + region.getRegionHeight() * 0.5f;

                batch.draw(minimapWaypointIconTexture,
                        centerX - iconSize * 0.5f,
                        centerY - iconSize * 0.5f,
                        iconSize, iconSize);
            }
        }
    }

    // Draw a circular, player-centered minimap with a pixel-stepped edge and soft shadow.
    private void renderMiniMap() {
        if (player == null || mapRenderer == null || viewport == null) return;

        float screenWidth = Gdx.graphics.getWidth();
        float screenHeight = Gdx.graphics.getHeight();
        float screenAspect = screenWidth / Math.max(1f, screenHeight);
        final int bufferWidth = showFullScreenMap ? 1024 : 512;
        final int bufferHeight = showFullScreenMap
                ? Math.max(1, Math.round(bufferWidth / Math.max(0.1f, screenAspect)))
                : bufferWidth;
        float uiScale = screenHeight / VIEW_HEIGHT;
        float diameter = 174f * uiScale;
        float margin = 14f * uiScale;
        float mapX = screenWidth - diameter - margin;
        float mapY = screenHeight - diameter - margin;

        if (minimapCamera == null) {
            minimapCamera = new OrthographicCamera(
                    MINIMAP_WORLD_WIDTH, MINIMAP_WORLD_WIDTH);
        }
        if (minimapFrameBuffer == null
                || minimapFrameBuffer.getWidth() != bufferWidth
                || minimapFrameBuffer.getHeight() != bufferHeight) {
            if (minimapFrameBuffer != null) minimapFrameBuffer.dispose();
            minimapFrameBuffer = new FrameBuffer(
                    Pixmap.Format.RGBA8888, bufferWidth, bufferHeight, false);
            minimapFrameRegion = new TextureRegion(
                    minimapFrameBuffer.getColorBufferTexture());
            minimapFrameRegion.flip(false, true);
        }

        if (minimapMaskShader == null) {
            String vertexShader =
                    "attribute vec4 a_position;\n"
                    + "attribute vec4 a_color;\n"
                    + "attribute vec2 a_texCoord0;\n"
                    + "uniform mat4 u_projTrans;\n"
                    + "varying vec4 v_color;\n"
                    + "varying vec2 v_texCoords;\n"
                    + "void main(){ v_color=a_color; v_texCoords=a_texCoord0; "
                    + "gl_Position=u_projTrans*a_position; }";
            String fragmentShader =
                    "#ifdef GL_ES\nprecision mediump float;\n#endif\n"
                    + "uniform sampler2D u_texture;\n"
                    + "varying vec4 v_color;\n"
                    + "varying vec2 v_texCoords;\n"
                    + "void main(){ vec2 p=v_texCoords-vec2(0.5); "
                    + "if(dot(p,p)>0.25) discard; "
                    + "gl_FragColor=texture2D(u_texture,v_texCoords)*v_color; }";
            minimapMaskShader = new ShaderProgram(vertexShader, fragmentShader);
            if (!minimapMaskShader.isCompiled()) {
                Gdx.app.error("Minimap", "Circular mask shader failed: "
                        + minimapMaskShader.getLog());
                minimapMaskShader.dispose();
                minimapMaskShader = null;
            }
        }

        // The expanded map keeps the same world proportions and reveals a much
        // wider area around the player; the corner minimap remains square.
        minimapCamera.viewportWidth = showFullScreenMap
                ? MINIMAP_WORLD_WIDTH * 2.5f
                : MINIMAP_WORLD_WIDTH;
        minimapCamera.viewportHeight = showFullScreenMap
                ? minimapCamera.viewportWidth / Math.max(0.1f, screenAspect)
                : MINIMAP_WORLD_WIDTH;
        if (!showFullScreenMap) {
            minimapCamera.position.set(player.getX(), player.getY(), 0f);
        } else {
            if (!minimapPanInitialized) {
                minimapPanX = player.getX();
                minimapPanY = player.getY();
                minimapPanInitialized = true;
            }
            // Keep the live player marker moving while allowing the map itself
            // to stay at the location selected by mouse dragging.
            minimapCamera.position.set(minimapPanX, minimapPanY, 0f);
        }
        minimapCamera.update();

        // Render terrain normally, but replace detailed object sprites with
        // small illustrated symbols so the minimap reads like a drawn map.
        minimapFrameBuffer.begin();
        Gdx.gl.glViewport(0, 0, bufferWidth, bufferHeight);
        Gdx.gl.glClearColor(0f, 0f, 0f, 0f);
        Gdx.gl.glClear(com.badlogic.gdx.graphics.GL20.GL_COLOR_BUFFER_BIT);
        mapRenderer.setView(minimapCamera);

        MapLayer backgroundObjects = map.getLayers().get("Background_Objects");
        MapLayer foregroundObjects = map.getLayers().get("Foreground_Objects");
        MapLayer interactableObjects = map.getLayers().get("Interactable_Objects");
        boolean backgroundWasVisible = backgroundObjects != null && backgroundObjects.isVisible();
        boolean foregroundWasVisible = foregroundObjects != null && foregroundObjects.isVisible();
        boolean interactablesWereVisible = interactableObjects != null && interactableObjects.isVisible();

        if (backgroundObjects != null) backgroundObjects.setVisible(false);
        if (foregroundObjects != null) foregroundObjects.setVisible(false);
        if (interactableObjects != null) interactableObjects.setVisible(false);
        mapRenderer.render();

        // Draw the provided fc46.png icon for tree objects only.
        batch.setProjectionMatrix(minimapCamera.combined);
        batch.setColor(Color.WHITE);
        batch.begin();
        drawMinimapObjectSymbols(backgroundObjects);
        drawMinimapObjectSymbols(foregroundObjects);
        drawMinimapObjectSymbols(interactableObjects);
        drawWaypointMinimapIcons(interactableObjects);
        // Fixed landmark marker: centered at the requested world coordinates.
        // Object icons use 1x size on the expanded map and 2x on the corner minimap.
        final float minimapIconSize = showFullScreenMap ? 64f : 128f;
        if (minimapLandmarkIconTexture != null) {
            final float homeBaseX = 2009.98f;
            final float homeBaseY = -3339.54f;
            batch.draw(minimapLandmarkIconTexture,
                    homeBaseX - minimapIconSize * 0.5f,
                    homeBaseY - minimapIconSize * 0.5f,
                    minimapIconSize, minimapIconSize);
        }

        // Goblin Camp survey markers: each recorded position gets an fc40 icon.
        final float[][] goblinCampPositions = {
                {966.49f, -3054.29f},
                {1178.93f, -4033.83f},
                {340.55f, -2497.82f},
                {-107.81f, -2129.65f},
                {1445.92f, -2033.94f},
                {2007.49f, -1777.79f},
                {2388.64f, -2801.68f}
        };
        if (minimapGoblinCampIconTexture != null) {
            for (float[] position : goblinCampPositions) {
                batch.draw(minimapGoblinCampIconTexture,
                        position[0] - minimapIconSize * 0.5f,
                        position[1] - minimapIconSize * 0.5f,
                        minimapIconSize, minimapIconSize);
            }
        }
        batch.end();

        if (backgroundObjects != null) backgroundObjects.setVisible(backgroundWasVisible);
        if (foregroundObjects != null) foregroundObjects.setVisible(foregroundWasVisible);
        if (interactableObjects != null) interactableObjects.setVisible(interactablesWereVisible);

        // Draw a small directional arrow at the player's minimap position.
        // The source icon points up; rotate it to match the player's facing.
        final float minimapArrowSize = showFullScreenMap ? 64f : 128f;
        batch.setProjectionMatrix(minimapCamera.combined);
        batch.setColor(Color.WHITE);
        batch.begin();
        batch.draw(player.getMinimapArrowFrame(),
                player.getX() - minimapArrowSize * 0.5f,
                player.getY() - minimapArrowSize * 0.5f,
                minimapArrowSize * 0.5f,
                minimapArrowSize * 0.5f,
                minimapArrowSize,
                minimapArrowSize,
                1f,
                1f,
                player.getMinimapArrowAngle());
        batch.end();
        minimapFrameBuffer.end();

        // Restore the main viewport before drawing the HUD overlay.
        viewport.apply();
        camera.update();
        mapRenderer.setView(camera);

        Matrix4 screenProjection = new Matrix4().setToOrtho2D(
                0f, 0f, screenWidth, screenHeight);

        // Enable alpha blending so the minimap shadows render with their actual opacity.
        boolean blendingWasEnabled = Gdx.gl.glIsEnabled(GL20.GL_BLEND);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        batch.setProjectionMatrix(screenProjection);
        batch.setColor(Color.WHITE);
        batch.begin();
        if (showFullScreenMap) {
            // Full-screen rectangular map: no circular crop or minimap frame.
            batch.draw(minimapFrameRegion, 0f, 0f, screenWidth, screenHeight);
        } else if (minimapMaskShader != null) {
            // Keep the original circular corner minimap appearance.
            batch.setShader(minimapMaskShader);
            batch.draw(minimapFrameRegion, mapX, mapY, diameter, diameter);
            batch.setShader(null);
        }
        batch.end();

        if (showFullScreenMap && waypointHoverActive) {
            debugRenderer.setProjectionMatrix(minimapCamera.combined);
            debugRenderer.begin(ShapeRenderer.ShapeType.Line);
            debugRenderer.setColor(0.25f, 1f, 0.85f, 1f);
            debugRenderer.rect(
                    hoveredWaypointX - 34f,
                    hoveredWaypointY - 34f,
                    68f, 68f);
            debugRenderer.end();

            pauseFont.getData().setScale(0.85f * uiScale);
            pauseFont.setColor(0.25f, 1f, 0.85f, 1f);
            batch.setProjectionMatrix(new Matrix4().setToOrtho2D(
                    0f, 0f, screenWidth, screenHeight));
            batch.begin();
            pauseFont.draw(batch, "TELEPORT",
                    waypointHoverScreenX + 18f * uiScale,
                    screenHeight - waypointHoverScreenY - 10f * uiScale);
            batch.end();
            pauseFont.getData().setScale(1f);
            pauseFont.setColor(Color.WHITE);
        }

        if (!blendingWasEnabled) {
            Gdx.gl.glDisable(GL20.GL_BLEND);
        }

        if (!showFullScreenMap) {
            // A subtle stepped outer ring keeps the pixel-art silhouette readable.
            debugRenderer.begin(ShapeRenderer.ShapeType.Line);
            debugRenderer.setColor(0.08f, 0.07f, 0.06f, 0.82f);
            debugRenderer.circle(
                    mapX + diameter * 0.5f,
                    mapY + diameter * 0.5f,
                    diameter * 0.505f, 32);
            debugRenderer.end();
        }
    }

    // Draw only the inventory slot strip from Action_panel.png, centered near the bottom.
    private void renderInventorySlotPanel() {
        float screenWidth = Gdx.graphics.getWidth();
        float screenHeight = Gdx.graphics.getHeight();
        float scale = 2f * (screenHeight / VIEW_HEIGHT);
        float panelWidth = 167f * scale;
        float panelHeight = 20f * scale;
        float panelX = (screenWidth - panelWidth) / 2f;
        // Align the panel's bottom edge with the bottom of the screen.
        float panelY = 0f;

        batch.setProjectionMatrix(new Matrix4().setToOrtho2D(
                0f, 0f, screenWidth, screenHeight));
        batch.begin();
        batch.setColor(Color.WHITE);
        batch.draw(inventorySlotPanelRegion, panelX, panelY, panelWidth, panelHeight);

        // Center each 13x13 item icon inside its 15x15 slot cell.
        // The one-source-pixel inset corrects the previous bottom-left alignment.
        float firstSlotX = panelX + (17f - 12f + 1f) * scale;
        float firstSlotY = panelY + (20f - (49f - 44f) - 13f) * scale;
        float slotSize = 13f * scale;
        pauseFont.getData().setScale(Math.max(0.5f, scale * 0.55f));
        for (int i = 0; i < inventoryItems.size() && i < MAX_INVENTORY_SLOTS; i++) {
            InventoryStack stack = inventoryItems.get(i);
            float slotX = firstSlotX + i * 15f * scale;
            TextureRegion iconRegion = inventoryIconRegions.get(stack.texture);
            if (iconRegion != null) {
                float sourceWidth = iconRegion.getRegionWidth();
                float sourceHeight = iconRegion.getRegionHeight();
                float iconScale = slotSize / Math.max(sourceWidth, sourceHeight);
                float iconWidth = sourceWidth * iconScale;
                float iconHeight = sourceHeight * iconScale;
                float iconX = slotX + (slotSize - iconWidth) * 0.5f;
                float iconY = firstSlotY + (slotSize - iconHeight) * 0.5f;
                batch.draw(iconRegion, iconX, iconY, iconWidth, iconHeight);
            } else {
                batch.draw(stack.texture, slotX, firstSlotY, slotSize, slotSize);
            }

            if (stack.count > 1) {
                String countText = Integer.toString(stack.count);
                GlyphLayout countLayout = new GlyphLayout(pauseFont, countText);
                float countX = slotX + slotSize - countLayout.width;
                float countY = firstSlotY + Math.max(countLayout.height, 4f * scale);
                pauseFont.setColor(Color.BLACK);
                pauseFont.draw(batch, countText, countX + 1f, countY - 1f);
                pauseFont.setColor(Color.WHITE);
                pauseFont.draw(batch, countText, countX, countY);
            }
        }
        pauseFont.getData().setScale(1f);
        pauseFont.setColor(Color.WHITE);
        batch.end();
    }

    private void createAudioControls() {

        audioSkin = new Skin(Gdx.files.internal("ui/uiskin.json"));
        audioStage = new Stage(new ScreenViewport());

        Table root = new Table();
        root.setFillParent(true);
        root.top().right().pad(14f);

        Table panel = new Table(audioSkin);
        panel.setBackground(audioSkin.getDrawable("window"));
        panel.pad(10f);
        panel.defaults().pad(3f);

        Label title = new Label("AUDIO MIXER", audioSkin);
        panel.add(title).colspan(2).left().padBottom(5f);
        panel.row();

        addAudioSection(panel, "MASTER VOLUME");
        float savedSfxVolume = Gdx.app.getPreferences("AetherboundSettings")
                .getFloat("sfxVolume", 0.5f);
        playerVolumeSlider = addVolumeSlider(
                panel, "Player", DEFAULT_PLAYER_VOLUME * savedSfxVolume);
        enemyVolumeSlider = addVolumeSlider(
                panel, "Enemy", DEFAULT_ENEMY_VOLUME * savedSfxVolume);
        musicVolumeSlider = addVolumeSlider(
                panel, "Background",
                Gdx.app.getPreferences("AetherboundSettings")
                        .getFloat("musicVolume", DEFAULT_MUSIC_VOLUME));

        addAudioSection(panel, "PLAYER SFX");
        playerAttackVolumeSlider = addVolumeSlider(panel, "Attack", 0.43f);
        playerDashVolumeSlider = addVolumeSlider(panel, "Dash", 3.5f, 3.5f);
        playerJumpVolumeSlider = addVolumeSlider(panel, "Jump", 1f, 1.5f);
        playerMoveVolumeSlider = addVolumeSlider(panel, "Movement", 1f, 1.5f);

        addAudioSection(panel, "ENEMY SFX");
        enemyAttackVolumeSlider = addVolumeSlider(panel, "Attack", 0.42f);
        enemyMoveVolumeSlider = addVolumeSlider(panel, "Movement", 0.43f);

        TextButton copyButton = new TextButton("Copy Settings", audioSkin);
        copyButton.addListener(new InputListener() {
            @Override
            public void enter(InputEvent event, float x, float y, int pointer, com.badlogic.gdx.scenes.scene2d.Actor fromActor) {
                playUiSound(uiHoverSound);
            }
        });
        copyButton.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                playUiSound(uiConfirmSound);
                Gdx.app.getClipboard().setContents(getAudioSettingsText());
            }
        });
        panel.add(copyButton).colspan(2).width(190f).padTop(7f);

        root.add(panel).width(310f);
        audioStage.addActor(root);
    }

    private void addAudioSection(Table panel, String sectionTitle) {
        Label section = new Label(sectionTitle, audioSkin);
        panel.add(section).colspan(2).left().padTop(5f).padBottom(1f);
        panel.row();
    }

    private Slider addVolumeSlider(Table panel, String labelText, float initialValue) {
        return addVolumeSlider(panel, labelText, initialValue, 1f);
    }

    // Selected player effects can exceed 100% gain for louder testing.
    private Slider addVolumeSlider(
            Table panel,
            String labelText,
            float initialValue,
            float maxValue) {

        Label label = new Label(labelText, audioSkin);
        Slider slider = new Slider(0f, maxValue, 0.01f, false, audioSkin);
        slider.setValue(initialValue);

        panel.add(label).left().width(100f);
        panel.add(slider).width(180f).height(20f);
        panel.row();

        return slider;
    }

    private String getAudioSettingsText() {
        return "Aetherbound Audio Settings\\n"
                + "Master Player: " + playerVolumeSlider.getValue() + "\\n"
                + "Master Enemy: " + enemyVolumeSlider.getValue() + "\\n"
                + "Background Music: " + musicVolumeSlider.getValue() + "\\n"
                + "Player Attack: " + playerAttackVolumeSlider.getValue() + "\\n"
                + "Player Dash: " + playerDashVolumeSlider.getValue() + "\\n"
                + "Player Jump: " + playerJumpVolumeSlider.getValue() + "\\n"
                + "Player Movement: " + playerMoveVolumeSlider.getValue() + "\\n"
                + "Enemy Attack: " + enemyAttackVolumeSlider.getValue() + "\\n"
                + "Enemy Movement: " + enemyMoveVolumeSlider.getValue();
    }

    private void playUiSound(Sound sound) {
        if (sound != null) {
            float volume = playerVolumeSlider != null ? playerVolumeSlider.getValue() : DEFAULT_PLAYER_VOLUME;
            sound.play(Math.min(1f, volume * 0.6f), 1f, 0f);
        }
    }

    // Very high, high, medium, low, and very low pitch variations.
    private float getRandomSfxPitch() {
        return SFX_PITCH_LEVELS[MathUtils.random(SFX_PITCH_LEVELS.length - 1)];
    }

    private void updateActiveSoundVolumes() {
        if (playerAttackSoundId != -1L)
            playerAttackSound.setVolume(playerAttackSoundId, playerVolumeSlider.getValue() * playerAttackVolumeSlider.getValue());
        if (playerDashSoundId != -1L)
            playerDashSound.setVolume(playerDashSoundId, playerVolumeSlider.getValue() * playerDashVolumeSlider.getValue());
        if (playerJumpSoundId != -1L)
            playerJumpSound.setVolume(playerJumpSoundId, playerVolumeSlider.getValue() * playerJumpVolumeSlider.getValue());
        if (playerMoveSoundId != -1L)
            playerMoveSound.setVolume(playerMoveSoundId, playerVolumeSlider.getValue() * playerMoveVolumeSlider.getValue() * PLAYER_GRASS_STEP_VOLUME);
        if (slimeAttackSoundId != -1L)
            slimeAttackSound.setVolume(slimeAttackSoundId, enemyVolumeSlider.getValue() * enemyAttackVolumeSlider.getValue());
        if (slimeMoveSoundId != -1L)
            slimeMoveSound.setVolume(slimeMoveSoundId, enemyVolumeSlider.getValue() * enemyMoveVolumeSlider.getValue() * 0.65f);
    }

    private void updatePlayerAudio(
            float delta,
            float previousX,
            float previousY,
            int previousAttackSequence,
            boolean wasDashing,
            boolean wasJumping) {

        float volume = playerVolumeSlider.getValue();

        // Attack sequence changes once per successful player attack.
        if (player.getAttackSequence() != previousAttackSequence
                && playerAttackSound != null) {
            playerAttackSoundId = playerAttackSound.play(volume * playerAttackVolumeSlider.getValue(), getRandomSfxPitch(), 0f);
        }

        // Play one sound when a dash or jump begins, not on every frame.
        if (!wasDashing && player.isDashing() && playerDashSound != null) {
            playerDashSoundId = playerDashSound.play(volume * playerDashVolumeSlider.getValue(), getRandomSfxPitch(), 0f);
        }

        if (!wasJumping && player.isJumping() && playerJumpSound != null) {
            playerJumpSoundId = playerJumpSound.play(volume * playerJumpVolumeSlider.getValue(), getRandomSfxPitch(), 0f);
        }
        if (wasJumping && !player.isJumping() && playerLandingSound != null) {
            playerLandingSound.play(volume * 0.75f, getRandomSfxPitch(), 0f);
        }

        float dx = player.getX() - previousX;
        float dy = player.getY() - previousY;
        boolean moved = dx * dx + dy * dy > 0.01f;

        if (moved && !player.isAttacking()
                && !player.isDashing() && !player.isJumping()
                && !player.isDead()) {

            playerMoveSoundTimer += delta;

            if (playerMoveSoundTimer >= PLAYER_MOVE_SOUND_INTERVAL) {
                if (playerMoveSound != null) {
                    playerMoveSoundId = playerMoveSound.play(volume * playerMoveVolumeSlider.getValue() * PLAYER_GRASS_STEP_VOLUME, getRandomSfxPitch(), 0f);
                }
                playerMoveSoundTimer = 0f;
            }
        } else {
            playerMoveSoundTimer = 0f;
        }
    }

    // SLIME SPAWNING + UPDATES

    private void updateFireboltTarget() {
        // Convert the current mouse position into world coordinates so the
        // firebolt follows the pointer rather than automatically targeting an enemy.
        Vector2 mouseWorld = viewport.unproject(
                new Vector2(Gdx.input.getX(), Gdx.input.getY()));
        player.setFireboltTarget(mouseWorld.x, mouseWorld.y, true);
    }

    // Each marked Goblin Camp has a persistent group of Orc guards.
    // OrcEnemy uses its normal roaming/chasing AI around each guard's home point.
    private void spawnGoblinCampGuards() {
        final float[][] camps = {
                {966.49f, -3054.29f},
                {1178.93f, -4033.83f},
                {340.55f, -2497.82f},
                {-107.81f, -2129.65f},
                {1445.92f, -2033.94f},
                {2007.49f, -1777.79f},
                {2388.64f, -2801.68f}
        };
        final int guardsPerCamp = 3;
        final float campRadius = 115f;

        for (int campIndex = 0; campIndex < camps.length; campIndex++) {
            float campX = camps[campIndex][0];
            float campY = camps[campIndex][1];
            int spawned = 0;

            for (int attempt = 0; attempt < 40 && spawned < guardsPerCamp; attempt++) {
                float angle = MathUtils.random(0f, MathUtils.PI2);
                float distance = MathUtils.random(28f, campRadius);
                float spawnX = campX + (float) Math.cos(angle) * distance;
                float spawnY = campY + (float) Math.sin(angle) * distance;

                if (!mapCollision.canMoveSlimeTo(spawnX, spawnY)
                        || isTooCloseToExistingSlime(spawnX, spawnY)) {
                    continue;
                }

                int orcType = 3 + MathUtils.random(0, 2);
                spawnEnemyAt(spawnX, spawnY, orcType);
                spawned++;
            }

            Gdx.app.log("Goblin Camps", "Camp " + (campIndex + 1)
                    + " spawned " + spawned + " of " + guardsPerCamp + " guards.");
        }
    }

    private void spawnFarmAnimals() {
        String[] animalNames = {
                "Bull", "Calf", "Chick", "Lamb",
                "Piglet", "Rooster", "Sheep", "Turkey"
        };
        String[] animalFiles = {
                "Animals/Bull_animation_with_shadow.png",
                "Animals/Calf_animation_with_shadow.png",
                "Animals/Chick_animation_with_shadow.png",
                "Animals/Lamb_animation_with_shadow.png",
                "Animals/Piglet_animation_with_shadow.png",
                "Animals/Rooster_animation_with_shadow.png",
                "Animals/Sheep_animation_with_shadow.png",
                "Animals/Turkey_animation_with_shadow.png"
        };

        // Place the initial animal population at separate random land positions
        // across the complete Tiled map instead of clustering around the player.
        for (int i = 0; i < animalNames.length; i++) {
            Vector2 spawnPosition = findRandomMapSpawnPosition(
                    MAP_ANIMAL_MIN_PLAYER_DISTANCE, 0f, 52f, false, true);

            if (spawnPosition == null) {
                Gdx.app.log("Farm Animals",
                        "Could not find a clear map position for " + animalNames[i]);
                continue;
            }

            farmAnimals.add(new FarmAnimal(
                    animalNames[i], animalFiles[i],
                    spawnPosition.x, spawnPosition.y, mapCollision));
            Gdx.app.log("Farm Animals", "Spawned " + animalNames[i]
                    + " at (" + spawnPosition.x + ", " + spawnPosition.y + ")");
        }
    }

    // Place wildlife beside tree objects, so these animals populate forested
    // parts of the map rather than roads, open fields, or the player spawn.
    private void spawnWildAnimals() {
        WildAnimal.Species[] population = {
                WildAnimal.Species.BLACK_GROUSE,
                WildAnimal.Species.BLACK_GROUSE,
                WildAnimal.Species.BOAR,
                WildAnimal.Species.DEER,
                WildAnimal.Species.DEER,
                WildAnimal.Species.FOX,
                WildAnimal.Species.FOX,
                WildAnimal.Species.HARE,
                WildAnimal.Species.HARE
        };

        for (WildAnimal.Species species : population) {
            Vector2 position = findRandomForestSpawnPosition();
            if (position == null) {
                Gdx.app.log("Wild Animals", "No clear forest spawn found for " + species);
                continue;
            }

            wildAnimals.add(new WildAnimal(species,
                    position.x, position.y, mapCollision));
            Gdx.app.log("Wild Animals", "Spawned " + species
                    + " at (" + position.x + ", " + position.y + ")");
        }
    }

    private Vector2 findRandomForestSpawnPosition() {
        MapLayer layer = map.getLayers().get("Background_Objects");
        if (!(layer instanceof TiledMapTileLayer)) return null;
        TiledMapTileLayer trees = (TiledMapTileLayer) layer;

        for (int attempt = 0; attempt < MAP_SPAWN_ATTEMPTS; attempt++) {
            int cellX = MathUtils.random(0, trees.getWidth() - 1);
            int cellY = MathUtils.random(0, trees.getHeight() - 1);
            TiledMapTileLayer.Cell cell = trees.getCell(cellX, cellY);
            if (cell == null || cell.getTile() == null
                    || !isTreeTile(cell.getTile())) continue;

            float treeX = cellX * trees.getTileWidth()
                    + trees.getRenderOffsetX() + cell.getTile().getOffsetX();
            float treeY = (cellY + 1) * trees.getTileHeight()
                    - trees.getRenderOffsetY() + cell.getTile().getOffsetY();
            float angle = MathUtils.random(0f, MathUtils.PI2);
            float radius = MathUtils.random(45f, 105f);
            float spawnX = treeX + MathUtils.cos(angle) * radius;
            float spawnY = treeY + MathUtils.sin(angle) * radius;

            float playerDx = spawnX - player.getX();
            float playerDy = spawnY - player.getY();
            if (playerDx * playerDx + playerDy * playerDy < 150f * 150f) continue;
            if (!mapCollision.canMoveSlimeTo(spawnX, spawnY)) continue;

            boolean occupied = false;
            for (WildAnimal existing : wildAnimals) {
                float dx = existing.getX() - spawnX;
                float dy = existing.getY() - spawnY;
                if (dx * dx + dy * dy < 78f * 78f) {
                    occupied = true;
                    break;
                }
            }
            if (occupied) continue;

            for (FarmAnimal existing : farmAnimals) {
                float dx = existing.getX() - spawnX;
                float dy = existing.getY() - spawnY;
                if (dx * dx + dy * dy < 60f * 60f) {
                    occupied = true;
                    break;
                }
            }
            if (!occupied) return new Vector2(spawnX, spawnY);
        }
        return null;
    }

    // Sample occupied BaseLand cells so spawns stay inside the actual map
    // footprint, then reject collision and actor-overlap positions.
    private Vector2 findRandomMapSpawnPosition(
            float minimumPlayerDistance,
            float maximumPlayerDistance,
            float minimumActorSeparation,
            boolean checkEnemies,
            boolean checkAnimals) {

        MapLayer baseLayer = map.getLayers().get("BaseLand");
        if (!(baseLayer instanceof TiledMapTileLayer)) {
            Gdx.app.error("Map Spawning", "BaseLand tile layer was not found.");
            return null;
        }

        TiledMapTileLayer land = (TiledMapTileLayer) baseLayer;
        float minimumPlayerDistanceSquared =
                minimumPlayerDistance * minimumPlayerDistance;
        float minimumActorSeparationSquared =
                minimumActorSeparation * minimumActorSeparation;

        for (int attempt = 0; attempt < MAP_SPAWN_ATTEMPTS; attempt++) {
            int cellX = MathUtils.random(0, land.getWidth() - 1);
            int cellY = MathUtils.random(0, land.getHeight() - 1);
            TiledMapTileLayer.Cell cell = land.getCell(cellX, cellY);
            if (cell == null || cell.getTile() == null) continue;

            float spawnX = cellX * land.getTileWidth()
                    + land.getRenderOffsetX() + land.getTileWidth() * 0.5f
                    + MathUtils.random(-land.getTileWidth() * 0.2f,
                            land.getTileWidth() * 0.2f);
            float spawnY = cellY * land.getTileHeight()
                    - land.getRenderOffsetY() + land.getTileHeight() * 0.5f
                    + MathUtils.random(-land.getTileHeight() * 0.2f,
                            land.getTileHeight() * 0.2f);

            float playerDx = spawnX - player.getX();
            float playerDy = spawnY - player.getY();
            float playerDistanceSquared =
                    playerDx * playerDx + playerDy * playerDy;
            if (playerDistanceSquared < minimumPlayerDistanceSquared) {
                continue;
            }
            if (maximumPlayerDistance > 0f
                    && playerDistanceSquared > maximumPlayerDistance * maximumPlayerDistance) {
                continue;
            }

            if (!mapCollision.canMoveSlimeTo(spawnX, spawnY)) continue;

            boolean tooClose = false;
            if (checkEnemies) {
                for (SlimeEnemy enemy : slimes) {
                    float dx = enemy.getX() - spawnX;
                    float dy = enemy.getY() - spawnY;
                    if (dx * dx + dy * dy < minimumActorSeparationSquared) {
                        tooClose = true;
                        break;
                    }
                }
            }

            if (!tooClose && checkAnimals) {
                for (FarmAnimal animal : farmAnimals) {
                    float dx = animal.getX() - spawnX;
                    float dy = animal.getY() - spawnY;
                    if (dx * dx + dy * dy < minimumActorSeparationSquared) {
                        tooClose = true;
                        break;
                    }
                }
            }

            if (!tooClose) return new Vector2(spawnX, spawnY);
        }

        return null;
    }

    private int getEnemyDropIconId(SlimeEnemy enemy) {
        // Check subclasses before Slime2/Slime3 because OrcEnemy and PlantEnemy
        // inherit from Slime.
        if (enemy instanceof OrcEnemy) {
            int variant = ((OrcEnemy) enemy).getVariant();
            if (variant == 1) {
                int[] drops = {225, 231, 237};
                return drops[MathUtils.random(drops.length - 1)];
            }
            if (variant == 2) {
                int[] drops = {237, 232, 227, 234};
                return drops[MathUtils.random(drops.length - 1)];
            }
            int[] drops = {233, 228, 237};
            return drops[MathUtils.random(drops.length - 1)];
        }
        if (enemy instanceof PlantEnemy) {
            int variant = ((PlantEnemy) enemy).getVariant();
            return variant == 1 ? 559 : variant == 2 ? 558 : 543;
        }
        if (enemy instanceof Slime2) return 676;
        if (enemy instanceof Slime3) return 677;
        return 675;
    }

    private int getFarmAnimalDropIconId(String name) {
        switch (name) {
            case "Bull": return 486;
            case "Calf": return 481;
            case "Chick": return 485;
            case "Lamb": return 481;
            case "Piglet": return 488;
            case "Rooster": return 485;
            case "Sheep": return 488;
            case "Turkey": return 485;
            default: return -1;
        }
    }

    private int getWildAnimalDropIconId(WildAnimal.Species species) {
        switch (species) {
            case BLACK_GROUSE: return 485;
            case BOAR: return 486;
            case DEER: return 486;
            case FOX: return 481;
            case HARE: return 482;
            default: return -1;
        }
    }

    // Create one bouncing world drop when an entity is first defeated.
    private void dropEntityItem(float centerX, float centerY, int iconId) {
        Texture icon = entityDropIcons.get(iconId);
        if (icon == null) {
            Gdx.app.error("Entity Drops", "Missing 64x64 icon for fc" + iconId);
            return;
        }

        float direction = MathUtils.randomBoolean() ? 1f : -1f;
        treeDrops.add(new TreeDrop(
                centerX - 8f,
                centerY - 8f,
                direction * MathUtils.random(35f, 75f),
                MathUtils.random(75f, 115f),
                icon));
        Gdx.app.log("Entity Drops", "Dropped fc" + iconId
                + " at (" + centerX + ", " + centerY + ")");
    }

    private void updateFarmAnimals(float delta) {
        for (Iterator<FarmAnimal> iterator = farmAnimals.iterator(); iterator.hasNext();) {
            FarmAnimal animal = iterator.next();
            if (player.isFireboltFlying()
                    && animal.receiveFireboltHit(
                            player.getFireboltX(), player.getFireboltY())) {
                player.impactFirebolt();
                if (fireboltImpactSound != null) {
                    fireboltImpactSound.play(playerVolumeSlider.getValue() * 0.85f,
                            getRandomSfxPitch(), 0f);
                }
            }
            animal.receivePlayerAttack(player);
            animal.update(delta);
            if (animal.isDead() && dropCountedEntities.add(animal)) {
                dropEntityItem(animal.getX(), animal.getY(),
                        getFarmAnimalDropIconId(animal.getName()));
            }
            if (animal.isCorpseExpired()) {
                dropCountedEntities.remove(animal);
                animal.dispose();
                iterator.remove();
            }
        }
    }

    // Keep wildlife AI active only near the camera. Distant animals retain
    // their last state and resume when the player approaches them.
    private boolean isWildAnimalInCameraRange(WildAnimal animal, float margin) {
        if (camera == null) return true;

        float halfWidth = camera.viewportWidth * camera.zoom * 0.5f + margin;
        float halfHeight = camera.viewportHeight * camera.zoom * 0.5f + margin;
        return Math.abs(animal.getX() - camera.position.x) <= halfWidth
                && Math.abs(animal.getY() - camera.position.y) <= halfHeight;
    }

    // Wildlife reacts to attacks only while inside the active camera area.
    // Defensive boars retaliate; the other species flee after being struck.
    private void updateWildAnimals(float delta) {
        for (Iterator<WildAnimal> iterator = wildAnimals.iterator(); iterator.hasNext();) {
            WildAnimal animal = iterator.next();

            if (isWildAnimalInCameraRange(animal, 220f)) {
                if (player.isFireboltFlying()
                        && animal.receiveFireboltHit(
                                player, player.getFireboltX(), player.getFireboltY())) {
                    player.impactFirebolt();
                    if (fireboltImpactSound != null) {
                        fireboltImpactSound.play(playerVolumeSlider.getValue() * 0.85f,
                                getRandomSfxPitch(), 0f);
                    }
                }

                animal.receivePlayerAttack(player);
                animal.update(delta, player);
            }

            if (animal.isDead() && dropCountedEntities.add(animal)) {
                dropEntityItem(animal.getX(), animal.getY(),
                        getWildAnimalDropIconId(animal.getSpecies()));
            }
            if (animal.isCorpseExpired()) {
                dropCountedEntities.remove(animal);
                animal.dispose();
                iterator.remove();
            }
        }
    }

    private void updateSlimes(float delta) {

        // Automatic enemy spawning can be toggled with T during beta testing.
        if (autoEnemySpawning) {
            slimeSpawnTimer += delta;

            if (slimeSpawnTimer >= SLIME_SPAWN_INTERVAL
                    && countLivingSlimes() < MAX_REGULAR_ALIVE_SLIMES) {

                if (spawnRandomEnemyOnMap()) {
                    slimeSpawnTimer = 0f;
                } else {
                    // Retry soon if sampled map locations were blocked or occupied.
                    slimeSpawnTimer = SLIME_SPAWN_INTERVAL - 2f;
                }
            }
        } else {
            slimeSpawnTimer = 0f;
            slime3LayerSpawnTimer = 0f;
            plantLayerSpawnTimer = 0f;
        }

        // Special layer enemies have independent limits, so goblin camp guards
        // and regular enemies cannot block their designated-layer spawners.
        if (autoEnemySpawning) {
            slime3LayerSpawnTimer += delta;
            if (slime3LayerSpawnTimer >= nextSlime3LayerSpawn
                    && countLivingSlime2() < MAX_LAYER_SLIME2) {
                if (spawnEnemyOnLayer("Dead_ground_Layer", 1)) {
                    slime3LayerSpawnTimer = 0f;
                    nextSlime3LayerSpawn = MathUtils.random(22f, 34f);
                } else {
                    slime3LayerSpawnTimer = nextSlime3LayerSpawn - 5f;
                }
            }

            plantLayerSpawnTimer += delta;
            if (plantLayerSpawnTimer >= nextPlantLayerSpawn
                    && countLivingPlantEnemies() < MAX_LAYER_PLANTS) {
                int plantType = 6 + MathUtils.random(0, 2);
                if (spawnEnemyOnLayer("DarkGrass", plantType)) {
                    plantLayerSpawnTimer = 0f;
                    nextPlantLayerSpawn = MathUtils.random(28f, 42f);
                } else {
                    plantLayerSpawnTimer = nextPlantLayerSpawn - 5f;
                }
            }
        }

        // Consume the ultimate hit event once, even if no enemies are currently spawned.
        if (player.consumeFireUltimateDamageEvent()) {
            destroyEnvironmentObjectsInUltimateRadius(
                    player.getFireUltimateX(),
                    player.getFireUltimateY(),
                    player.getFireUltimateDamageRadius());
            for (SlimeEnemy enemy : slimes) {
                enemy.receiveFireUltimateHit(
                        player,
                        player.getFireUltimateX(),
                        player.getFireUltimateY(),
                        player.getFireUltimateDamageRadius(),
                        player.getFireUltimateDamage());
            }
            for (WildAnimal animal : wildAnimals) {
                animal.receiveFireUltimateHit(
                        player,
                        player.getFireUltimateX(),
                        player.getFireUltimateY(),
                        player.getFireUltimateDamageRadius(),
                        player.getFireUltimateDamage());
            }
            for (FarmAnimal animal : farmAnimals) {
                animal.receiveFireUltimateHit(
                        player.getFireUltimateX(),
                        player.getFireUltimateY(),
                        player.getFireUltimateDamageRadius(),
                        player.getFireUltimateDamage());
            }
        }

        updateOrcWarlordAuras();

        Iterator<SlimeEnemy> iterator = slimes.iterator();

        while (iterator.hasNext()) {

            SlimeEnemy currentSlime = iterator.next();

            float previousX = currentSlime.getX();
            float previousY = currentSlime.getY();
            // A firebolt stops at the first valid enemy hit and starts its impact animation.
            if (player.isFireboltFlying()
                    && currentSlime.receiveFireboltHit(
                            player, player.getFireboltX(), player.getFireboltY())) {
                player.impactFirebolt();
                if (fireboltImpactSound != null) {
                    fireboltImpactSound.play(playerVolumeSlider.getValue() * 0.85f,
                            getRandomSfxPitch(), 0f);
                }
            }

            currentSlime.update(delta, player);

            // Count each enemy once, when it first enters its defeated state.
            if (currentSlime.isDead() && missionCountedEnemies.add(currentSlime)) {
                dropEntityItem(currentSlime.getX(), currentSlime.getY(),
                        getEnemyDropIconId(currentSlime));
                missionEnemiesDefeated++;
                if (activeMissionIndex == 3 && missionEnemiesDefeated >= MISSION_ENEMY_GOAL) {
                    activeMissionIndex++;
                    Gdx.app.log("Mission", "Completed: Defeat 10 enemies");
                }
            }

            updateSlimeAudio(
                    currentSlime,
                    delta,
                    previousX,
                    previousY);

            // Any slime taking a registered hit triggers the camera shake.
            if (currentSlime.consumeHurtEvent()) {
                cameraShakeTimer = CAMERA_SHAKE_DURATION;
                if (enemyHitSound != null) {
                    enemyHitSound.play(enemyVolumeSlider.getValue(), 0.8f, 0f);
                }
            }

            // Remove the corpse only after its death animation and fade finish.
            if (currentSlime.isCorpseExpired()) {
                currentSlime.dispose();
                slimeWasAttacking.remove(currentSlime);
                slimeMoveSoundTimers.remove(currentSlime);
                iterator.remove();
            }
        }
    }

    private void updateOrcWarlordAuras() {
        final float auraRadiusSquared = 150f * 150f;

        for (SlimeEnemy enemy : slimes) {
            if (!(enemy instanceof OrcEnemy)) continue;
            OrcEnemy orc = (OrcEnemy) enemy;
            if (orc.isWarlord() || orc.isDead()) continue;

            boolean buffed = false;
            for (SlimeEnemy candidate : slimes) {
                if (!(candidate instanceof OrcEnemy)) continue;
                OrcEnemy warlord = (OrcEnemy) candidate;
                if (!warlord.isWarlord() || warlord.isDead()) continue;

                float dx = warlord.getX() - orc.getX();
                float dy = warlord.getY() - orc.getY();
                if (dx * dx + dy * dy <= auraRadiusSquared) {
                    buffed = true;
                    break;
                }
            }
            orc.setWarlordBuffed(buffed);
        }
    }

    // Play the attack sound once when Slime1 enters its attack animation.
    // Play a soft movement sound at intervals while it is actually moving.
    private void updateSlimeAudio(
            SlimeEnemy slime,
            float delta,
            float previousX,
            float previousY) {

        boolean attackingNow = slime.isAttacking();
        boolean wasAttacking = slimeWasAttacking.getOrDefault(slime, false);

        if (attackingNow && !wasAttacking) {
            if (!(slime instanceof OrcEnemy) && slimeAttackSound != null) {
                slimeAttackSoundId = slimeAttackSound.play(
                        enemyVolumeSlider.getValue() * enemyAttackVolumeSlider.getValue(),
                        getRandomSfxPitch(), 0f);
            }

            // Register one hit when a slime begins an attack close to the player.
            float dx = slime.getX() - player.getX();
            float dy = slime.getY() - player.getY();
            if (!slime.isDead() && dx * dx + dy * dy <= 70f * 70f) {
                float contactDamage = slime instanceof OrcEnemy
                        ? ((OrcEnemy) slime).getContactDamage() : 10f;
                player.takeDamage(contactDamage);
                cameraShakeTimer = CAMERA_SHAKE_DURATION;
            }
        }

        slimeWasAttacking.put(slime, attackingNow);

        float moveX = slime.getX() - previousX;
        float moveY = slime.getY() - previousY;
        boolean moved = moveX * moveX + moveY * moveY > 0.01f;

        if (moved && !attackingNow && !slime.isDead()) {
            float timer = slimeMoveSoundTimers.getOrDefault(slime, 0f);
            timer += delta;

            if (timer >= SLIME_MOVE_SOUND_INTERVAL) {
                if (!(slime instanceof OrcEnemy) && slimeMoveSound != null) {
                    slimeMoveSoundId = slimeMoveSound.play(enemyVolumeSlider.getValue() * enemyMoveVolumeSlider.getValue() * 0.65f, getRandomSfxPitch(), 0f);
                }
                timer = 0f;
            }

            slimeMoveSoundTimers.put(slime, timer);
        } else {
            slimeMoveSoundTimers.put(slime, 0f);
        }
    }

    private int countLivingSlimes() {

        int count = 0;

        for (SlimeEnemy currentSlime : slimes) {

            if (!currentSlime.isDead()) {
                count++;
            }
        }

        return count;
    }

    private int countLivingSlime2() {
        int count = 0;
        for (SlimeEnemy enemy : slimes) {
            if (enemy instanceof Slime2 && !enemy.isDead()) {
                count++;
            }
        }
        return count;
    }

    private int countLivingPlantEnemies() {
        int count = 0;
        for (SlimeEnemy enemy : slimes) {
            if (enemy instanceof PlantEnemy && !enemy.isDead()) {
                count++;
            }
        }
        return count;
    }

    private void spawnSlimeAt(float x, float y) {
        // Slime 1 is the common regular-map spawn; other regular variants
        // still appear occasionally to keep encounters varied.
        int roll = MathUtils.random(99);
        int enemyType;
        if (roll < 70) {
            enemyType = 0; // Slime 1: 70% chance.
        } else {
            enemyType = 1 + MathUtils.random(4); // Other regular variants: 30%.
        }
        spawnEnemyAt(x, y, enemyType);
    }

    // Beta-test keyboard spawners: 1-3 Slimes, 4-6 Orcs, 7-9 Plants.
    private void spawnSpecificEnemyNearPlayer(int enemyType) {
        for (int attempt = 0; attempt < SLIME_SPAWN_ATTEMPTS; attempt++) {
            float angle = MathUtils.random(0f, MathUtils.PI2);
            float distance = MathUtils.random(SLIME_SPAWN_MIN_DISTANCE, SLIME_SPAWN_MAX_DISTANCE);
            float spawnX = player.getX() + (float) Math.cos(angle) * distance;
            float spawnY = player.getY() + (float) Math.sin(angle) * distance;

            if (!mapCollision.canMoveSlimeTo(spawnX, spawnY)) continue;
            if (isTooCloseToExistingSlime(spawnX, spawnY)) continue;

            spawnEnemyAt(spawnX, spawnY, enemyType);
            return;
        }
        Gdx.app.log("Enemy Spawning", "No valid spawn position found near player for enemy type " + (enemyType + 1));
    }

    private void spawnEnemyAt(float x, float y, int enemyType) {
        SlimeEnemy enemy;
        switch (enemyType) {
            case 0: enemy = new Slime(); break;
            case 1: enemy = new Slime2(); break;
            case 2: enemy = new Slime3(); break;
            case 3: enemy = new OrcEnemy(1); break;
            case 4: enemy = new OrcEnemy(2); break;
            case 5: enemy = new OrcEnemy(3); break;
            case 6: enemy = new PlantEnemy(1); break;
            case 7: enemy = new PlantEnemy(2); break;
            case 8: enemy = new PlantEnemy(3); break;
            default: return;
        }
        enemy.setMapCollision(mapCollision);
        enemy.setPosition(x, y);
        slimes.add(enemy);
        Gdx.app.log("Enemy Spawning", "Spawned enemy type " + (enemyType + 1)
                + " at (" + x + ", " + y + ")");
    }

    // Spawn on valid land just beyond the camera's visible rectangle. The
    // player therefore never sees an enemy materialize; it can walk into view.
    private boolean spawnRandomEnemyOnMap() {
        Vector2 spawnPosition = findRandomMapSpawnPosition(
                0f, 0f, SLIME_MIN_SEPARATION, true, true);
        if (spawnPosition != null) {
            float dx = Math.abs(spawnPosition.x - camera.position.x);
            float dy = Math.abs(spawnPosition.y - camera.position.y);
            float halfViewWidth = camera.viewportWidth * camera.zoom * 0.5f;
            float halfViewHeight = camera.viewportHeight * camera.zoom * 0.5f;
            boolean insideCameraMargin =
                    dx <= halfViewWidth + MAP_ENEMY_OFFSCREEN_MARGIN
                    && dy <= halfViewHeight + MAP_ENEMY_OFFSCREEN_MARGIN;
            float distanceSquared = dx * dx + dy * dy;
            if (insideCameraMargin
                    || distanceSquared > MAP_ENEMY_MAX_SPAWN_DISTANCE
                            * MAP_ENEMY_MAX_SPAWN_DISTANCE) {
                spawnPosition = null;
            }
        }
        if (spawnPosition == null) {
            // Retry with a camera-relative candidate filter so spawns remain
            // outside the view while staying close enough to approach naturally.
            spawnPosition = findRandomOffscreenEnemyPosition();
        }
        if (spawnPosition == null) return false;

        spawnSlimeAt(spawnPosition.x, spawnPosition.y);
        return true;
    }

    // Spawn a special enemy on an occupied cell from the requested Tiled layer.
    // Cell coordinates are converted using the layer render offsets so infinite-map
    // chunks retain their correct world positions, including negative coordinates.
    private boolean spawnEnemyOnLayer(String layerName, int enemyType) {
        MapLayer mapLayer = map.getLayers().get(layerName);
        if (!(mapLayer instanceof TiledMapTileLayer)) {
            Gdx.app.error("Enemy Spawning", "Missing tile layer: " + layerName);
            return false;
        }

        TiledMapTileLayer layer = (TiledMapTileLayer) mapLayer;
        List<Vector2> occupiedCells = enemySpawnLayerCells.get(layerName);

        // Infinite-map layers have very large sparse rectangular bounds. Build
        // the occupied-cell list once so random selection never wastes attempts
        // on the empty space between Tiled chunks.
        if (occupiedCells == null) {
            occupiedCells = new ArrayList<>();
            for (int cellX = 0; cellX < layer.getWidth(); cellX++) {
                for (int cellY = 0; cellY < layer.getHeight(); cellY++) {
                    TiledMapTileLayer.Cell cell = layer.getCell(cellX, cellY);
                    if (cell == null || cell.getTile() == null) continue;

                    float x = cellX * layer.getTileWidth() + layer.getRenderOffsetX()
                            + layer.getTileWidth() * 0.5f;
                    float y = cellY * layer.getTileHeight() - layer.getRenderOffsetY()
                            + layer.getTileHeight() * 0.5f;
                    occupiedCells.add(new Vector2(x, y));
                }
            }
            enemySpawnLayerCells.put(layerName, occupiedCells);
            Gdx.app.log("Enemy Spawning", layerName + " contains "
                    + occupiedCells.size() + " occupied spawn tiles.");
        }

        if (occupiedCells.isEmpty()) {
            Gdx.app.error("Enemy Spawning", "No occupied tiles in layer: " + layerName);
            return false;
        }

        // Randomly sample real occupied cells, not empty coordinates in the
        // layer's potentially enormous bounding rectangle.
        for (int attempt = 0; attempt < MAP_SPAWN_ATTEMPTS; attempt++) {
            Vector2 candidate = occupiedCells.get(
                    MathUtils.random(0, occupiedCells.size() - 1));
            float x = candidate.x;
            float y = candidate.y;

            float playerDx = x - player.getX();
            float playerDy = y - player.getY();
            if (playerDx * playerDx + playerDy * playerDy
                    < SLIME_SPAWN_MIN_DISTANCE * SLIME_SPAWN_MIN_DISTANCE) continue;
            if (!mapCollision.canMoveSlimeTo(x, y)
                    || isTooCloseToExistingSlime(x, y)) {
                continue;
            }

            spawnEnemyAt(x, y, enemyType);
            Gdx.app.log("Enemy Spawning", "Spawned type " + (enemyType + 1)
                    + " on " + layerName + " at (" + x + ", " + y + ")");
            return true;
        }

        Gdx.app.error("Enemy Spawning", "Found " + occupiedCells.size()
                + " occupied tiles on " + layerName
                + ", but none of " + MAP_SPAWN_ATTEMPTS
                + " sampled positions passed distance/collision checks.");
        return false;
    }

    private Vector2 findRandomOffscreenEnemyPosition() {
        MapLayer baseLayer = map.getLayers().get("BaseLand");
        if (!(baseLayer instanceof TiledMapTileLayer)) return null;
        TiledMapTileLayer land = (TiledMapTileLayer) baseLayer;
        float halfViewWidth = camera.viewportWidth * camera.zoom * 0.5f;
        float halfViewHeight = camera.viewportHeight * camera.zoom * 0.5f;

        for (int attempt = 0; attempt < MAP_SPAWN_ATTEMPTS; attempt++) {
            int cellX = MathUtils.random(0, land.getWidth() - 1);
            int cellY = MathUtils.random(0, land.getHeight() - 1);
            TiledMapTileLayer.Cell cell = land.getCell(cellX, cellY);
            if (cell == null || cell.getTile() == null) continue;

            float x = cellX * land.getTileWidth() + land.getRenderOffsetX()
                    + land.getTileWidth() * 0.5f;
            float y = cellY * land.getTileHeight() - land.getRenderOffsetY()
                    + land.getTileHeight() * 0.5f;
            float dx = x - camera.position.x;
            float dy = y - camera.position.y;
            float distanceSquared = dx * dx + dy * dy;
            boolean outsideView =
                    Math.abs(dx) > halfViewWidth + MAP_ENEMY_OFFSCREEN_MARGIN
                    || Math.abs(dy) > halfViewHeight + MAP_ENEMY_OFFSCREEN_MARGIN;
            if (!outsideView
                    || distanceSquared > MAP_ENEMY_MAX_SPAWN_DISTANCE
                            * MAP_ENEMY_MAX_SPAWN_DISTANCE
                    || !mapCollision.canMoveSlimeTo(x, y)
                    || isTooCloseToExistingSlime(x, y)) {
                continue;
            }
            return new Vector2(x, y);
        }
        return null;
    }

    private void renderControlGuide() {
        if (paused || ultimateTargeting || showFullScreenMap) return;

        float screenWidth = Gdx.graphics.getWidth();
        float screenHeight = Gdx.graphics.getHeight();

        // Keep a small reminder visible while the full control guide is hidden.
        if (!showControlGuide) {
            float hintScale = Math.max(0.8f, screenHeight / VIEW_HEIGHT);
            batch.setProjectionMatrix(new Matrix4().setToOrtho2D(
                    0f, 0f, screenWidth, screenHeight));
            batch.begin();
            pauseFont.getData().setScale(hintScale * 0.82f);
            pauseFont.setColor(0.95f, 0.82f, 0.48f, 1f);
            pauseFont.draw(batch, "Press H to show controls",
                    screenWidth - 220f * hintScale, 28f * hintScale);
            pauseFont.getData().setScale(1f);
            pauseFont.setColor(Color.WHITE);
            batch.end();
            return;
        }
        float scale = Math.max(0.8f, screenHeight / VIEW_HEIGHT);
        float panelWidth = 326f * scale;
        float panelHeight = 300f * scale;
        float x = screenWidth - panelWidth - 18f * scale;
        float y = screenHeight - panelHeight - 18f * scale;

        debugRenderer.setProjectionMatrix(new Matrix4().setToOrtho2D(
                0f, 0f, screenWidth, screenHeight));
        Gdx.gl.glEnable(GL20.GL_BLEND);
        debugRenderer.begin(ShapeRenderer.ShapeType.Filled);
        debugRenderer.setColor(0.035f, 0.045f, 0.055f, 0.90f);
        debugRenderer.rect(x, y, panelWidth, panelHeight);
        debugRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batch.setProjectionMatrix(new Matrix4().setToOrtho2D(
                0f, 0f, screenWidth, screenHeight));
        batch.begin();
        pauseFont.getData().setScale(scale * 0.82f);
        pauseFont.setColor(0.95f, 0.82f, 0.48f, 1f);
        pauseFont.draw(batch, "PLAYER CONTROLS", x + 14f * scale,
                y + panelHeight - 20f * scale);
        pauseFont.setColor(Color.WHITE);
        String[] guide = {
                "W A S D    Move",
                "Left Click / J    Attack",
                "E    Firebolt",
                "Q + Mouse Click    Fire Ultimate",
                "Space    Jump",
                "Shift / Right Click    Dash",
                "Mouse Wheel    Zoom",
                "M / Click Minimap    Expand map",
                "Drag    Move around expanded map",
                "Hover Waypoint    Show waypoint info",
                "Click Waypoint    Teleport",
                "Esc    Close map / Pause",
                "H    Hide this guide"
        };
        float lineY = y + panelHeight - 46f * scale;
        for (String line : guide) {
            pauseFont.draw(batch, line, x + 14f * scale, lineY);
            lineY -= 18f * scale;
        }
        pauseFont.getData().setScale(1f);
        pauseFont.setColor(Color.WHITE);
        batch.end();
    }

    private boolean isTooCloseToExistingSlime(float x, float y) {

        for (SlimeEnemy currentSlime : slimes) {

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

    private void drawTreeTile(TiledMapTile tile, TiledMapTileLayer layer, int cellX, int cellY) {
        TextureRegion region = tile.getTextureRegion();
        float x = cellX * layer.getTileWidth() + layer.getOffsetX() + tile.getOffsetX();
        float y = cellY * layer.getTileHeight() + layer.getOffsetY() + tile.getOffsetY();
        batch.draw(region, x, y);
    }

    // Choppable Objects tileset local IDs.
    // The Objects tileset starts at global GID 6542.
    // Only the explicitly requested tree IDs react to player attack hits.
    private boolean isShakeTreeTile(TiledMapTile tile) {
        if (tile == null) return false;
        int localId = tile.getId() - 6542;
        return localId == 0 || localId == 1
                || (localId >= 3 && localId <= 7)
                || (localId >= 35 && localId <= 45)
                || (localId >= 53 && localId <= 82);
    }

    private long getTreeShakeKey(float x, float y) {
        long worldX = Math.round(x * 10f);
        long worldY = Math.round(y * 10f);
        return (worldX << 32) ^ (worldY & 0xffffffffL);
    }

    private void updateTreeShakeEffects(float delta) {
        Iterator<Map.Entry<Long, Float>> iterator = treeShakeTimers.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Long, Float> entry = iterator.next();
            float remaining = entry.getValue() - delta;
            if (remaining <= 0f) {
                iterator.remove();
            } else {
                entry.setValue(remaining);
            }
        }
    }

    private float getObjectRespawnSeconds(int localId) {
        if (localId == 163 || localId == 164 || localId == 173 || localId == 178) {
            return LARGE_TREE_RESPAWN_SECONDS;
        }
        if (localId == 165 || localId == 166 || localId == 167 || localId == 168
                || localId == 174 || localId == 175
                || localId == 179 || localId == 180) {
            return MEDIUM_TREE_RESPAWN_SECONDS;
        }
        if ((localId >= 169 && localId <= 172)
                || localId == 176 || localId == 177
                || localId == 181 || localId == 182) {
            return SMALL_TREE_RESPAWN_SECONDS;
        }
        return SMALL_OBJECT_RESPAWN_SECONDS;
    }

    private void destroyEnvironmentObjectsInUltimateRadius(
            float centerX, float centerY, float radius) {
        TiledMapTileLayer background =
                (TiledMapTileLayer) map.getLayers().get("Background_Objects");
        TiledMapTileLayer foreground =
                (TiledMapTileLayer) map.getLayers().get("Foreground_Objects");
        if (background == null) return;

        float radiusSquared = radius * radius;
        for (int x = 0; x < background.getWidth(); x++) {
            for (int y = 0; y < background.getHeight(); y++) {
                TiledMapTileLayer.Cell cell = background.getCell(x, y);
                if (cell == null || cell.getTile() == null) continue;
                TiledMapTile tile = cell.getTile();
                if (!isChoppableObjectTile(tile)) continue;

                long key = (((long) x) << 32) ^ (y & 0xffffffffL);
                if (respawningObjects.containsKey(key)) continue;

                float objectX = x * background.getTileWidth()
                        + background.getRenderOffsetX() + tile.getOffsetX();
                float objectY = (y + 1) * background.getTileHeight()
                        - background.getRenderOffsetY() + tile.getOffsetY();
                Rectangle bounds = getChoppableObjectBounds(tile);
                if (bounds == null) continue;

                float objectCenterX = objectX + bounds.x + bounds.width * 0.5f;
                float objectCenterY = objectY + bounds.y + bounds.height * 0.5f;
                float dx = objectCenterX - centerX;
                float dy = objectCenterY - centerY;
                if (dx * dx + dy * dy > radiusSquared) continue;

                TiledMapTileLayer.Cell foregroundCell =
                        foreground == null ? null : foreground.getCell(x, y);
                int localId = tile.getId() - 6542;
                respawningObjects.put(key, new RespawningObject(
                        x, y, cell, foregroundCell, getObjectRespawnSeconds(localId)));

                background.setCell(x, y, null);
                if (foreground != null) foreground.setCell(x, y, null);
                if (mapCollision != null) {
                    mapCollision.removeTileCollision("Background_Objects", x, y);
                }
                treeDamage.remove(key);
                treeRequiredHits.remove(key);
                spawnChoppedObjectDrops(tile, objectX, objectY, localId);
                Gdx.app.log("Ultimate Environment",
                        "Destroyed object " + localId + " at (" + x + ", " + y
                                + "); respawns in "
                                + getObjectRespawnSeconds(localId) + " seconds.");
            }
        }
    }

    private void spawnChoppedObjectDrops(
            TiledMapTile tile, float objectX, float objectY, int localId) {
        TextureRegion region = tile.getTextureRegion();
        if (region == null || isOneHitNoDropObject(localId)) return;

        int specialDropCount = getFa2193DropCount(localId);
        Texture dropTexture = specialDropCount > 0 ? fa2193DropTexture : treeLogTexture;
        int dropCount = specialDropCount > 0 ? specialDropCount : MathUtils.random(1, 4);
        float dropCenterX = objectX + region.getRegionWidth() * 0.5f - 8f;
        float dropGroundY = objectY + 3f;

        for (int i = 0; i < dropCount; i++) {
            float direction = MathUtils.randomBoolean() ? 1f : -1f;
            treeDrops.add(new TreeDrop(
                    dropCenterX + MathUtils.random(-8f, 8f),
                    dropGroundY,
                    direction * MathUtils.random(45f, 115f),
                    MathUtils.random(95f, 140f),
                    dropTexture));
        }
    }

    private void updateRespawningObjects(float delta) {
        if (respawningObjects.isEmpty()) return;

        TiledMapTileLayer background =
                (TiledMapTileLayer) map.getLayers().get("Background_Objects");
        TiledMapTileLayer foreground =
                (TiledMapTileLayer) map.getLayers().get("Foreground_Objects");
        if (background == null) return;

        Iterator<Map.Entry<Long, RespawningObject>> iterator =
                respawningObjects.entrySet().iterator();
        while (iterator.hasNext()) {
            RespawningObject object = iterator.next().getValue();
            object.remainingSeconds -= delta;
            if (object.remainingSeconds > 0f) continue;

            background.setCell(object.cellX, object.cellY, object.originalCell);
            if (foreground != null && object.originalForegroundCell != null) {
                foreground.setCell(
                        object.cellX, object.cellY, object.originalForegroundCell);
            }
            if (mapCollision != null) {
                mapCollision.restoreTileCollision(
                        "Background_Objects", object.cellX, object.cellY);
            }
            iterator.remove();
            Gdx.app.log("Environment Respawn",
                    "Restored object at (" + object.cellX + ", " + object.cellY + ").");
        }
    }

    private float getTreeShakeOffsetX(float x, float y) {
        Float remaining = treeShakeTimers.get(getTreeShakeKey(x, y));
        if (remaining == null) return 0f;
        float elapsed = TREE_SHAKE_DURATION - remaining;
        float fade = remaining / TREE_SHAKE_DURATION;
        return MathUtils.sin(elapsed * 85f) * TREE_SHAKE_INTENSITY * fade;
    }

    private float getTreeShakeOffsetY(float x, float y) {
        Float remaining = treeShakeTimers.get(getTreeShakeKey(x, y));
        if (remaining == null) return 0f;
        float elapsed = TREE_SHAKE_DURATION - remaining;
        float fade = remaining / TREE_SHAKE_DURATION;
        return MathUtils.sin(elapsed * 62f) * TREE_SHAKE_INTENSITY * 0.22f * fade;
    }

    private boolean isChoppableObjectTile(TiledMapTile tile) {
        if (tile == null) return false;

        int localId = tile.getId() - 6542;
        return localId == 0 || localId == 1 || localId == 2
                || (localId >= 3 && localId <= 24)
                || (localId >= 35 && localId <= 45)
                || (localId >= 53 && localId <= 82)
                || (localId >= 90 && localId <= 131)
                || localId == 163 || localId == 164
                || localId == 165 || localId == 166 || localId == 167 || localId == 168
                || (localId >= 169 && localId <= 172)
                || localId == 173 || localId == 174 || localId == 175
                || localId == 176 || localId == 178 || localId == 179
                || localId == 177 || localId == 180 || localId == 181 || localId == 182;
    }

    // These objects are removed with one hit and do not produce log drops.
    private boolean isOneHitNoDropObject(int localId) {
        return localId == 2
                || (localId >= 8 && localId <= 24)
                || (localId >= 90 && localId <= 131);
    }

    private int getRequiredChopHits(int localId) {
        if (localId == 163 || localId == 164 || localId == 173 || localId == 178) {
            return MathUtils.random(6, 10);
        }
        if (localId == 165 || localId == 166 || localId == 167 || localId == 168
                || localId == 174 || localId == 175
                || localId == 179 || localId == 180) {
            return MathUtils.random(4, 6);
        }
        if ((localId >= 169 && localId <= 172)
                || localId == 176 || localId == 177 || localId == 181 || localId == 182) {
            return 1;
        }
        return isOneHitNoDropObject(localId) ? 1 : TREE_CHOP_HITS;
    }

    private int getFa2193DropCount(int localId) {
        if (localId == 163 || localId == 164 || localId == 173 || localId == 178) {
            return MathUtils.random(6, 8);
        }
        if (localId == 165 || localId == 166 || localId == 167 || localId == 168
                || localId == 174 || localId == 175
                || localId == 179 || localId == 180) {
            return MathUtils.random(3, 4);
        }
        if ((localId >= 169 && localId <= 172)
                || localId == 176 || localId == 177 || localId == 181 || localId == 182) {
            return MathUtils.random(1, 2);
        }
        return 0;
    }

    private void handleTreeChopping() {
        if (!player.isAttacking() || player.isDead()
                || player.isDashing() || player.isJumping()) return;

        int attackSequence = player.getAttackSequence();
        if (attackSequence == lastTreeChopAttackSequence) return;

        TiledMapTileLayer layer =
                (TiledMapTileLayer) map.getLayers().get("Background_Objects");
        if (layer == null) return;

        float directionX = player.getAttackDirectionX();
        float directionY = player.getAttackDirectionY();
        float attackCenterX = player.getX()
                + directionX * TREE_ATTACK_FORWARD_OFFSET;
        float attackCenterY = player.getY()
                + directionY * TREE_ATTACK_FORWARD_OFFSET;

        int targetX = -1;
        int targetY = -1;
        float targetDistance = Float.POSITIVE_INFINITY;
        float targetWorldX = 0f;
        float targetWorldY = 0f;
        float targetImpactY = 0f;
        TiledMapTile targetTile = null;

        for (int x = 0; x < layer.getWidth(); x++) {
            for (int y = 0; y < layer.getHeight(); y++) {
                TiledMapTileLayer.Cell cell = layer.getCell(x, y);
                if (cell == null || cell.getTile() == null) continue;
                TiledMapTile tile = cell.getTile();
                if (!isChoppableObjectTile(tile)) continue;

                float treeX = x * layer.getTileWidth()
                        + layer.getRenderOffsetX() + tile.getOffsetX();
                float treeY = (y + 1) * layer.getTileHeight()
                        - layer.getRenderOffsetY() + tile.getOffsetY();

                Rectangle objectBounds = getChoppableObjectBounds(tile);
                if (objectBounds == null) continue;
                Rectangle worldObjectBounds = new Rectangle(
                        treeX + objectBounds.x,
                        treeY + objectBounds.y,
                        objectBounds.width,
                        objectBounds.height);

                if (!treeAttackOverlaps(worldObjectBounds, directionX, directionY,
                        attackCenterX, attackCenterY)) continue;

                float dx = worldObjectBounds.x
                        + worldObjectBounds.width * 0.5f - attackCenterX;
                float dy = worldObjectBounds.y
                        + worldObjectBounds.height * 0.5f - attackCenterY;
                float distance = dx * dx + dy * dy;
                if (distance < targetDistance) {
                    targetDistance = distance;
                    targetX = x;
                    targetY = y;
                    targetWorldX = treeX;
                    targetWorldY = treeY;
                    targetImpactY = treeY + objectBounds.y
                            + objectBounds.height * 0.5f;
                    targetTile = tile;
                }
            }
        }

        if (targetTile == null) return;

        lastTreeChopAttackSequence = attackSequence;
        long treeKey = (((long) targetX) << 32) ^ (targetY & 0xffffffffL);
        int damage = treeDamage.getOrDefault(treeKey, 0) + 1;
        treeDamage.put(treeKey, damage);

        if (isShakeTreeTile(targetTile)) {
            treeShakeTimers.put(getTreeShakeKey(targetWorldX, targetWorldY),
                    TREE_SHAKE_DURATION);
        }

        TextureRegion treeRegion = targetTile.getTextureRegion();
        float impactX = targetWorldX + treeRegion.getRegionWidth() * 0.5f;
        spawnTreeChips(treeRegion, impactX, targetImpactY);

        int targetLocalId = targetTile.getId() - 6542;
        int requiredHits = treeRequiredHits.computeIfAbsent(
                treeKey, key -> getRequiredChopHits(targetLocalId));
        Gdx.app.log("Object Chopping", "Object ID " + targetLocalId
                + " hit " + damage + "/" + requiredHits);

        if (damage >= requiredHits) {
            // Count full-sized, multi-hit trees toward the starter mission.
            if (requiredHits >= TREE_CHOP_HITS && !isOneHitNoDropObject(targetLocalId)) {
                missionTreesChopped = Math.min(MISSION_TREE_GOAL, missionTreesChopped + 1);
                if (activeMissionIndex == 0 && missionTreesChopped >= MISSION_TREE_GOAL) {
                    activeMissionIndex++;
                    Gdx.app.log("Mission", "Completed: Chop down a tree");
                }
            }

            TiledMapTileLayer background =
                    (TiledMapTileLayer) map.getLayers().get("Background_Objects");
            TiledMapTileLayer foreground =
                    (TiledMapTileLayer) map.getLayers().get("Foreground_Objects");
            if (background != null) background.setCell(targetX, targetY, null);
            if (foreground != null) foreground.setCell(targetX, targetY, null);

            if (mapCollision != null) {
                mapCollision.removeTileCollision("Background_Objects", targetX, targetY);
            }

            treeDamage.remove(treeKey);
            treeRequiredHits.remove(treeKey);

            int fa2193DropCount = getFa2193DropCount(targetLocalId);
            if (fa2193DropCount > 0) {
                float dropCenterX = targetWorldX
                        + treeRegion.getRegionWidth() * 0.5f - 8f;
                float dropGroundY = targetWorldY + 3f;

                for (int i = 0; i < fa2193DropCount; i++) {
                    float direction = MathUtils.randomBoolean() ? 1f : -1f;
                    float horizontalSpeed = MathUtils.random(45f, 115f);
                    float upwardSpeed = MathUtils.random(95f, 140f);

                    treeDrops.add(new TreeDrop(
                            dropCenterX + MathUtils.random(-8f, 8f),
                            dropGroundY,
                            direction * horizontalSpeed,
                            upwardSpeed,
                            fa2193DropTexture));
                }

                Gdx.app.log("Object Chopping",
                        "Object ID " + targetLocalId + " chopped down; "
                                + fa2193DropCount + " fa2193 items dropped.");
            } else if (isOneHitNoDropObject(targetLocalId)) {
                Gdx.app.log("Object Chopping",
                        "Object ID " + targetLocalId
                                + " chopped down; no item dropped.");
            } else {
                float dropCenterX = targetWorldX
                        + treeRegion.getRegionWidth() * 0.5f - 8f;
                float dropGroundY = targetWorldY + 3f;
                int dropCount = MathUtils.random(1, 4);

                for (int i = 0; i < dropCount; i++) {
                    float direction = MathUtils.randomBoolean() ? 1f : -1f;
                    float horizontalSpeed = MathUtils.random(45f, 115f);
                    float upwardSpeed = MathUtils.random(95f, 140f);

                    treeDrops.add(new TreeDrop(
                            dropCenterX + MathUtils.random(-8f, 8f),
                            dropGroundY,
                            direction * horizontalSpeed,
                            upwardSpeed,
                            treeLogTexture));
                }

                Gdx.app.log("Object Chopping",
                        "Object ID " + targetLocalId
                                + " chopped down; " + dropCount + " logs dropped.");
            }
        }
    }

    // Prefer each object's Tiled collision shape. For tiles without one, use
    // a compact lower-center footprint so the player must strike its base.
    private Rectangle getChoppableObjectBounds(TiledMapTile tile) {
        for (MapObject object : tile.getObjects()) {
            if (object instanceof PolygonMapObject) {
                return ((PolygonMapObject) object).getPolygon().getBoundingRectangle();
            }

            if (object instanceof RectangleMapObject) {
                return ((RectangleMapObject) object).getRectangle();
            }

            if (object instanceof EllipseMapObject) {
                com.badlogic.gdx.math.Ellipse ellipse =
                        ((EllipseMapObject) object).getEllipse();
                return new Rectangle(
                        ellipse.x,
                        ellipse.y,
                        ellipse.width,
                        ellipse.height);
            }

            if (object instanceof PointMapObject) {
                Vector2 point = ((PointMapObject) object).getPoint();
                // Give point markers a small usable hit area for the chopping check.
                float pointRadius = 4f;
                return new Rectangle(
                        point.x - pointRadius,
                        point.y - pointRadius,
                        pointRadius * 2f,
                        pointRadius * 2f);
            }
        }

        TextureRegion region = tile.getTextureRegion();
        if (region == null) return null;

        float width = region.getRegionWidth();
        float height = region.getRegionHeight();
        float hitWidth = Math.max(12f, width * 0.7f);
        float hitHeight = Math.max(10f, height * 0.3f);
        hitWidth = Math.min(width, hitWidth);
        hitHeight = Math.min(height, hitHeight);

        return new Rectangle(
                (width - hitWidth) * 0.5f,
                0f,
                hitWidth,
                hitHeight);
    }

    private boolean treeAttackOverlaps(
            Rectangle trunk, float directionX, float directionY,
            float attackCenterX, float attackCenterY) {
        float sideX = -directionY;
        float sideY = directionX;
        float dx = trunk.x + trunk.width * 0.5f - attackCenterX;
        float dy = trunk.y + trunk.height * 0.5f - attackCenterY;
        float halfX = trunk.width * 0.5f;
        float halfY = trunk.height * 0.5f;

        float attackRadiusX = TREE_ATTACK_HALF_LENGTH * Math.abs(directionX)
                + TREE_ATTACK_HALF_WIDTH * Math.abs(sideX);
        if (Math.abs(dx) > halfX + attackRadiusX) return false;

        float attackRadiusY = TREE_ATTACK_HALF_LENGTH * Math.abs(directionY)
                + TREE_ATTACK_HALF_WIDTH * Math.abs(sideY);
        if (Math.abs(dy) > halfY + attackRadiusY) return false;

        float forwardDistance = dx * directionX + dy * directionY;
        float treeRadiusForward = halfX * Math.abs(directionX)
                + halfY * Math.abs(directionY);
        if (Math.abs(forwardDistance)
                > TREE_ATTACK_HALF_LENGTH + treeRadiusForward) return false;

        float sideDistance = dx * sideX + dy * sideY;
        float treeRadiusSide = halfX * Math.abs(sideX)
                + halfY * Math.abs(sideY);
        return Math.abs(sideDistance)
                <= TREE_ATTACK_HALF_WIDTH + treeRadiusSide;
    }

    private void spawnTreeChips(
            TextureRegion source, float impactX, float impactY) {
        int sourceWidth = source.getRegionWidth();
        int sourceHeight = source.getRegionHeight();
        int particleCount = MathUtils.random(6, 9);

        for (int i = 0; i < particleCount; i++) {
            int fragmentWidth = MathUtils.random(2, Math.min(5, sourceWidth));
            int fragmentHeight = MathUtils.random(2, Math.min(5, sourceHeight));
            int sourceX = MathUtils.random(0, sourceWidth - fragmentWidth);
            int sourceY = MathUtils.random(0, sourceHeight - fragmentHeight);
            TextureRegion fragment = new TextureRegion(
                    source, sourceX, sourceY, fragmentWidth, fragmentHeight);

            float x = impactX + MathUtils.random(-5f, 5f);
            float y = impactY + MathUtils.random(-2f, 4f);
            treeChipParticles.add(new TreeChipParticle(
                    fragment, x, y,
                    MathUtils.random(-65f, 65f),
                    MathUtils.random(45f, 115f),
                    MathUtils.random(-360f, 360f),
                    MathUtils.random(0.32f, 0.58f)));
        }
    }

    private void updateTreeChipParticles(float delta) {
        for (Iterator<TreeChipParticle> iterator =
                treeChipParticles.iterator(); iterator.hasNext();) {
            TreeChipParticle particle = iterator.next();
            particle.life -= delta;
            if (particle.life <= 0f) {
                iterator.remove();
                continue;
            }
            particle.x += particle.velocityX * delta;
            particle.y += particle.velocityY * delta;
            particle.velocityY -= 250f * delta;
            particle.rotation += particle.rotationSpeed * delta;
        }
    }

    // Logs bounce after dropping, then get pulled toward the player like a magnet.
    // Once they reach the player, they are collected automatically.
    private void updateTreeDrops(float delta) {
        if (player == null) return;

        boolean canMagnetize = !player.isDead()
                && !player.isDashing()
                && !player.isJumping();
        float magnetRadiusSquared = LOG_MAGNET_RADIUS * LOG_MAGNET_RADIUS;
        float pickupRadiusSquared = LOG_AUTO_PICKUP_RADIUS * LOG_AUTO_PICKUP_RADIUS;
        int pickedUp = 0;

        for (Iterator<TreeDrop> iterator = treeDrops.iterator(); iterator.hasNext();) {
            TreeDrop drop = iterator.next();

            drop.x += drop.velocityX * delta;
            drop.velocityX *= Math.max(0f, 1f - 3.5f * delta);

            if (drop.bounceHeight > 0f || drop.verticalVelocity != 0f) {
                drop.verticalVelocity -= LOG_BOUNCE_GRAVITY * delta;
                drop.bounceHeight += drop.verticalVelocity * delta;

                if (drop.bounceHeight <= 0f) {
                    drop.bounceHeight = 0f;
                    drop.verticalVelocity = -drop.verticalVelocity * LOG_BOUNCE_RESTITUTION;
                    if (drop.verticalVelocity < 18f) {
                        drop.verticalVelocity = 0f;
                    }
                }
            }

            if (drop.magnetDelay > 0f) {
                drop.magnetDelay = Math.max(0f, drop.magnetDelay - delta);
                continue;
            }

            if (!canMagnetize) continue;

            float dx = player.getX() - (drop.x + 8f);
            float dy = player.getY() - (drop.groundY + drop.bounceHeight + 8f);
            float distanceSquared = dx * dx + dy * dy;

            if (distanceSquared <= pickupRadiusSquared) {
                // Stack matching items up to 64 before using another slot.
                // If every slot is full, leave the drop in the world.
                if (!canAddInventoryItem(drop.texture)) {
                    continue;
                }

                iterator.remove();
                addInventoryItem(drop.texture);
                if (drop.texture == treeLogTexture) {
                    collectedLogs++;
                    if (activeMissionIndex == 1 && collectedLogs >= MISSION_LOG_GOAL) {
                        activeMissionIndex++;
                        Gdx.app.log("Mission", "Completed: Collect 10 logs");
                    }
                }
                pickedUp++;
                continue;
            }

            if (distanceSquared <= magnetRadiusSquared) {
                float distance = (float) Math.sqrt(distanceSquared);
                float speedFactor = 1f - distance / LOG_MAGNET_RADIUS;
                float pullSpeed = MathUtils.lerp(
                        LOG_MAGNET_MIN_SPEED,
                        LOG_MAGNET_MAX_SPEED,
                        speedFactor);
                float moveDistance = Math.min(distance, pullSpeed * delta);
                float moveX = dx / distance * moveDistance;
                float moveY = dy / distance * moveDistance;
                drop.x += moveX;
                drop.groundY += moveY;
                drop.velocityX = 0f;
            }
        }

        if (pickedUp > 0) {
            Gdx.app.log("Inventory", "Automatically collected " + pickedUp
                    + " item(s). Inventory slots used: " + inventoryItems.size()
                    + "/" + MAX_INVENTORY_SLOTS + ". Total logs: " + collectedLogs);
        }
    }

    private void renderTreeChopEffects() {
        for (TreeChipParticle particle : treeChipParticles) {
            float alpha = MathUtils.clamp(particle.life / particle.maxLife, 0f, 1f);
            Color previous = batch.getColor().cpy();
            batch.setColor(previous.r, previous.g, previous.b, previous.a * alpha);
            float width = particle.region.getRegionWidth();
            float height = particle.region.getRegionHeight();
            batch.draw(particle.region,
                    particle.x, particle.y,
                    width * 0.5f, height * 0.5f,
                    width, height, 1f, 1f, particle.rotation);
            batch.setColor(previous);
        }

        for (TreeDrop drop : treeDrops) {
            if (drop.texture != null) {
                batch.draw(drop.texture, drop.x,
                        drop.groundY + drop.bounceHeight, 16f, 16f);
            }
        }
    }

    private boolean isTreeTile(TiledMapTile tile) {
        if (tile == null || tile.getTextureRegion() == null) return false;

        // The current Tiled Objects tileset uses these image dimensions for Tree1-Tree8.
        // Several trees intentionally have no collision polygon, so collision data
        // must not be used as the tree-identification test.
        TextureRegion region = tile.getTextureRegion();
        int width = region.getRegionWidth();
        int height = region.getRegionHeight();
        return (width == 68 && height == 81)
                || (width == 69 && height == 82)
                || (width == 54 && height == 71)
                || (width == 66 && height == 76)
                || (width == 61 && height == 70)
                || (width == 55 && height == 67)
                || (width == 43 && height == 53)
                || (width == 44 && height == 50);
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

        List<RenderItem> items = new ArrayList<>();

        // Actor positions are stored at sprite centers. Depth uses their feet.
        items.add(new RenderItem(player.getY() - 32f, null, true));

        for (SlimeEnemy currentSlime : slimes) {
            items.add(new RenderItem(
                    currentSlime.getY() - 32f,
                    currentSlime,
                    false));
        }

        for (FarmAnimal animal : farmAnimals) {
            // Sort using the animal's feet, accounting for its individual size.
            items.add(new RenderItem(
                    animal.getY() - animal.getDrawHeight() / 2f, animal));
        }

        for (WildAnimal animal : wildAnimals) {
            // Skip distant wildlife before adding it to the depth-sort list.
            if (!isWildAnimalInCameraRange(animal, 96f)) continue;
            items.add(new RenderItem(
                    animal.getY() - animal.getDrawHeight() / 2f, animal));
        }

        // Read every placed tile from the selected Tiled object layer.
        // Occluding objects use a localized cutout around the player;
        // trees retain their split-canopy rendering.
        TiledMapTileLayer objectLayer =
                (TiledMapTileLayer) map.getLayers().get(layerName);

        if (objectLayer != null) {
            int[] visibleBounds = getVisibleObjectTileBounds(objectLayer);
            for (int x = visibleBounds[0]; x <= visibleBounds[1]; x++) {
                for (int y = visibleBounds[2]; y <= visibleBounds[3]; y++) {
                    TiledMapTileLayer.Cell cell = objectLayer.getCell(x, y);
                    if (cell == null || cell.getTile() == null) continue;

                    TiledMapTile tile = cell.getTile();
                    float tileWorldX = x * objectLayer.getTileWidth()
                            + objectLayer.getRenderOffsetX() + tile.getOffsetX();
                    // Match OrthogonalTiledMapRenderer: Tiled Y offsets are inverted,
                    // and each cell's bottom edge is one tile above its row index.
                    float tileWorldY = (y + 1) * objectLayer.getTileHeight()
                            - objectLayer.getRenderOffsetY() + tile.getOffsetY();
                    // Give every excluded object a small depth shift so it
                    // participates in the same 2D overlap behavior, without the
                    // stronger adjustment that pushed some objects too far forward.
                    float excludedDepthAdjustment =
                            isWholeObjectFadeTile(tile) ? 0f : -2f;
                    float depthY = tileWorldY + getTileDepthOffset(tile)
                            + excludedDepthAdjustment;
                    if (isTreeTile(tile)) {
                        float canopyBottom = getTreeCanopyStartHeight(tile);
                        if (canopyBottom > 0f
                                && canopyBottom < tile.getTextureRegion().getRegionHeight()) {
                            // Split the tree into two independently depth-sorted pieces.
                            // The trunk keeps its collision depth anchor; the canopy uses
                            // its own lower edge so only the upper part passes actors.
                            items.add(new RenderItem(
                                    depthY, tile, tileWorldX, tileWorldY));
                            items.add(new RenderItem(
                                    tileWorldY + canopyBottom + excludedDepthAdjustment,
                                    tile, tileWorldX, tileWorldY, true));
                        } else {
                            items.add(new RenderItem(
                                    depthY, tile, tileWorldX, tileWorldY));
                        }
                    } else {
                        items.add(new RenderItem(
                                depthY, tile, tileWorldX, tileWorldY));
                    }
                }
            }
        }

        // Larger world Y is farther behind. Each object uses its Tiled
        // collision-shape base when available, otherwise its tile bottom.
        items.sort(
                Comparator.comparingDouble(
                        (RenderItem item) -> item.y).reversed());

        for (RenderItem item : items) {
            if (item.objectTile != null) {
                if (isTreeTile(item.objectTile)) {
                    if (item.treeCanopy) {
                        drawDepthSortedTreeCanopy(
                                item.objectTile, item.objectX, item.objectY);
                    } else {
                        drawDepthSortedTreeBase(
                                item.objectTile, item.objectX, item.objectY);
                    }
                } else {
                    drawObjectWithCutout(
                            item.objectTile,
                            item.objectX,
                            item.objectY,
                            isPlayerBehindObject(
                                    item.objectTile, item.objectX, item.objectY));
                }
            } else if (item.player) {
                player.render(batch);
            } else if (item.slime != null) {
                item.slime.render(batch);
            } else if (item.animal != null) {
                item.animal.render(batch);
            } else if (item.wildAnimal != null) {
                item.wildAnimal.render(batch);
            }
        }

        // Tree canopies are already included as independent depth-sorted items.
        // No final foreground redraw is needed, preventing nearby trees from popping.
    }

    // Visualize every object's bounds and the depth test used for the cutout.
    // Green means the player is behind the object; orange means it is not occluding.
    private void renderTreeOpacityDetectionDebug(String layerName) {
        if (map == null) return;
        MapLayer mapLayer = map.getLayers().get(layerName);
        if (!(mapLayer instanceof TiledMapTileLayer)) return;

        TiledMapTileLayer objectLayer = (TiledMapTileLayer) mapLayer;
        int[] bounds = getVisibleObjectTileBounds(objectLayer);

        debugRenderer.setProjectionMatrix(camera.combined);
        debugRenderer.begin(ShapeRenderer.ShapeType.Line);

        for (int x = bounds[0]; x <= bounds[1]; x++) {
            for (int y = bounds[2]; y <= bounds[3]; y++) {
                TiledMapTileLayer.Cell cell = objectLayer.getCell(x, y);
                if (cell == null || cell.getTile() == null) continue;

                TiledMapTile tile = cell.getTile();
                TextureRegion region = tile.getTextureRegion();
                if (region == null) continue;

                float objectX = x * objectLayer.getTileWidth()
                        + objectLayer.getRenderOffsetX() + tile.getOffsetX();
                float objectY = (y + 1) * objectLayer.getTileHeight()
                        - objectLayer.getRenderOffsetY() + tile.getOffsetY();
                boolean currentlyOccluding = isPlayerBehindObject(
                        tile, objectX, objectY);

                debugRenderer.setColor(currentlyOccluding
                        ? Color.GREEN : Color.ORANGE);
                debugRenderer.rect(
                        objectX, objectY,
                        region.getRegionWidth(), region.getRegionHeight());

                float depthY = objectY + getTileDepthOffset(tile);
                debugRenderer.line(
                        objectX, depthY,
                        objectX + region.getRegionWidth(), depthY);
            }
        }

        debugRenderer.setColor(Color.CYAN);
        debugRenderer.circle(player.getX(), player.getY() - 10f, 4f, 12);
        debugRenderer.end();
    }

    // Restrict object rendering to the camera's visible tile area, with
    // extra vertical padding so tall tree canopies remain visible at screen edges.
    private int[] getVisibleObjectTileBounds(TiledMapTileLayer layer) {
        float halfViewWidth = camera.viewportWidth * camera.zoom * 0.5f;
        float halfViewHeight = camera.viewportHeight * camera.zoom * 0.5f;
        float horizontalPadding = 64f;
        float verticalPadding = 240f;

        float minWorldX = camera.position.x - halfViewWidth - horizontalPadding
                - layer.getRenderOffsetX();
        float maxWorldX = camera.position.x + halfViewWidth + horizontalPadding
                - layer.getRenderOffsetX();
        float minWorldY = camera.position.y - halfViewHeight - verticalPadding
                + layer.getRenderOffsetY();
        float maxWorldY = camera.position.y + halfViewHeight + verticalPadding
                + layer.getRenderOffsetY();

        int minX = Math.max(0, MathUtils.floor(minWorldX / layer.getTileWidth()));
        int maxX = Math.min(layer.getWidth() - 1,
                MathUtils.ceil(maxWorldX / layer.getTileWidth()));
        int minY = Math.max(0,
                MathUtils.floor(minWorldY / layer.getTileHeight()) - 1);
        int maxY = Math.min(layer.getHeight() - 1,
                MathUtils.ceil(maxWorldY / layer.getTileHeight()) - 1);

        return new int[] { minX, maxX, minY, maxY };
    }

    // The requested Tiled local IDs 15-33 belong to Exterior_objects.
    // Their global IDs are 781-799 because that tileset starts at GID 766.
    // Emit small fragments from the bush's own texture when the player's feet step through it.
    // Local IDs are intentionally limited to the exact requested bush group.
    private boolean isStepParticleBush(TiledMapTile tile) {
        if (tile == null) return false;
        int localId = tile.getId() - 6542;
        return localId == 2
                || (localId >= 8 && localId <= 24)
                || (localId >= 90 && localId <= 131);
    }

    private void updateBushStepParticles(float delta) {
        for (Iterator<Map.Entry<Long, Float>> iterator =
                bushStepParticleCooldowns.entrySet().iterator(); iterator.hasNext();) {
            Map.Entry<Long, Float> entry = iterator.next();
            float remaining = entry.getValue() - delta;
            if (remaining <= 0f) iterator.remove();
            else entry.setValue(remaining);
        }

        if (!playerWalking || player == null || map == null) return;
        TiledMapTileLayer layer =
                (TiledMapTileLayer) map.getLayers().get("Background_Objects");
        if (layer == null) return;

        float feetX = player.getX();
        float feetY = player.getY() - 10f;
        int[] bounds = getVisibleObjectTileBounds(layer);
        for (int cellX = bounds[0]; cellX <= bounds[1]; cellX++) {
            for (int cellY = bounds[2]; cellY <= bounds[3]; cellY++) {
                TiledMapTileLayer.Cell cell = layer.getCell(cellX, cellY);
                if (cell == null || !isStepParticleBush(cell.getTile())) continue;

                TiledMapTile tile = cell.getTile();
                TextureRegion source = tile.getTextureRegion();
                if (source == null) continue;

                float bushX = cellX * layer.getTileWidth()
                        + layer.getRenderOffsetX() + tile.getOffsetX();
                float bushY = (cellY + 1) * layer.getTileHeight()
                        - layer.getRenderOffsetY() + tile.getOffsetY();
                if (feetX < bushX || feetX > bushX + source.getRegionWidth()
                        || feetY < bushY || feetY > bushY + source.getRegionHeight()) {
                    continue;
                }

                long key = (((long) cellX) << 32) ^ (cellY & 0xffffffffL);
                if (bushStepParticleCooldowns.containsKey(key)) continue;
                spawnBushStepParticles(source, feetX, feetY);
                bushStepParticleCooldowns.put(key, 0.22f);
            }
        }
    }

    private void spawnBushStepParticles(TextureRegion source, float x, float y) {
        int sourceWidth = source.getRegionWidth();
        int sourceHeight = source.getRegionHeight();
        int particleCount = MathUtils.random(5, 8);
        for (int i = 0; i < particleCount; i++) {
            int fragmentWidth = MathUtils.random(2, Math.min(4, sourceWidth));
            int fragmentHeight = MathUtils.random(2, Math.min(4, sourceHeight));
            int sourceX = MathUtils.random(0, sourceWidth - fragmentWidth);
            int sourceY = MathUtils.random(0, sourceHeight - fragmentHeight);
            TextureRegion fragment = new TextureRegion(
                    source, sourceX, sourceY, fragmentWidth, fragmentHeight);
            treeChipParticles.add(new TreeChipParticle(
                    fragment,
                    x + MathUtils.random(-5f, 5f),
                    y + MathUtils.random(-1f, 3f),
                    MathUtils.random(-45f, 45f),
                    MathUtils.random(25f, 70f),
                    MathUtils.random(-260f, 260f),
                    MathUtils.random(0.24f, 0.42f)));
        }
    }

    private boolean isVegetationTile(TiledMapTile tile) {
        int tileGid = tile.getId();
        return tileGid >= VEGETATION_FIRST_GID
                && tileGid <= VEGETATION_LAST_GID;
    }

    // Bend and lightly shift grass/flowers only while the player is walking nearby.
    // The sway fades smoothly with distance, so the plants settle as the player leaves.
    private void drawReactiveVegetation(TiledMapTile tile, float x, float y) {
        TextureRegion region = tile.getTextureRegion();
        if (region == null) return;

        int width = region.getRegionWidth();
        int height = region.getRegionHeight();
        if (height < 2) {
            batch.draw(region, x, y);
            return;
        }

        float plantCenterX = x + width * 0.5f;
        float plantCenterY = y + height * 0.35f;
        float dx = plantCenterX - player.getX();
        float dy = plantCenterY - (player.getY() - 10f);
        float distanceSquared = dx * dx + dy * dy;

        float proximity = 0f;
        if (distanceSquared < VEGETATION_SWAY_RADIUS * VEGETATION_SWAY_RADIUS) {
            float distance = (float) Math.sqrt(distanceSquared);
            proximity = 1f - distance / VEGETATION_SWAY_RADIUS;
            proximity = proximity * proximity;
        }

        float phaseOffset = x * 0.13f + y * 0.19f;
        float breezePhase = vegetationAnimationTime * 1.25f + phaseOffset;
        float phase = vegetationAnimationTime * 2.4f + phaseOffset;

        // A slow, continuous breeze gently bends every plant even when untouched.
        // Different position-based phase offsets keep nearby plants from moving in sync.
        float bendDirection = MathUtils.sin(breezePhase) * 0.85f;
        float bendAmount = height * 0.16f;

        if (playerWalking && proximity > 0f) {
            if (Math.abs(playerStepX) >= Math.abs(playerStepY)) {
                bendDirection = -Math.signum(playerStepX);
            } else {
                bendDirection = Math.signum(playerStepY);
            }

            // Keep the plant leaning while adding a gentle, continuous flutter.
            float flutter = 0.88f + 0.12f * MathUtils.sin(phase);
            bendAmount = height * 0.38f * proximity * flutter;
        }

        TextureRegion[] slices = vegetationSlices.get(tile);
        if (slices == null) {
            int sliceCount = Math.min(4, height);
            slices = new TextureRegion[sliceCount];
            for (int i = 0; i < sliceCount; i++) {
                int bottom = Math.round(i * height / (float) sliceCount);
                int top = Math.round((i + 1) * height / (float) sliceCount);
                int sliceHeight = top - bottom;
                int sourceY = height - top;
                slices[i] = new TextureRegion(region, 0, sourceY, width, sliceHeight);
            }
            vegetationSlices.put(tile, slices);
        }

        // Draw bottom-to-top strips with progressively larger offsets.
        // This curves the plant instead of rotating the whole sprite like paper.
        for (int i = 0; i < slices.length; i++) {
            float t = (i + 0.5f) / slices.length;
            float bottom = i * height / (float) slices.length;
            float top = (i + 1) * height / (float) slices.length;
            float sliceHeight = top - bottom;

            float curve = t * t;
            float flutterOffset = MathUtils.sin(phase + t * 2.2f) * bendAmount * 0.12f * t;
            float offsetX = bendDirection * bendAmount * curve + flutterOffset;

            batch.draw(slices[i], x + offsetX, y + bottom,
                    width, sliceHeight);
        }
    }

    // An object occludes the player only when the player's feet are inside
    // its sprite bounds and have crossed behind its Tiled depth anchor.
    private boolean isPlayerBehindObject(
            TiledMapTile tile, float objectX, float objectY) {
        TextureRegion region = tile.getTextureRegion();
        if (region == null) return false;

        float feetX = player.getX();
        float feetY = player.getY() - 10f;
        boolean feetInsideObject =
                feetX >= objectX && feetX <= objectX + region.getRegionWidth()
                && feetY >= objectY && feetY <= objectY + region.getRegionHeight();
        float depthY = objectY + getTileDepthOffset(tile);
        return feetInsideObject && feetY > depthY;
    }

    private void createObjectCutoutShader() {
        objectCutoutShader = new ShaderProgram(
                OBJECT_CUTOUT_VERTEX_SHADER,
                OBJECT_CUTOUT_FRAGMENT_SHADER);
        if (!objectCutoutShader.isCompiled()) {
            Gdx.app.error("Object Cutout Shader",
                    objectCutoutShader.getLog());
            objectCutoutShader.dispose();
            objectCutoutShader = null;
        }
    }

    private void beginPlayerCutout() {
        batch.setShader(objectCutoutShader);
        objectCutoutShader.setUniformf(
                "u_cutoutRect",
                player.getX() - 24f,
                player.getY() - 32f,
                48f,
                64f);
        objectCutoutShader.setUniformf("u_cutoutEnabled", 1f);
    }

    // Whole-object fading is limited to the requested local IDs in the Objects tileset.
    // Objects starts at global tile ID 6542, so subtract firstgid before checking.
    private boolean isWholeObjectFadeTile(TiledMapTile tile) {
        if (tile == null) return false;
        int localTileId = tile.getId() - 6542;
        switch (localTileId) {
            case 1:
            case 35:
            case 36:
            case 37:
            case 38:
            case 39:
            case 40:
            case 41:
            case 42:
            case 43:
            case 44:
            case 54:
            case 56:
            case 57:
            case 59:
            case 64:
            case 65:
            case 66:
            case 74:
            case 77:
            case 80:
            case 81:
            case 132:
            case 133:
            case 134:
            case 135:
            case 136:
            case 142:
            case 143:
                return true;
            default:
                return false;
        }
    }

    // Vegetation keeps its animated bending while the same localized cutout
    // is applied to every slice of the sprite.
    private void drawObjectWithCutout(
            TiledMapTile tile, float x, float y, boolean cutoutPlayer) {
        TextureRegion region = tile.getTextureRegion();
        if (region == null) return;

        // The F6 whole-tree mode disables the localized oval cutout
        // across object rendering so the two transparency modes never overlap.
        boolean useLocalizedCutout = cutoutPlayer
                && isWholeObjectFadeTile(tile)
                && transparencyMode == 0
                && objectCutoutShader != null;

        // In whole-object mode, fade any non-tree object that is currently
        // occluding the player's feet. Trees use drawTreeRegion() separately.
        Color previousColor = null;
        if (transparencyMode == 1 && cutoutPlayer
                && isWholeObjectFadeTile(tile)) {
            previousColor = new Color(batch.getColor());
            batch.setColor(
                    previousColor.r,
                    previousColor.g,
                    previousColor.b,
                    0.45f);
        }

        if (useLocalizedCutout) {
            beginPlayerCutout();
        }

        if (isVegetationTile(tile)) {
            drawReactiveVegetation(tile, x, y);
        } else {
            batch.draw(region, x, y);
        }

        if (useLocalizedCutout) {
            batch.setShader(null);
        }

        if (previousColor != null) {
            batch.setColor(previousColor);
        }
    }

    private void drawFullTree(TiledMapTile tile, float x, float y) {
        TextureRegion region = tile.getTextureRegion();
        drawTreeRegion(region, x, y, isPlayerBehindTree(tile, x, y),
                isWholeObjectFadeTile(tile),
                y, region.getRegionHeight(), y + getTileDepthOffset(tile));
    }

    private void drawDepthSortedTreeBase(TiledMapTile tile, float x, float y) {
        float shakeX = getTreeShakeOffsetX(x, y);
        float shakeY = getTreeShakeOffsetY(x, y);
        x += shakeX;
        y += shakeY;
        TextureRegion fullRegion = tile.getTextureRegion();
        float canopyBottom = getTreeCanopyStartHeight(tile);
        if (canopyBottom <= 0f || canopyBottom >= fullRegion.getRegionHeight()) {
            drawTreeRegion(fullRegion, x, y, isPlayerBehindTree(tile, x, y),
                    isWholeObjectFadeTile(tile),
                    y, fullRegion.getRegionHeight(), y + getTileDepthOffset(tile));
            return;
        }

        // Both halves use this exact integer boundary. Using the fractional
        // collision height for one half and a cropped pixel height for the
        // other can expose a thin horizontal gap between the two regions.
        int splitHeight = MathUtils.clamp(
                MathUtils.floor(canopyBottom), 1, fullRegion.getRegionHeight() - 1);

        TextureRegion base = treeBaseRegions.get(tile);
        if (base == null) {
            int sourceY = fullRegion.getRegionHeight() - splitHeight;
            base = new TextureRegion(fullRegion, 0, sourceY,
                    fullRegion.getRegionWidth(), splitHeight);
            treeBaseRegions.put(tile, base);
        }
        drawTreeRegion(base, x, y, isPlayerBehindTree(tile, x, y),
                isWholeObjectFadeTile(tile),
                y, fullRegion.getRegionHeight(), y + getTileDepthOffset(tile));
    }

    private void drawDepthSortedTreeCanopy(TiledMapTile tile, float x, float y) {
        float shakeX = getTreeShakeOffsetX(x, y);
        float shakeY = getTreeShakeOffsetY(x, y);
        x += shakeX;
        y += shakeY;
        TextureRegion fullRegion = tile.getTextureRegion();
        float canopyBottom = getTreeCanopyStartHeight(tile);
        if (canopyBottom <= 0f || canopyBottom >= fullRegion.getRegionHeight()) return;

        int splitHeight = MathUtils.clamp(
                MathUtils.floor(canopyBottom), 1, fullRegion.getRegionHeight() - 1);

        TextureRegion canopy = treeCanopyRegions.get(tile);
        if (canopy == null) {
            int canopyHeight = fullRegion.getRegionHeight() - splitHeight;
            canopy = new TextureRegion(fullRegion, 0, 0,
                    fullRegion.getRegionWidth(), canopyHeight);
            treeCanopyRegions.put(tile, canopy);
        }
        // Align the canopy's draw position to the same pixel boundary as the
        // base so filtering cannot reveal a fractional strip of the background.
        drawTreeRegion(canopy, x, y + splitHeight,
                isPlayerBehindTree(tile, x, y),
                isWholeObjectFadeTile(tile),
                y, fullRegion.getRegionHeight(), y + getTileDepthOffset(tile));
    }

    private boolean isPlayerBehindTree(TiledMapTile tile, float treeX, float treeY) {
        return isPlayerBehindObject(tile, treeX, treeY);
    }

    // Draw the sprite normally, but discard only the rounded player-sized
    // region when the object is currently covering the character.
    private void drawTreeRegion(
            TextureRegion region, float x, float y, boolean cutoutPlayer,
            boolean allowWholeObjectFade,
            float fullTreeY, float fullTreeHeight, float depthY) {
        if (region == null) return;

        if (transparencyMode == 1 && allowWholeObjectFade) {
            // Whole-tree mode uses simple player/tree bounds overlap, not the
            // localized cutout's depth-anchor test. This makes the two modes
            // independent and fades the entire tree when the player overlaps it.
            // Use the character's feet point rather than the full sprite
            // rectangle. The depth anchor prevents fading while merely beside
            // or in front of the tree; full-tree bounds keep both split halves
            // in sync.
            float feetX = player.getX();
            float feetY = player.getY() - 10f;
            boolean playerIsBehindTree =
                    feetX >= x
                    && feetX <= x + region.getRegionWidth()
                    && feetY >= fullTreeY
                    && feetY <= fullTreeY + fullTreeHeight
                    && feetY > depthY;

            if (playerIsBehindTree) {
                Color previousColor = new Color(batch.getColor());
                batch.setColor(
                        previousColor.r,
                        previousColor.g,
                        previousColor.b,
                        0.45f);
                batch.draw(region, x, y);
                batch.setColor(previousColor);
            } else {
                batch.draw(region, x, y);
            }
            return;
        }

        if (transparencyMode == 0 && allowWholeObjectFade
                && cutoutPlayer && objectCutoutShader != null) {
            // Localized mode only: modes 1 and 2 must never use the oval shader.
            beginPlayerCutout();
            batch.draw(region, x, y);
            batch.setShader(null);
        } else {
            batch.draw(region, x, y);
        }
    }

    // Draw a foreground canopy only when the player is actually behind that tree.
    // The same localized cutout keeps the canopy from covering the character.
    private void renderTreeCanopiesOverlappingActors(TiledMapTileLayer treeSource) {
        if (treeSource == null) return;

        int[] visibleBounds = getVisibleObjectTileBounds(treeSource);
        for (int x = visibleBounds[0]; x <= visibleBounds[1]; x++) {
            for (int y = visibleBounds[2]; y <= visibleBounds[3]; y++) {
                TiledMapTileLayer.Cell cell = treeSource.getCell(x, y);
                if (cell == null || cell.getTile() == null) continue;

                TiledMapTile tile = cell.getTile();
                if (!isTreeTile(tile)) continue;

                TextureRegion fullRegion = tile.getTextureRegion();
                float canopyBottom = getTreeCanopyStartHeight(tile);
                if (canopyBottom < 0f) continue;

                float treeX = x * treeSource.getTileWidth()
                        + treeSource.getRenderOffsetX() + tile.getOffsetX();
                float treeY = (y + 1) * treeSource.getTileHeight()
                        - treeSource.getRenderOffsetY() + tile.getOffsetY();
                float canopyY = treeY + canopyBottom + 1f;
                float canopyHeight = fullRegion.getRegionHeight() - canopyBottom;
                float treeRight = treeX + fullRegion.getRegionWidth();
                float canopyTop = canopyY + canopyHeight;

                TextureRegion canopy = treeCanopyRegions.get(tile);
                if (canopy == null) {
                    // TextureRegion's source Y is measured from the texture's top.
                    canopy = new TextureRegion(
                            fullRegion,
                            0,
                            0,
                            fullRegion.getRegionWidth(),
                            Math.max(1, MathUtils.floor(canopyHeight)));
                    treeCanopyRegions.put(tile, canopy);
                }

                // Do not redraw a canopy over the player when the player is
                // already in front of that tree. This avoids opaque duplicates.
                if (actorOverlapsCanopy(
                        player.getX() - 24f,
                        player.getX() + 24f,
                        player.getY() - 32f,
                        player.getY() + 32f,
                        treeX, treeRight, canopyY, canopyTop)
                        && isPlayerBehindTree(tile, treeX, treeY)) {
                    drawTreeRegion(canopy, treeX, canopyY, true,
                            isWholeObjectFadeTile(tile),
                            treeY, fullRegion.getRegionHeight(),
                            treeY + getTileDepthOffset(tile));
                }

                // Keep the existing foreground-canopy behavior for enemies.
                for (SlimeEnemy actor : slimes) {
                    if (actorOverlapsCanopy(
                            actor.getX() - 32f,
                            actor.getX() + 32f,
                            actor.getY() - 32f,
                            actor.getY() + 32f,
                            treeX, treeRight, canopyY, canopyTop)) {
                        batch.draw(canopy, treeX, canopyY);
                    }
                }
            }
        }
    }

    private boolean actorOverlapsCanopy(
            float actorLeft, float actorRight,
            float actorBottom, float actorTop,
            float treeLeft, float treeRight,
            float canopyBottom, float canopyTop) {
        return actorLeft < treeRight
                && actorRight > treeLeft
                && actorBottom < canopyTop
                && actorTop > canopyBottom;
    }

    // Returns the canopy's lower edge from the highest collision-polygon point.
    // A tree without a trunk polygon keeps its normal whole-tree depth sorting.
    private float getTreeCanopyStartHeight(TiledMapTile tile) {
        Float cachedHeight = treeBaseHeights.get(tile);
        if (cachedHeight != null) return cachedHeight;

        float highestPoint = Float.NEGATIVE_INFINITY;

        for (MapObject collisionObject : tile.getObjects()) {
            if (collisionObject instanceof PolygonMapObject) {
                Polygon polygon = ((PolygonMapObject) collisionObject).getPolygon();
                float[] vertices = polygon.getVertices();

                for (int i = 1; i < vertices.length; i += 2) {
                    highestPoint = Math.max(
                            highestPoint,
                            polygon.getY() + vertices[i]);
                }
            }
        }

        if (highestPoint == Float.NEGATIVE_INFINITY) return -1f;

        treeBaseHeights.put(tile, highestPoint);
        return highestPoint;
    }

    // Returns the lowest world-space Y point of the tree's collision polygon,
    // measured relative to the tile's bottom edge. Trees without collision
    // polygons use the tile bottom as their depth anchor.
    private float getTileDepthOffset(TiledMapTile tile) {
        float depthOffset = Float.POSITIVE_INFINITY;

        for (MapObject collisionObject : tile.getObjects()) {
            if (collisionObject instanceof PolygonMapObject) {
                Polygon polygon = ((PolygonMapObject) collisionObject).getPolygon();
                float[] vertices = polygon.getVertices();

                for (int i = 1; i < vertices.length; i += 2) {
                    depthOffset = Math.min(
                            depthOffset,
                            polygon.getY() + vertices[i]);
                }
            } else if (collisionObject instanceof RectangleMapObject) {
                depthOffset = Math.min(depthOffset,
                        ((RectangleMapObject) collisionObject).getRectangle().y);
            } else if (collisionObject instanceof EllipseMapObject) {
                depthOffset = Math.min(depthOffset,
                        ((EllipseMapObject) collisionObject).getEllipse().y);
            } else if (collisionObject instanceof PointMapObject) {
                depthOffset = Math.min(depthOffset,
                        ((PointMapObject) collisionObject).getPoint().y);
            }
        }

        return depthOffset == Float.POSITIVE_INFINITY ? 0f : depthOffset;
    }

    // Draw each complete tree behind actors first. The canopy is then
    // selectively redrawn in front only when an actor is beneath its leaves.
    private void renderTreeBases(String layerName) {

        MapLayer layer = map.getLayers().get(layerName);
        if (layer == null) return;

        for (MapObject object : layer.getObjects()) {
            if (object instanceof TiledMapTileMapObject) {
                TiledMapTileMapObject tileObject = (TiledMapTileMapObject) object;
                if (isTree(tileObject)) drawTileObject(tileObject);
            }
        }
    }

    // Draw the non-collision canopy in front of actors.
    // The collision/base portion remains behind actors in renderTreeBases().
    private void renderTreeCanopies(String layerName) {

        MapLayer layer = map.getLayers().get(layerName);
        if (layer == null) return;

        for (MapObject object : layer.getObjects()) {
            if (!(object instanceof TiledMapTileMapObject)) continue;

            TiledMapTileMapObject tileObject = (TiledMapTileMapObject) object;
            if (isTree(tileObject)) {
                drawTreeCanopy(tileObject);
            }
        }
    }

    // TmxMapLoader already converts tile collision polygons to bottom-left
    // coordinates. The highest collision vertex marks the top of the trunk.
    private float getTreeBaseHeight(TiledMapTile tile) {

        Float cachedHeight = treeBaseHeights.get(tile);
        if (cachedHeight != null) return cachedHeight;

        TextureRegion region = tile.getTextureRegion();
        float baseHeight = 0f;

        for (MapObject collisionObject : tile.getObjects()) {
            if (collisionObject instanceof PolygonMapObject) {
                Polygon polygon = ((PolygonMapObject) collisionObject).getPolygon();
                float[] vertices = polygon.getVertices();

                for (int i = 1; i < vertices.length; i += 2) {
                    baseHeight = Math.max(
                            baseHeight,
                            polygon.getY() - vertices[i]);
                }
            }
        }

        baseHeight = MathUtils.clamp(
                baseHeight,
                1f,
                region.getRegionHeight() - 1f);

        treeBaseHeights.put(tile, baseHeight);
        return baseHeight;
    }

    private void drawTreeCanopy(TiledMapTileMapObject tileObject) {

        TiledMapTile tile = tileObject.getTile();
        TextureRegion fullRegion = tile.getTextureRegion();
        float baseHeight = getTreeBaseHeight(tile);
        float canopyHeight = fullRegion.getRegionHeight() - baseHeight;

        TextureRegion canopy = treeCanopyRegions.get(tile);
        if (canopy == null) {
            // TextureRegion Y is measured from the bottom of the texture.
            // Skip the bottom collision/base section to select the upper canopy.
            canopy = new TextureRegion(
                    fullRegion,
                    0,  
                    (int) baseHeight,
                    fullRegion.getRegionWidth(),
                    (int) canopyHeight);
            treeCanopyRegions.put(tile, canopy);
        }

        float x = tileObject.getX();
        float y = tileObject.getY() + baseHeight;

        batch.draw(
                canopy,
                x,
                y,
                fullRegion.getRegionWidth() / 2f,
                canopyHeight / 2f,
                fullRegion.getRegionWidth(),
                canopyHeight,
                1f,
                1f,
                tileObject.getRotation());
    }

    private boolean isTree(TiledMapTileMapObject tileObject) {
        return tileObject != null && isTreeTile(tileObject.getTile());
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

    // Unsupported WAV bit depths should not prevent gameplay from starting.
    private Sound loadSoundSafely(String path) {
        try {
            return Gdx.audio.newSound(Gdx.files.internal(path));
        } catch (com.badlogic.gdx.utils.GdxRuntimeException ex) {
            Gdx.app.error("Audio", "Skipping unsupported sound: " + path, ex);
            return null;
        }
    }

    @Override
    public void resize(int width, int height) {

        viewport.update(width, height, false);

        if (audioStage != null) {
            audioStage.getViewport().update(width, height, true);
        }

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

        if (backgroundMusic != null) {
            backgroundMusic.stop();
            backgroundMusic.dispose();
        }

        if (slimeAttackSound != null)
            slimeAttackSound.dispose();

        if (slimeMoveSound != null)
            slimeMoveSound.dispose();

        if (playerAttackSound != null)
            playerAttackSound.dispose();

        if (playerDashSound != null)
            playerDashSound.dispose();

        if (playerJumpSound != null)
            playerJumpSound.dispose();

        if (playerMoveSound != null)
            playerMoveSound.dispose();

        if (fireUltimateInitialSound != null)
            fireUltimateInitialSound.dispose();
        if (enemyHitSound != null) enemyHitSound.dispose();
        if (playerLandingSound != null) playerLandingSound.dispose();
        if (fireboltImpactSound != null) fireboltImpactSound.dispose();
        if (uiHoverSound != null) uiHoverSound.dispose();
        if (uiConfirmSound != null) uiConfirmSound.dispose();
        if (uiDeclineSound != null) uiDeclineSound.dispose();
        if (uiDeniedSound != null) uiDeniedSound.dispose();
        if (uiPauseSound != null) uiPauseSound.dispose();
        if (uiUnpauseSound != null) uiUnpauseSound.dispose();

        if (fireUltimateDurationSound != null) {
            fireUltimateDurationSound.stop();
            fireUltimateDurationSound.dispose();
        }

        if (audioStage != null)
            audioStage.dispose();

        if (audioSkin != null)
            audioSkin.dispose();

        if (pauseBoardTexture != null) pauseBoardTexture.dispose();
        for (Texture buttonTexture : pauseButtonTextures) {
            if (buttonTexture != null) buttonTexture.dispose();
        }
        if (pauseFont != null) pauseFont.dispose();
        if (treeLogTexture != null) treeLogTexture.dispose();
        if (fa2193DropTexture != null) fa2193DropTexture.dispose();
        for (Texture icon : entityDropIcons.values()) {
            if (icon != null) icon.dispose();
        }
        entityDropIcons.clear();
        inventoryIconRegions.clear();
        dropCountedEntities.clear();
        if (objectCutoutShader != null) objectCutoutShader.dispose();
        treeChipParticles.clear();
        treeDrops.clear();
        bushStepParticleCooldowns.clear();
        treeShakeTimers.clear();
        treeDamage.clear();
        treeRequiredHits.clear();

        if (statusGuiTexture != null) statusGuiTexture.dispose();
        if (hpBarTexture != null) hpBarTexture.dispose();
        if (manaBarTexture != null) manaBarTexture.dispose();
        if (staminaBarTexture != null) staminaBarTexture.dispose();
        if (inventoryPanelTexture != null) inventoryPanelTexture.dispose();

        slimeWasAttacking.clear();
        slimeMoveSoundTimers.clear();

        if (mapRenderer != null)
            mapRenderer.dispose();

        if (map != null)
            map.dispose();

        if (player != null)
            player.dispose();

        for (SlimeEnemy currentSlime : slimes) {
            currentSlime.dispose();
        }

        slimes.clear();

        for (FarmAnimal animal : farmAnimals) {
            animal.dispose();
        }
        farmAnimals.clear();

        for (WildAnimal animal : wildAnimals) {
            animal.dispose();
        }
        wildAnimals.clear();

        if (batch != null)
            batch.dispose();

        if (minimapFrameBuffer != null) minimapFrameBuffer.dispose();
        if (minimapMaskShader != null) minimapMaskShader.dispose();
        if (minimapTreeIconTexture != null) minimapTreeIconTexture.dispose();
        if (minimapLandmarkIconTexture != null) minimapLandmarkIconTexture.dispose();
        if (minimapGoblinCampIconTexture != null) minimapGoblinCampIconTexture.dispose();
        if (minimapWaypointIconTexture != null) minimapWaypointIconTexture.dispose();

        if (debugRenderer != null)
            debugRenderer.dispose();

        Gdx.input.setInputProcessor(previousInputProcessor);
    }
}
