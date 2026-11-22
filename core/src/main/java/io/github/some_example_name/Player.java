
package io.github.some_example_name;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

import java.util.HashMap;
import java.util.Map;

public class Player {

    // =========================
    // PLAYER SETTINGS
    // =========================

    private static final int FRAME_WIDTH = 48;
    private static final int FRAME_HEIGHT = 64;
    private static final float SCALE = 2f;

    private static final float SPEED = 220f;
    private static final float WALK_FRAME_DURATION = 0.09f;
    private static final float IDLE_FRAME_DURATION = 0.15f;

    private static final float DASH_SPEED = 650f;
    private static final float DASH_DURATION = 0.22f;
    private static final float DASH_COOLDOWN = 0.65f;
    private static final float DASH_FRAME_DURATION = 0.055f;

    private static final float DASH_DUST_DURATION = 0.35f;
    private static final float DASH_DUST_FRAME_DURATION = 0.07f;

    private static final float WORLD_WIDTH = 1024f;
    private static final float WORLD_HEIGHT = 1024f;

    // =========================
    // DIRECTIONS
    // =========================

    private static final int DOWN = 0;
    private static final int DOWN_LEFT = 1;
    private static final int LEFT = 2;
    private static final int UP_LEFT = 3;
    private static final int UP = 4;
    private static final int UP_RIGHT = 5;
    private static final int RIGHT = 6;
    private static final int DOWN_RIGHT = 7;

    // =========================
    // ANIMATIONS
    // =========================

    private Animation<TextureRegion>[] walkAnimations;
    private Animation<TextureRegion>[] idleAnimations;
    private Animation<TextureRegion>[] dashAnimations;

    // =========================
    // DASH DUST ANIMATIONS
    // =========================

    private Animation<TextureRegion>[] dashDustAnimations;

    // =========================
    // TEXTURE CACHE
    // =========================

    private final Map<String, Texture> loadedTextures = new HashMap<>();

    // =========================
    // EFFECT TEXTURES
    // =========================

    private Texture normalShadow;

    // =========================
    // PLAYER POSITION
    // =========================

    private float x;
    private float y;

    private int direction = DOWN;

    private boolean moving;
    private boolean dashing;

    private float stateTime = 0f;

    // =========================
    // DASH STATE
    // =========================

    private float dashTimer = 0f;
    private float dashCooldownTimer = 0f;

    private float dashDirectionX = 0f;
    private float dashDirectionY = 0f;

    // =========================
    // DASH DUST STATE
    // =========================

    private float dashDustTimer = 0f;
    private float dashDustElapsed = 0f;

    private int effectDirection = DOWN;

    // =========================
    // MOVEMENT INPUT
    // =========================

    private float movementX = 0f;
    private float movementY = 0f;

    // =========================
    // CONSTRUCTOR
    // =========================

    public Player() {

        // Start at the center of the world
        x = WORLD_WIDTH / 2f;
        y = WORLD_HEIGHT / 2f;

        loadAnimations();
        loadEffects();
    }

    // =========================
    // LOAD ANIMATIONS
    // =========================

    @SuppressWarnings("unchecked")
    private void loadAnimations() {

        walkAnimations = new Animation[8];
        idleAnimations = new Animation[8];
        dashAnimations = new Animation[8];
        dashDustAnimations = new Animation[8];

        // WALK FILES
        String[] walkFiles = {
                "Walk/walk_down.png",
                "Walk/walk_left_down.png",
                "Walk/walk_left_down.png",
                "Walk/walk_left_up.png",
                "Walk/walk_up.png",
                "Walk/walk_right_up.png",
                "Walk/walk_right_down.png",
                "Walk/walk_right_down.png"
        };

        // IDLE FILES
        String[] idleFiles = {
                "Idle/idle_down.png",
                "Idle/idle_left_down.png",
                "Idle/idle_left_down.png",
                "Idle/idle_left_up.png",
                "Idle/idle_up.png",
                "Idle/idle_right_up.png",
                "Idle/idle_right_down.png",
                "Idle/idle_right_down.png"
        };

        // DASH FILES
        String[] dashFiles = {
                "Dash/Dash_Down.png",
                "Dash/Dash_left_Down.png",
                "Dash/Dash_left_Down.png",
                "Dash/Dash_left_Up.png",
                "Dash/Dash_up.png",
                "Dash/Dash_right_Up.png",
                "Dash/Dash_right_Down.png",
                "Dash/Dash_right_Down.png"
        };

        // DASH DUST FILES
        String[] dashDustFiles = {
                "Dash/Dust/Dash_Dust_Down.png",
                "Dash/Dust/Dash_Dust_left_Down.png",
                "Dash/Dust/Dash_Dust_left_Down.png",
                "Dash/Dust/Dash_Dust_left_Up.png",
                "Dash/Dust/Dash_Dust_Up.png",
                "Dash/Dust/Dash_Dust_right_Up.png",
                "Dash/Dust/Dash_Dust_right_Down.png",
                "Dash/Dust/Dash_Dust_right_Down.png"
        };

        for (int i = 0; i < 8; i++) {

            // WALK
            walkAnimations[i] = loadAnimation(
                    "Sprites/Player/" + walkFiles[i],
                    WALK_FRAME_DURATION);

            walkAnimations[i].setPlayMode(Animation.PlayMode.LOOP);

            // IDLE
            idleAnimations[i] = loadAnimation(
                    "Sprites/Player/" + idleFiles[i],
                    IDLE_FRAME_DURATION);

            idleAnimations[i].setPlayMode(Animation.PlayMode.LOOP);

            // DASH
            dashAnimations[i] = loadAnimation(
                    "Sprites/Player/" + dashFiles[i],
                    DASH_FRAME_DURATION);

            dashAnimations[i].setPlayMode(Animation.PlayMode.LOOP);

            // DASH DUST
            dashDustAnimations[i] = loadAnimation(
                    "Sprites/Player/" + dashDustFiles[i],
                    DASH_DUST_FRAME_DURATION);

            dashDustAnimations[i].setPlayMode(Animation.PlayMode.NORMAL);
        }
    }

    // =========================
    // LOAD EFFECTS
    // =========================

    private void loadEffects() {

        // NORMAL SHADOW ONLY
        normalShadow = loadTexture(
                "Sprites/Player/Shadow.png");
    }

    // =========================
    // LOAD SPRITE SHEET
    // =========================

    private Animation<TextureRegion> loadAnimation(
            String path,
            float frameDuration) {

        Texture texture = loadTexture(path);

        // Validate sprite sheet dimensions
        if (texture.getHeight() != FRAME_HEIGHT ||
                texture.getWidth() % FRAME_WIDTH != 0) {

            throw new RuntimeException(
                    "Invalid sprite sheet: " + path +
                            " | Expected height: " + FRAME_HEIGHT +
                            " | Actual height: " + texture.getHeight());
        }

        // Split sprite sheet into frames
        TextureRegion[][] split = TextureRegion.split(
                texture,
                FRAME_WIDTH,
                FRAME_HEIGHT);

        TextureRegion[] frames = split[0];

        return new Animation<>(frameDuration, frames);
    }

    // =========================
    // TEXTURE LOADER
    // =========================

    private Texture loadTexture(String path) {

        Texture texture;

        // Reuse textures if already loaded
        if (loadedTextures.containsKey(path)) {

            texture = loadedTextures.get(path);

        } else {

            texture = new Texture(Gdx.files.internal(path));

            texture.setFilter(
                    Texture.TextureFilter.Nearest,
                    Texture.TextureFilter.Nearest);

            loadedTextures.put(path, texture);
        }

        return texture;
    }

    // =========================
    // UPDATE PLAYER
    // =========================

    public void update(float delta) {

        stateTime += delta;

        // Dash cooldown
        if (dashCooldownTimer > 0f) {
            dashCooldownTimer -= delta;
        }

        // DASH DUST TIMER
        if (dashDustTimer > 0f) {

            dashDustTimer -= delta;
            dashDustElapsed += delta;

            if (dashDustTimer < 0f) {
                dashDustTimer = 0f;
            }
        }

        // Read movement input
        readMovement();

        // Update existing dash
        if (dashing) {
            updateDash(delta);
            return;
        }

        // Start dash
        if (Gdx.input.isKeyJustPressed(Input.Keys.SHIFT_LEFT)
                && dashCooldownTimer <= 0f
                && moving) {

            startDash();
            return;
        }

        // NORMAL MOVEMENT
        if (moving) {

            updateDirection(movementX, movementY);

            x += movementX * SPEED * delta;
            y += movementY * SPEED * delta;
        }

        // WORLD BOUNDARIES
        applyWorldBoundaries();
    }

    // =========================
    // READ MOVEMENT
    // =========================

    private void readMovement() {

        movementX = 0f;
        movementY = 0f;

        if (Gdx.input.isKeyPressed(Input.Keys.W)) {
            movementY += 1f;
        }

        if (Gdx.input.isKeyPressed(Input.Keys.S)) {
            movementY -= 1f;
        }

        if (Gdx.input.isKeyPressed(Input.Keys.A)) {
            movementX -= 1f;
        }

        if (Gdx.input.isKeyPressed(Input.Keys.D)) {
            movementX += 1f;
        }

        moving = movementX != 0f || movementY != 0f;

        // Normalize diagonal movement
        if (moving) {

            float length = (float) Math.sqrt(
                    movementX * movementX + movementY * movementY);

            if (length > 0f) {
                movementX /= length;
                movementY /= length;
            }
        }
    }

    // =========================
    // UPDATE DIRECTION
    // =========================

    private void updateDirection(float dx, float dy) {

        if (dy < 0 && dx == 0) {
            direction = DOWN;
        } else if (dy > 0 && dx == 0) {
            direction = UP;
        } else if (dx < 0 && dy == 0) {
            direction = LEFT;
        } else if (dx > 0 && dy == 0) {
            direction = RIGHT;
        } else if (dx < 0 && dy < 0) {
            direction = DOWN_LEFT;
        } else if (dx < 0 && dy > 0) {
            direction = UP_LEFT;
        } else if (dx > 0 && dy > 0) {
            direction = UP_RIGHT;
        } else if (dx > 0 && dy < 0) {
            direction = DOWN_RIGHT;
        }
    }

    // =========================
    // DASH
    // =========================

    private void startDash() {

        dashing = true;

        dashTimer = DASH_DURATION;
        dashCooldownTimer = DASH_COOLDOWN;

        // Store dash direction
        dashDirectionX = movementX;
        dashDirectionY = movementY;

        updateDirection(dashDirectionX, dashDirectionY);

        // Start independent dash dust animation
        effectDirection = direction;
        dashDustTimer = DASH_DUST_DURATION;
        dashDustElapsed = 0f;
    }

    private void updateDash(float delta) {

        // Move player during dash
        x += dashDirectionX * DASH_SPEED * delta;
        y += dashDirectionY * DASH_SPEED * delta;

        dashTimer -= delta;

        applyWorldBoundaries();

        if (dashTimer <= 0f) {
            dashing = false;
            dashTimer = 0f;
        }
    }

    // =========================
    // WORLD BOUNDARIES
    // =========================

    private void applyWorldBoundaries() {

        float halfWidth = (FRAME_WIDTH * SCALE) / 2f;
        float halfHeight = (FRAME_HEIGHT * SCALE) / 2f;

        x = Math.max(
                halfWidth,
                Math.min(WORLD_WIDTH - halfWidth, x));

        y = Math.max(
                halfHeight,
                Math.min(WORLD_HEIGHT - halfHeight, y));
    }

    // =========================
    // RENDER PLAYER
    // =========================

    public void render(SpriteBatch batch) {

        Animation<TextureRegion> currentAnimation;

        // DASH
        if (dashing) {

            currentAnimation = dashAnimations[direction];
        }

        // WALK
        else if (moving) {

            currentAnimation = walkAnimations[direction];
        }

        // IDLE
        else {

            currentAnimation = idleAnimations[direction];
        }

        float drawWidth = FRAME_WIDTH * SCALE;
        float drawHeight = FRAME_HEIGHT * SCALE;

        float drawX = x - drawWidth / 2f;
        float drawY = y - drawHeight / 2f;

        // =========================
        // DRAW NORMAL SHADOW
        // =========================

        batch.draw(
                normalShadow,
                drawX,
                drawY,
                drawWidth,
                drawHeight);

        // =========================
        // DRAW ANIMATED DASH DUST
        // =========================

        if (dashDustTimer > 0f) {

            Animation<TextureRegion> dustAnimation = dashDustAnimations[effectDirection];

            TextureRegion dustFrame = dustAnimation.getKeyFrame(
                    dashDustElapsed,
                    false);

            batch.draw(
                    dustFrame,
                    drawX,
                    drawY,
                    drawWidth,
                    drawHeight);
        }

        // =========================
        // DRAW PLAYER
        // =========================

        TextureRegion currentFrame = currentAnimation.getKeyFrame(stateTime, true);

        batch.draw(
                currentFrame,
                drawX,
                drawY,
                drawWidth,
                drawHeight);
    }

    // =========================
    // POSITION
    // =========================

    public void setPosition(float x, float y) {

        this.x = x;
        this.y = y;

        applyWorldBoundaries();
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    // =========================
    // DISPOSE
    // =========================

    public void dispose() {

        // Dispose each texture only once
        for (Texture texture : loadedTextures.values()) {
            texture.dispose();
        }

        loadedTextures.clear();
    }
}
