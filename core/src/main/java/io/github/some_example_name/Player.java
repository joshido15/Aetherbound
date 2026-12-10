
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

    private static final int FRAME_WIDTH = 48;
    private static final int FRAME_HEIGHT = 64;
    private static final float SCALE = 1f;

    private static final float SPEED = 120f;
    private static final float WALK_FRAME_DURATION = 0.09f;
    private static final float IDLE_FRAME_DURATION = 0.15f;

    private static final float DASH_DISTANCE = 60f;
    private static final float DASH_DURATION = 0.18f;
    private static final float DASH_COOLDOWN = 0.65f;
    private static final float DASH_FRAME_DURATION = 0.09f;
    private static final float MAX_HEALTH = 100f;
    private static final float MAX_MANA = 100f;
    private static final float MAX_STAMINA = 100f;
    private static final float DASH_STAMINA_COST = 25f;
    private static final float STAMINA_REGEN_RATE = 20f;

    private static final float JUMP_FRAME_DURATION = 0.09f;
    private static final float JUMP_DUST_DURATION = 0.35f;
    private static final float JUMP_DUST_FRAME_DURATION = 0.07f;

    private static final float ATTACK_FRAME_DURATION = 0.07f;
    private static final float ATTACK_LUNGE_DISTANCE = 42f;
    private static final float FIRE_IGNITE_FRAME_DURATION = 0.10f;
    private static final float FIRE_BREATH_FRAME_DURATION = 0.08f;
    private static final float FIRE_EXTINGUISH_FRAME_DURATION = 0.08f;

    private static final float DASH_DUST_DURATION = 0.35f;
    private static final float DASH_DUST_FRAME_DURATION = 0.07f;

    private static final float WORLD_WIDTH = 1024f;
    private static final float WORLD_HEIGHT = 1024f;

    // Collision settings retained from the original player class.
    private static final float COLLISION_WIDTH = 20f;
    private static final float COLLISION_HEIGHT = 14f;
    private static final float COLLISION_OFFSET_Y = -22f;
    private static final float COLLISION_STEP = 4f;

    // Movement collision resolution.
    private static final float MOVEMENT_STEP_SIZE = 1f;
    private static final int COLLISION_SEARCH_ITERATIONS = 12;

    private static final int DOWN = 0;
    private static final int DOWN_LEFT = 1;
    private static final int LEFT = 2;
    private static final int UP_LEFT = 3;
    private static final int UP = 4;
    private static final int UP_RIGHT = 5;
    private static final int RIGHT = 6;
    private static final int DOWN_RIGHT = 7;

    private Animation<TextureRegion>[] walkAnimations;
    private Animation<TextureRegion>[] idleAnimations;
    private Animation<TextureRegion>[] dashAnimations;
    private Animation<TextureRegion>[] jumpAnimations;
    private Animation<TextureRegion>[] deathAnimations;
    private Animation<TextureRegion>[] attackAnimations;

    private Animation<TextureRegion>[] dashDustAnimations;
    private Animation<TextureRegion>[] jumpDustAnimations;
    private Animation<TextureRegion> jumpShadowAnimation;
    private Animation<TextureRegion> fireIgniteAnimation;
    private Animation<TextureRegion> fireBreathAnimation;
    private Animation<TextureRegion> fireExtinguishAnimation;

    private final Map<String, Texture> loadedTextures = new HashMap<>();

    private Texture normalShadow;

    private MapCollision mapCollision;

    private float x;
    private float y;
    private int direction = DOWN;

    private boolean moving;
    private boolean jumping;
    private boolean dashing;
    private boolean attacking;
    private boolean dead;

    private float health = MAX_HEALTH;
    private float mana = MAX_MANA;
    private float stamina = MAX_STAMINA;

    private float stateTime;
    private float jumpElapsed;
    private float dashElapsed;
    private float attackElapsed;
    private float deathElapsed;

    private int jumpDirection = DOWN;
    private int attackDirection = DOWN;
    private int deathDirection = DOWN;

    private float attackLungeAppliedDistance;
    private int attackSequence;

    // 0 = inactive, 1 = ignition, 2 = looping breath, 3 = extinguishing.
    private int fireBreathPhase;
    private float fireBreathElapsed;
    private int fireBreathDirection = DOWN;

    private float dashTimer;
    private float dashCooldownTimer;
    private float dashDirectionX;
    private float dashDirectionY;

    private boolean airDashUsed;

    private float dashDustTimer;
    private float dashDustElapsed;
    private int dashDustDirection = DOWN;

    private float jumpDustTimer;
    private float jumpDustElapsed;
    private int jumpDustDirection = DOWN;

    private float movementX;
    private float movementY;

    public Player() {
        x = WORLD_WIDTH / 2f;
        y = WORLD_HEIGHT / 2f;
        loadAnimations();
        loadEffects();
    }

    public void setMapCollision(MapCollision mapCollision) {
        this.mapCollision = mapCollision;
    }

    @SuppressWarnings("unchecked")
    private void loadAnimations() {

        walkAnimations = new Animation[8];
        idleAnimations = new Animation[8];
        dashAnimations = new Animation[8];
        jumpAnimations = new Animation[8];
        deathAnimations = new Animation[8];
        attackAnimations = new Animation[8];
        dashDustAnimations = new Animation[8];
        jumpDustAnimations = new Animation[8];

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

        String[] jumpFiles = {
                "Jump - NEW/Normal/Jump_Down.png",
                "Jump - NEW/Normal/Jump_Left_Down.png",
                "Jump - NEW/Normal/Jump_Left_Down.png",
                "Jump - NEW/Normal/Jump_Left_Up.png",
                "Jump - NEW/Normal/Jump_Up.png",
                "Jump - NEW/Normal/Jump_Right_Up.png",
                "Jump - NEW/Normal/Jump_Right_Down.png",
                "Jump - NEW/Normal/Jump_Right_Down.png"
        };

        String[] deathFiles = {
                "Death/death_normal_down.png",
                "Death/death_normal_left_down.png",
                "Death/death_normal_left_down.png",
                "Death/death_normal_left_up.png",
                "Death/death_normal_up.png",
                "Death/death_normal_right_up.png",
                "Death/death_normal_right_down.png",
                "Death/death_normal_right_down.png"
        };

        String[] attackFiles = {
                "Knife Atk/Knife_atk_front-Sheet.png",
                "Knife Atk/Knife_atk_front-Sheet.png",
                "Knife Atk/Knife_atk_left-Sheet.png",
                "Knife Atk/Knife_atk_north-west-Sheet.png",
                "Knife Atk/Knife_atk-back-Sheet.png",
                "Knife Atk/Knife_atk_north-east-Sheet.png",
                "Knife Atk/Knife_atk_right-Sheet.png",
                "Knife Atk/Knife_atk_front-Sheet.png"
        };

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

        String[] jumpDustFiles = {
                "Jump - NEW/Dust/Jump_Dust_Down.png",
                "Jump - NEW/Dust/Jump_Dust_Left_Down.png",
                "Jump - NEW/Dust/Jump_Dust_Left_Down.png",
                "Jump - NEW/Dust/Jump_Dust_Left_Up.png",
                "Jump - NEW/Dust/Jump_Dust_Up.png",
                "Jump - NEW/Dust/Jump_Dust_Right_Up.png",
                "Jump - NEW/Dust/Jump_Dust_Right_Down.png",
                "Jump - NEW/Dust/Jump_Dust_Right_Down.png"
        };

        for (int i = 0; i < 8; i++) {

            walkAnimations[i] = loadAnimation(
                    "Sprites/Player/" + walkFiles[i], WALK_FRAME_DURATION);

            idleAnimations[i] = loadAnimation(
                    "Sprites/Player/" + idleFiles[i], IDLE_FRAME_DURATION);

            dashAnimations[i] = loadAnimation(
                    "Sprites/Player/" + dashFiles[i], DASH_FRAME_DURATION);

            jumpAnimations[i] = loadAnimation(
                    "Sprites/Player/" + jumpFiles[i], JUMP_FRAME_DURATION);

            deathAnimations[i] = loadAnimation(
                    "Sprites/Player/" + deathFiles[i], 0.12f);

            attackAnimations[i] = loadAnimation(
                    "Sprites/Player/" + attackFiles[i], ATTACK_FRAME_DURATION);

            dashDustAnimations[i] = loadAnimation(
                    "Sprites/Player/" + dashDustFiles[i], DASH_DUST_FRAME_DURATION);

            jumpDustAnimations[i] = loadAnimation(
                    "Sprites/Player/" + jumpDustFiles[i], JUMP_DUST_FRAME_DURATION);

            walkAnimations[i].setPlayMode(Animation.PlayMode.LOOP);
            idleAnimations[i].setPlayMode(Animation.PlayMode.LOOP);
            dashAnimations[i].setPlayMode(Animation.PlayMode.LOOP);

            jumpAnimations[i].setPlayMode(Animation.PlayMode.NORMAL);
            deathAnimations[i].setPlayMode(Animation.PlayMode.NORMAL);
            attackAnimations[i].setPlayMode(Animation.PlayMode.NORMAL);
            dashDustAnimations[i].setPlayMode(Animation.PlayMode.NORMAL);
            jumpDustAnimations[i].setPlayMode(Animation.PlayMode.NORMAL);
        }

        jumpShadowAnimation = loadAnimation(
                "Sprites/Player/Jump_Shadow.png", JUMP_FRAME_DURATION);

        jumpShadowAnimation.setPlayMode(Animation.PlayMode.NORMAL);

        // The 48x48 fire sheet has 3 ignition, 4 breath, and 7 extinguish frames.
        TextureRegion[][] fireFrames = TextureRegion.split(
                loadTexture("effects/Fire Effect 1/Fire Breath SpriteSheet.png"),
                48,
                48);
        fireIgniteAnimation = new Animation<>(FIRE_IGNITE_FRAME_DURATION,
                fireFrames[0][0], fireFrames[0][1], fireFrames[0][2]);
        fireBreathAnimation = new Animation<>(FIRE_BREATH_FRAME_DURATION,
                fireFrames[1][0], fireFrames[1][1], fireFrames[1][2], fireFrames[1][3]);
        fireExtinguishAnimation = new Animation<>(FIRE_EXTINGUISH_FRAME_DURATION,
                fireFrames[2][0], fireFrames[2][1], fireFrames[2][2], fireFrames[2][3],
                fireFrames[2][4], fireFrames[2][5], fireFrames[2][6]);
        fireIgniteAnimation.setPlayMode(Animation.PlayMode.NORMAL);
        fireBreathAnimation.setPlayMode(Animation.PlayMode.LOOP);
        fireExtinguishAnimation.setPlayMode(Animation.PlayMode.NORMAL);
    }

    private void loadEffects() {
        normalShadow = loadTexture("Sprites/Player/Shadow.png");
    }

    private Animation<TextureRegion> loadAnimation(String path, float frameDuration) {

        Texture texture = loadTexture(path);

        if (texture.getHeight() != FRAME_HEIGHT
                || texture.getWidth() % FRAME_WIDTH != 0) {

            throw new RuntimeException(
                    "Invalid sprite sheet: " + path
                            + " | Expected height: " + FRAME_HEIGHT
                            + " | Actual height: " + texture.getHeight());
        }

        TextureRegion[][] split = TextureRegion.split(
                texture, FRAME_WIDTH, FRAME_HEIGHT);

        return new Animation<>(frameDuration, split[0]);
    }

    private Texture loadTexture(String path) {

        if (loadedTextures.containsKey(path)) {
            return loadedTextures.get(path);
        }

        Texture texture = new Texture(Gdx.files.internal(path));

        texture.setFilter(
                Texture.TextureFilter.Nearest,
                Texture.TextureFilter.Nearest);

        loadedTextures.put(path, texture);
        return texture;
    }

    public void update(float delta) {

        stateTime += delta;

        if (dashCooldownTimer > 0f) {
            dashCooldownTimer = Math.max(0f, dashCooldownTimer - delta);
        }

        updateDust(delta);

        if (dead && Gdx.input.isKeyJustPressed(Input.Keys.R)) {
            resetPlayer();
            return;
        }

        if (dead) {
            deathElapsed += delta;
            return;
        }

        // Stamina recovers gradually whenever the player is not dashing.
        if (!dashing && stamina < MAX_STAMINA) {
            stamina = Math.min(MAX_STAMINA, stamina + STAMINA_REGEN_RATE * delta);
        }

        readMovement();

        if (moving && !dashing && !attacking && !jumping && fireBreathPhase == 0) {
            updateDirection(movementX, movementY);
        }

        if (jumping) {
            jumpElapsed += delta;

            float duration = jumpAnimations[jumpDirection].getAnimationDuration();

            if (jumpElapsed >= duration) {
                jumping = false;
                airDashUsed = false;
            }
        }

        // Attack lunge with collision.
        if (attacking) {

            attackElapsed += delta;

            float duration = attackAnimations[attackDirection]
                    .getAnimationDuration();

            float progress = Math.min(1f, attackElapsed / duration);

            float easedProgress = 1f - (float) Math.pow(1f - progress, 3);

            float targetDistance = ATTACK_LUNGE_DISTANCE * easedProgress;

            float frameDistance = targetDistance - attackLungeAppliedDistance;

            float[] vector = getDirectionVector(attackDirection);

            moveWithCollision(
                    vector[0] * frameDistance,
                    vector[1] * frameDistance);

            attackLungeAppliedDistance = targetDistance;

            if (attackElapsed >= duration) {
                attacking = false;
                attackLungeAppliedDistance = 0f;
            }
        }

        updateFireBreath(delta);

        if (Gdx.input.isKeyJustPressed(Input.Keys.K)) {
            die();
            return;
        }

        if (fireBreathPhase == 0) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.J)
                    || Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
                attack();
            }

            if (Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
                jump();
            }

            if (Gdx.input.isKeyJustPressed(Input.Keys.SHIFT_LEFT)
                    || Gdx.input.isButtonJustPressed(Input.Buttons.RIGHT)) {
                tryStartDash();
            }
        }

        if (attacking || fireBreathPhase != 0) {
            return;
        }

        if (dashing) {
            updateDash(delta);
        } else if (moving) {
            moveWithCollision(
                    movementX * SPEED * delta,
                    movementY * SPEED * delta);
        }

        applyWorldBoundaries();
    }

    // Improved collision movement.
    // Horizontal and vertical axes are resolved independently.
    private void updateFireBreath(float delta) {

        if (fireBreathPhase == 0) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.E)
                    && !attacking && !dashing && !jumping) {
                fireBreathPhase = 1;
                fireBreathElapsed = 0f;
                fireBreathDirection = direction;
            }
            return;
        }

        if (fireBreathPhase == 1) {
            fireBreathElapsed += delta;
            if (fireIgniteAnimation.isAnimationFinished(fireBreathElapsed)) {
                fireBreathPhase = 2;
                fireBreathElapsed = 0f;
            }
        } else if (fireBreathPhase == 2) {
            if (!Gdx.input.isKeyPressed(Input.Keys.E)) {
                fireBreathPhase = 3;
                fireBreathElapsed = 0f;
            } else {
                fireBreathElapsed += delta;
            }
        } else if (fireBreathPhase == 3) {
            fireBreathElapsed += delta;
            if (fireExtinguishAnimation.isAnimationFinished(fireBreathElapsed)) {
                fireBreathPhase = 0;
                fireBreathElapsed = 0f;
            }
        }
    }

    private void moveWithCollision(float dx, float dy) {

        // If collision is not assigned, move normally.
        if (mapCollision == null) {
            x += dx;
            y += dy;
            return;
        }

        float stepSize = MOVEMENT_STEP_SIZE;

        int steps = Math.max(1, (int) Math.ceil(
                Math.max(Math.abs(dx), Math.abs(dy)) / stepSize));

        float stepX = dx / steps;
        float stepY = dy / steps;

        for (int i = 0; i < steps; i++) {

            // Resolve horizontal movement first.
            if (Math.abs(stepX) > 0.0001f) {

                float targetX = x + stepX;

                if (mapCollision.canMoveTo(targetX, y)) {
                    x = targetX;
                } else {
                    x = findSafePosition(x, y, stepX, true);
                }
            }

            // Resolve vertical movement using the updated horizontal position.
            if (Math.abs(stepY) > 0.0001f) {

                float targetY = y + stepY;

                if (mapCollision.canMoveTo(x, targetY)) {
                    y = targetY;
                } else {
                    y = findSafePosition(x, y, stepY, false);
                }
            }
        }
    }

    // Finds the nearest safe position along a blocked movement axis.
    private float findSafePosition(
            float currentX,
            float currentY,
            float movement,
            boolean horizontal) {

        float low = 0f;
        float high = 1f;

        for (int i = 0; i < COLLISION_SEARCH_ITERATIONS; i++) {

            float mid = (low + high) * 0.5f;

            float testX = horizontal
                    ? currentX + movement * mid
                    : currentX;

            float testY = horizontal
                    ? currentY
                    : currentY + movement * mid;

            if (mapCollision.canMoveTo(testX, testY)) {
                low = mid;
            } else {
                high = mid;
            }
        }

        if (horizontal) {
            return currentX + movement * low;
        } else {
            return currentY + movement * low;
        }
    }

    private void updateDust(float delta) {

        if (dashDustTimer > 0f) {
            dashDustTimer -= delta;
            dashDustElapsed += delta;

            if (dashDustTimer < 0f) {
                dashDustTimer = 0f;
            }
        }

        if (jumpDustTimer > 0f) {
            jumpDustTimer -= delta;
            jumpDustElapsed += delta;

            if (jumpDustTimer < 0f) {
                jumpDustTimer = 0f;
            }
        }
    }

    private void readMovement() {

        movementX = 0f;
        movementY = 0f;

        if (Gdx.input.isKeyPressed(Input.Keys.W))
            movementY += 1f;
        if (Gdx.input.isKeyPressed(Input.Keys.S))
            movementY -= 1f;
        if (Gdx.input.isKeyPressed(Input.Keys.A))
            movementX -= 1f;
        if (Gdx.input.isKeyPressed(Input.Keys.D))
            movementX += 1f;

        moving = movementX != 0f || movementY != 0f;

        if (moving) {
            float length = (float) Math.sqrt(
                    movementX * movementX + movementY * movementY);

            movementX /= length;
            movementY /= length;
        }
    }

    private void updateDirection(float dx, float dy) {

        if (dy < 0 && dx == 0)
            direction = DOWN;
        else if (dy > 0 && dx == 0)
            direction = UP;
        else if (dx < 0 && dy == 0)
            direction = LEFT;
        else if (dx > 0 && dy == 0)
            direction = RIGHT;
        else if (dx < 0 && dy < 0)
            direction = DOWN_LEFT;
        else if (dx < 0 && dy > 0)
            direction = UP_LEFT;
        else if (dx > 0 && dy > 0)
            direction = UP_RIGHT;
        else if (dx > 0 && dy < 0)
            direction = DOWN_RIGHT;
    }

    private float[] getDirectionVector(int dir) {

        switch (dir) {
            case DOWN:
                return new float[] { 0f, -1f };
            case DOWN_LEFT:
                return new float[] { -0.7071f, -0.7071f };
            case LEFT:
                return new float[] { -1f, 0f };
            case UP_LEFT:
                return new float[] { -0.7071f, 0.7071f };
            case UP:
                return new float[] { 0f, 1f };
            case UP_RIGHT:
                return new float[] { 0.7071f, 0.7071f };
            case RIGHT:
                return new float[] { 1f, 0f };
            case DOWN_RIGHT:
                return new float[] { 0.7071f, -0.7071f };
            default:
                return new float[] { 0f, -1f };
        }
    }

    private void setDashDirectionFromFacing() {

        switch (direction) {
            case DOWN:
                dashDirectionX = 0f;
                dashDirectionY = -1f;
                break;
            case DOWN_LEFT:
                dashDirectionX = -1f;
                dashDirectionY = -1f;
                break;
            case LEFT:
                dashDirectionX = -1f;
                dashDirectionY = 0f;
                break;
            case UP_LEFT:
                dashDirectionX = -1f;
                dashDirectionY = 1f;
                break;
            case UP:
                dashDirectionX = 0f;
                dashDirectionY = 1f;
                break;
            case UP_RIGHT:
                dashDirectionX = 1f;
                dashDirectionY = 1f;
                break;
            case RIGHT:
                dashDirectionX = 1f;
                dashDirectionY = 0f;
                break;
            case DOWN_RIGHT:
                dashDirectionX = 1f;
                dashDirectionY = -1f;
                break;
        }

        normalizeDashDirection();
    }

    private void normalizeDashDirection() {

        float length = (float) Math.sqrt(
                dashDirectionX * dashDirectionX
                        + dashDirectionY * dashDirectionY);

        if (length > 0f) {
            dashDirectionX /= length;
            dashDirectionY /= length;
        }
    }

    public void jump() {

        if (dead || jumping || dashing || attacking)
            return;

        jumping = true;
        jumpDirection = direction;
        jumpElapsed = 0f;
        airDashUsed = false;

        jumpDustDirection = direction;
        jumpDustTimer = JUMP_DUST_DURATION;
        jumpDustElapsed = 0f;
    }

    private void tryStartDash() {

        if (dead || dashing || attacking || dashCooldownTimer > 0f
                || stamina < DASH_STAMINA_COST)
            return;
        if (!moving && !jumping)
            return;
        if (jumping && airDashUsed)
            return;

        if (moving) {
            dashDirectionX = movementX;
            dashDirectionY = movementY;
        } else {
            setDashDirectionFromFacing();
        }

        normalizeDashDirection();
        updateDirection(dashDirectionX, dashDirectionY);

        dashing = true;
        stamina = Math.max(0f, stamina - DASH_STAMINA_COST);
        dashTimer = DASH_DURATION;
        dashElapsed = 0f;
        dashCooldownTimer = DASH_COOLDOWN;

        if (jumping)
            airDashUsed = true;

        dashDustDirection = direction;
        dashDustTimer = DASH_DUST_DURATION;
        dashDustElapsed = 0f;
    }

    private void updateDash(float delta) {

        float previousProgress = Math.min(1f, dashElapsed / DASH_DURATION);
        dashElapsed = Math.min(DASH_DURATION, dashElapsed + delta);
        float progress = dashElapsed / DASH_DURATION;

        // Smooth acceleration and deceleration over a shorter, fixed dash distance.
        float previousEase = previousProgress * previousProgress
                * (3f - 2f * previousProgress);
        float currentEase = progress * progress * (3f - 2f * progress);
        float frameDistance = DASH_DISTANCE * (currentEase - previousEase);

        // Dash movement respects the same collision resolution.
        moveWithCollision(
                dashDirectionX * frameDistance,
                dashDirectionY * frameDistance);

        dashTimer -= delta;

        if (dashTimer <= 0f) {
            dashTimer = 0f;
            dashing = false;
        }
    }

    public void attack() {

        if (dead || attacking || dashing || jumping)
            return;

        attacking = true;
        attackDirection = direction;
        attackElapsed = 0f;
        attackLungeAppliedDistance = 0f;
        attackSequence++;
    }

    public void die() {

        if (dead)
            return;

        dead = true;

        jumping = false;
        dashing = false;
        attacking = false;
        moving = false;
        fireBreathPhase = 0;
        fireBreathElapsed = 0f;

        dashDustTimer = 0f;
        jumpDustTimer = 0f;

        movementX = 0f;
        movementY = 0f;

        attackLungeAppliedDistance = 0f;

        deathDirection = direction;
        deathElapsed = 0f;
    }

    public void resetPlayer() {

        x = WORLD_WIDTH / 2f;
        y = WORLD_HEIGHT / 2f;
        direction = DOWN;
        health = MAX_HEALTH;
        mana = MAX_MANA;
        stamina = MAX_STAMINA;

        jumping = false;
        dashing = false;
        attacking = false;
        dead = false;
        moving = false;
        fireBreathPhase = 0;
        fireBreathElapsed = 0f;

        stateTime = 0f;
        jumpElapsed = 0f;
        dashElapsed = 0f;
        attackElapsed = 0f;
        deathElapsed = 0f;

        attackLungeAppliedDistance = 0f;

        dashTimer = 0f;
        dashCooldownTimer = 0f;
        dashDirectionX = 0f;
        dashDirectionY = 0f;
        airDashUsed = false;

        dashDustTimer = 0f;
        dashDustElapsed = 0f;
        jumpDustTimer = 0f;
        jumpDustElapsed = 0f;

        movementX = 0f;
        movementY = 0f;
    }

    private void applyWorldBoundaries() {

        float halfWidth = (FRAME_WIDTH * SCALE) / 2f;
        float halfHeight = (FRAME_HEIGHT * SCALE) / 2f;

        x = Math.max(halfWidth, Math.min(WORLD_WIDTH - halfWidth, x));
        y = Math.max(halfHeight, Math.min(WORLD_HEIGHT - halfHeight, y));
    }

    public void render(SpriteBatch batch) {

        float drawWidth = FRAME_WIDTH * SCALE;
        float drawHeight = FRAME_HEIGHT * SCALE;
        float drawX = x - drawWidth / 2f;
        float drawY = y - drawHeight / 2f;

        if (!jumping) {
            batch.draw(normalShadow, drawX, drawY, drawWidth, drawHeight);
        }

        if (jumping) {
            TextureRegion frame = jumpShadowAnimation.getKeyFrame(jumpElapsed, false);
            batch.draw(frame, drawX, drawY, drawWidth, drawHeight);
        }

        if (dashDustTimer > 0f) {
            drawEffect(batch, dashDustAnimations[dashDustDirection],
                    dashDustElapsed, drawX, drawY, drawWidth, drawHeight);
        }

        if (jumpDustTimer > 0f) {
            drawEffect(batch, jumpDustAnimations[jumpDustDirection],
                    jumpDustElapsed, drawX, drawY, drawWidth, drawHeight);
        }

        TextureRegion currentFrame;

        if (dead) {
            currentFrame = deathAnimations[deathDirection].getKeyFrame(deathElapsed, false);
        } else if (attacking) {
            currentFrame = attackAnimations[attackDirection].getKeyFrame(attackElapsed, false);
        } else if (dashing) {
            currentFrame = dashAnimations[direction].getKeyFrame(dashElapsed, true);
        } else if (jumping) {
            currentFrame = jumpAnimations[jumpDirection].getKeyFrame(jumpElapsed, false);
        } else if (moving) {
            currentFrame = walkAnimations[direction].getKeyFrame(stateTime, true);
        } else {
            currentFrame = idleAnimations[direction].getKeyFrame(stateTime, true);
        }

        batch.draw(currentFrame, drawX, drawY, drawWidth, drawHeight);

        // Draw the fire in front of the character, rotated toward the locked facing direction.
        if (fireBreathPhase != 0) {
            Animation<TextureRegion> fireAnimation = fireBreathPhase == 1
                    ? fireIgniteAnimation
                    : fireBreathPhase == 2 ? fireBreathAnimation : fireExtinguishAnimation;
            TextureRegion fireFrame = fireAnimation.getKeyFrame(fireBreathElapsed,
                    fireBreathPhase == 2);
            float[] fireDirection = getDirectionVector(fireBreathDirection);
            float fireCenterX = x + fireDirection[0] * 30f;
            // Raise the effect so it lines up with the character's upper body.
            float fireCenterY = y + fireDirection[1] * 30f + 18f;
            float fireSize = 72f;
            // Mirror the right-facing sheet for LEFT instead of rotating it 180 degrees.
            // A 180-degree rotation turns the flame upside down.
            boolean facingLeft = fireBreathDirection == LEFT;
            float fireAngle = facingLeft ? 0f : (float) Math.toDegrees(
                    Math.atan2(fireDirection[1], fireDirection[0]));
            batch.draw(fireFrame,
                    fireCenterX - fireSize / 2f,
                    fireCenterY - fireSize / 2f,
                    fireSize / 2f,
                    fireSize / 2f,
                    fireSize,
                    fireSize,
                    facingLeft ? -1f : 1f,
                    1f,
                    fireAngle);
        }
    }

    private void drawEffect(
            SpriteBatch batch,
            Animation<TextureRegion> animation,
            float elapsed,
            float drawX,
            float drawY,
            float drawWidth,
            float drawHeight) {

        TextureRegion frame = animation.getKeyFrame(elapsed, false);
        batch.draw(frame, drawX, drawY, drawWidth, drawHeight);
    }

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

    public boolean isDead() {
        return dead;
    }

    public float getHealth() { return health; }
    public float getMaxHealth() { return MAX_HEALTH; }
    public float getMana() { return mana; }
    public float getMaxMana() { return MAX_MANA; }
    public float getStamina() { return stamina; }
    public float getMaxStamina() { return MAX_STAMINA; }

    // Called by enemy attacks; reaching zero health starts the existing death state.
    public void takeDamage(float amount) {
        // Dash i-frames: ignore incoming damage for the entire dash duration.
        if (dead || dashing || amount <= 0f) return;
        health = Math.max(0f, health - amount);
        if (health <= 0f) die();
    }

    public boolean isJumping() {
        return jumping;
    }

    public boolean isDashing() {
        return dashing;
    }

    public boolean isAttacking() {
        return attacking;
    }

    // Unique number for each successful player attack.
    public int getAttackSequence() {
        return attackSequence;
    }

    // Direction of the current knife attack.
    public float getAttackDirectionX() {
        return getDirectionVector(attackDirection)[0];
    }

    public float getAttackDirectionY() {
        return getDirectionVector(attackDirection)[1];
    }

    public void dispose() {
        for (Texture texture : loadedTextures.values()) {
            texture.dispose();
        }
        loadedTextures.clear();
    }
}
