package io.github.some_example_name;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import com.badlogic.gdx.math.Vector2;

public class Slime implements SlimeEnemy {

    private static final int FRAME_WIDTH = 64;
    private static final int FRAME_HEIGHT = 64;

    private static final float IDLE_FRAME_DURATION = 0.15f;
    private static final float WALK_FRAME_DURATION = 0.12f;
    private static final float RUN_FRAME_DURATION = 0.09f;
    private static final float ATTACK_FRAME_DURATION = 0.10f;
    private static final float HURT_FRAME_DURATION = 0.10f;
    private static final float DEATH_FRAME_DURATION = 0.12f;
    private static final float DEATH_FADE_DELAY = 1.0f;
    private static final float DEATH_FADE_DURATION = 2.0f;
    private static final float HURT_FLASH_DURATION = 0.075f;
    private static final float HIT_FLASH_DURATION = 0.12f;
    protected float knockbackSpeed = 170f;
    protected float knockbackDuration = 0.13f;

    protected float detectionRange = 200f;
    protected float attackRange = 12f;
    protected float returnRange = 280f;

    protected float roamRadius = 100f;
    protected float roamSpeed = 35f;
    protected float chaseSpeed = 50f;

    protected float attackCooldown = 0.7f;

    protected int maxHealth = 100;
    protected int playerDamage = 25;

    // Compact 12x10 combat hurtbox centered on the slime's position.
    // Half-width is 6 pixels and half-height is 5 pixels from the center.
    // This is separate from the visible 64x64 sprite and movement collider.
    private static final float SLIME_HURTBOX_HALF_WIDTH = 6f;
    private static final float SLIME_HURTBOX_HALF_HEIGHT = 5f;

    // Compact knife hitbox positioned just ahead of the player's current position.
    // This is deliberately short because the player already lunges during attacks.
    private static final float PLAYER_ATTACK_BOX_FORWARD_OFFSET = 7.5f;
    private static final float PLAYER_ATTACK_BOX_HALF_LENGTH = 7.5f;
    private static final float PLAYER_ATTACK_BOX_HALF_WIDTH = 10f;

    private Texture idleTexture;
    private Texture walkTexture;
    private Texture runTexture;
    private Texture attackTexture;
    private Texture hurtTexture;
    private Texture whiteHurtTexture;
    private TextureRegion[][] whiteHurtFrames;
    private Texture deathTexture;
    private Texture shadowTexture;
    private Texture healthBarPixel;

    private Animation<TextureRegion>[] idleAnimations;
    private Animation<TextureRegion>[] walkAnimations;
    private Animation<TextureRegion>[] runAnimations;
    private Animation<TextureRegion>[] attackAnimations;
    private Animation<TextureRegion>[] hurtAnimations;
    private Animation<TextureRegion>[] deathAnimations;

    private TextureRegion shadow;

    private float x;
    private float y;

    private float spawnX;
    private float spawnY;

    private float targetX;
    private float targetY;

    private float stateTime;
    private float deathElapsed;
    private float hitFlashTime;
    private List<Vector2> chasePath = new ArrayList<>();
    private float pathReplanTimer;
    private float plannedTargetX;
    private float plannedTargetY;
    private float roamTimer;
    private float attackTimer;
    private float knockbackTimer;
    private float knockbackX;
    private float knockbackY;

    private boolean hurtEvent;

    private int health = 100;
    private boolean healthBarVisible;
    private int lastHitAttackSequence;
    private boolean attacking;
    private boolean chasing;
    private boolean dead;

    private MapCollision mapCollision;

    private static final float ELEVATION_JUMP_DURATION = 0.48f;
    private static final float ELEVATION_JUMP_APEX = 0.22f;
    private static final float ELEVATION_JUMP_CLEAR_RADIUS = 16f;
    private static final float ELEVATION_JUMP_HEIGHT = 18f;
    private float elevationJumpElapsed;
    private boolean elevationJumping;
    private boolean elevationJumpShapesCaptured;
    private final Set<Object> temporarilyDisabledElevationShapes =
            Collections.newSetFromMap(new IdentityHashMap<>());

    private enum State {
        IDLE,
        WALK,
        RUN,
        ATTACK,
        HURT,
        DEAD
    }

    private State state = State.IDLE;

    // Row order in every four-row sheet:
    // 0 = Down, 1 = Up, 2 = Left, 3 = Right.
    public enum Direction {
        FRONT,
        BACK,
        LEFT,
        RIGHT
    }

    private Direction direction = Direction.FRONT;

    @SuppressWarnings("unchecked")
    public Slime() {

        idleTexture = loadTexture("Enemies/Slime1/Idle.png");
        walkTexture = loadTexture("Enemies/Slime1/Walk.png");
        runTexture = loadTexture("Enemies/Slime1/Run.png");
        attackTexture = loadTexture("Enemies/Slime1/Attack.png");
        hurtTexture = loadTexture("Enemies/Slime1/Hurt.png");
        whiteHurtTexture = createWhiteAlphaTexture("Enemies/Slime1/Hurt.png");
        whiteHurtFrames = TextureRegion.split(
                whiteHurtTexture,
                FRAME_WIDTH,
                FRAME_HEIGHT);
        deathTexture = loadTexture("Enemies/Slime1/Death.png");

        shadowTexture = loadTexture(
                "Enemies/Slime1/Shadows/Shadow.png");

        idleAnimations = new Animation[4];
        walkAnimations = new Animation[4];
        runAnimations = new Animation[4];
        attackAnimations = new Animation[4];
        hurtAnimations = new Animation[4];
        deathAnimations = new Animation[4];

        createAnimations(
                idleTexture,
                idleAnimations,
                IDLE_FRAME_DURATION,
                6,
                Animation.PlayMode.LOOP);

        createAnimations(
                walkTexture,
                walkAnimations,
                WALK_FRAME_DURATION,
                8,
                Animation.PlayMode.LOOP);

        createAnimations(
                runTexture,
                runAnimations,
                RUN_FRAME_DURATION,
                8,
                Animation.PlayMode.LOOP);

        createAnimations(
                attackTexture,
                attackAnimations,
                ATTACK_FRAME_DURATION,
                10,
                Animation.PlayMode.NORMAL);

        createAnimations(
                hurtTexture,
                hurtAnimations,
                HURT_FRAME_DURATION,
                5,
                Animation.PlayMode.NORMAL);

        createAnimations(
                deathTexture,
                deathAnimations,
                DEATH_FRAME_DURATION,
                10,
                Animation.PlayMode.NORMAL);

        shadow = new TextureRegion(shadowTexture);

        // A 1x1 white texture is stretched to draw the slime's HP bar.
        Pixmap pixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixel.setColor(1f, 1f, 1f, 1f);
        pixel.fill();

        healthBarPixel = new Texture(pixel);
        healthBarPixel.setFilter(
                Texture.TextureFilter.Nearest,
                Texture.TextureFilter.Nearest);

        pixel.dispose();
    }

    private Texture loadTexture(String path) {

        Texture texture = new Texture(path);

        texture.setFilter(
                Texture.TextureFilter.Nearest,
                Texture.TextureFilter.Nearest);

        return texture;
    }

    // Creates a white copy of a sprite sheet while preserving transparency.
    // This produces a true white flash instead of merely tinting the sprite.
    private Texture createWhiteAlphaTexture(String path) {

        Pixmap source = new Pixmap(com.badlogic.gdx.Gdx.files.internal(path));

        Pixmap white = new Pixmap(
                source.getWidth(),
                source.getHeight(),
                Pixmap.Format.RGBA8888);

        for (int py = 0; py < source.getHeight(); py++) {
            for (int px = 0; px < source.getWidth(); px++) {

                int sourcePixel = source.getPixel(px, py);
                int alpha = sourcePixel & 0x000000ff;

                white.drawPixel(px, py, 0xffffff00 | alpha);
            }
        }

        Texture texture = new Texture(white);
        texture.setFilter(
                Texture.TextureFilter.Nearest,
                Texture.TextureFilter.Nearest);

        source.dispose();
        white.dispose();

        return texture;
    }

    private void createAnimations(
            Texture texture,
            Animation<TextureRegion>[] animations,
            float frameDuration,
            int expectedColumns,
            Animation.PlayMode playMode) {

        TextureRegion[][] frames = TextureRegion.split(
                texture,
                FRAME_WIDTH,
                FRAME_HEIGHT);

        if (frames.length != 4) {
            throw new IllegalArgumentException(
                    "Invalid slime sprite sheet: expected 4 rows.");
        }

        for (int row = 0; row < 4; row++) {

            if (frames[row].length != expectedColumns) {
                throw new IllegalArgumentException(
                        "Invalid slime sprite sheet row " + (row + 1)
                                + ": expected " + expectedColumns
                                + " columns, found " + frames[row].length);
            }

            animations[row] = new Animation<>(
                    frameDuration,
                    frames[row]);

            animations[row].setPlayMode(playMode);
        }
    }

    public void setPosition(float x, float y) {

        this.x = x;
        this.y = y;

        spawnX = x;
        spawnY = y;

        chooseRoamTarget();
    }

    public void setMapCollision(MapCollision mapCollision) {
        this.mapCollision = mapCollision;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public int getHealth() {
        return health;
    }

    public int getMaxHealth() {
        return maxHealth;
    }

    protected void configureStats(int maxHealth, int damage, float chaseSpeed,
                                  float attackRange, float attackCooldown) {
        this.maxHealth = maxHealth;
        this.health = maxHealth;
        this.playerDamage = damage;
        this.chaseSpeed = chaseSpeed;
        this.attackRange = attackRange;
        this.attackCooldown = attackCooldown;
    }

    public boolean isDead() {
        return dead;
    }

    protected float getHitFlashTime() {
        return hitFlashTime;
    }

    // Expose the AI movement state so directional enemy sprites can face
    // their actual movement target instead of always tracking the player.
    public boolean isChasing() {
        return chasing;
    }

    // Used by FirstScreen to play the attack sound only when an attack begins.
    public boolean isAttacking() {
        return attacking;
    }

    // FirstScreen removes and disposes the slime after its corpse has fully faded.
    public boolean isCorpseExpired() {

        if (!dead) {
            return false;
        }

        float deathDuration = deathAnimations[direction.ordinal()].getAnimationDuration();

        float totalLifetime = deathDuration + DEATH_FADE_DELAY + DEATH_FADE_DURATION;

        return deathElapsed >= totalLifetime;
    }

    // FirstScreen consumes this once to trigger a camera shake.
    public boolean consumeHurtEvent() {
        boolean happened = hurtEvent;
        hurtEvent = false;
        return happened;
    }

    public void update(float delta, Player player) {

        if (delta <= 0f) {
            return;
        }

        delta = Math.min(delta, 0.05f);
        hitFlashTime = Math.max(0f, hitFlashTime - delta);

        // Apply the final hit's knockback while the death animation plays.
        // Keep the final death frame on screen after the animation ends.
        if (dead) {
            applyKnockback(delta);
            deathElapsed += delta;
            return;
        }

        if (attackTimer > 0f) {
            attackTimer = Math.max(0f, attackTimer - delta);
        }

        // Check each player swing once, not once per rendered frame.
        checkPlayerAttack(player);

        if (dead) {
            return;
        }

        // Pause movement while the hurt animation plays.
        if (state == State.HURT) {

            applyKnockback(delta);
            stateTime += delta;

            if (stateTime >= hurtAnimations[direction.ordinal()]
                    .getAnimationDuration()) {

                state = State.IDLE;
                stateTime = 0f;
            }

            return;
        }

        float dx = player.getX() - x;
        float dy = player.getY() - y;

        float distance = (float) Math.sqrt(dx * dx + dy * dy);

        float spawnDx = x - spawnX;
        float spawnDy = y - spawnY;

        float spawnDistance = (float) Math.sqrt(
                spawnDx * spawnDx +
                        spawnDy * spawnDy);

        updateElevationJump(delta);

        // Finish the slime's current attack before choosing another action.
        if (attacking) {

            stateTime += delta;

            if (stateTime >= attackAnimations[direction.ordinal()]
                    .getAnimationDuration()) {

                attacking = false;
                attackTimer = attackCooldown;
                stateTime = 0f;
                state = State.IDLE;
            }

            return;
        }

        // Detect the player and start chasing.
        if (!player.isDead()
                && distance <= detectionRange
                && spawnDistance <= returnRange) {

            chasing = true;

        } else if (distance > detectionRange
                || spawnDistance > returnRange
                || player.isDead()) {

            chasing = false;
        }

        if (chasing) {

            faceTarget(dx, dy);

            if (distance <= attackRange) {

                state = State.IDLE;

                if (attackTimer <= 0f) {
                    startAttack();
                }

                return;
            }

            state = State.RUN;

            moveToward(
                    player.getX(),
                    player.getY(),
                    chaseSpeed,
                    delta);

        } else {

            roam(delta);
        }

        stateTime += delta;
    }

    // PLAYER ATTACK / DAMAGE

    private void checkPlayerAttack(Player player) {

        if (player == null || !player.isAttacking()) {
            return;
        }

        int currentSequence = player.getAttackSequence();

        // A successful swing can damage this slime only once.
        if (currentSequence == lastHitAttackSequence) {
            return;
        }

        float directionX = player.getAttackDirectionX();
        float directionY = player.getAttackDirectionY();

        // The attack direction is normalized by Player.
        // Build a small oriented rectangle in front of the player.
        float sideX = -directionY;
        float sideY = directionX;

        float attackCenterX = player.getX()
                + directionX * PLAYER_ATTACK_BOX_FORWARD_OFFSET;

        float attackCenterY = player.getY()
                + directionY * PLAYER_ATTACK_BOX_FORWARD_OFFSET;

        float dx = x - attackCenterX;
        float dy = y - attackCenterY;

        // SAT: test the slime's centered 20x20 hurtbox against the
        // player's short, direction-facing knife hitbox.
        float slimeRadiusOnX = SLIME_HURTBOX_HALF_WIDTH;

        float attackRadiusOnX = PLAYER_ATTACK_BOX_HALF_LENGTH * Math.abs(directionX)
                + PLAYER_ATTACK_BOX_HALF_WIDTH * Math.abs(sideX);

        if (Math.abs(dx) > slimeRadiusOnX + attackRadiusOnX) {
            return;
        }

        float slimeRadiusOnY = SLIME_HURTBOX_HALF_HEIGHT;

        float attackRadiusOnY = PLAYER_ATTACK_BOX_HALF_LENGTH * Math.abs(directionY)
                + PLAYER_ATTACK_BOX_HALF_WIDTH * Math.abs(sideY);

        if (Math.abs(dy) > slimeRadiusOnY + attackRadiusOnY) {
            return;
        }

        float forwardDistance = dx * directionX + dy * directionY;

        float slimeRadiusOnForward = SLIME_HURTBOX_HALF_WIDTH * Math.abs(directionX)
                + SLIME_HURTBOX_HALF_HEIGHT * Math.abs(directionY);

        if (Math.abs(forwardDistance) > PLAYER_ATTACK_BOX_HALF_LENGTH + slimeRadiusOnForward) {
            return;
        }

        float sideDistance = dx * sideX + dy * sideY;

        float slimeRadiusOnSide = SLIME_HURTBOX_HALF_WIDTH * Math.abs(sideX)
                + SLIME_HURTBOX_HALF_HEIGHT * Math.abs(sideY);

        if (Math.abs(sideDistance) > PLAYER_ATTACK_BOX_HALF_WIDTH + slimeRadiusOnSide) {
            return;
        }

        if (state == State.HURT || dead) {
            return;
        }

        lastHitAttackSequence = currentSequence;
        takeDamage(playerDamage, player, true);
        player.applyMeleeRecoil();
    }

    // DEBUG: draw the exact centered 12x10 enemy combat hurtbox.
    public void debugDrawHurtbox(ShapeRenderer renderer) {

        renderer.setColor(1f, 0.2f, 0.2f, 1f);
        renderer.rect(
                x - SLIME_HURTBOX_HALF_WIDTH,
                y - SLIME_HURTBOX_HALF_HEIGHT,
                SLIME_HURTBOX_HALF_WIDTH * 2f,
                SLIME_HURTBOX_HALF_HEIGHT * 2f);
    }

    // DEBUG: draw the same oriented attack rectangle used by checkPlayerAttack.
    // It is visible only while the player is performing a knife attack.
    public static void debugDrawPlayerAttackHitbox(
            ShapeRenderer renderer,
            Player player) {

        if (player == null || !player.isAttacking()) {
            return;
        }

        float directionX = player.getAttackDirectionX();
        float directionY = player.getAttackDirectionY();

        float angle = (float) Math.toDegrees(
                Math.atan2(directionY, directionX));

        float centerX = player.getX()
                + directionX * PLAYER_ATTACK_BOX_FORWARD_OFFSET;
        float centerY = player.getY()
                + directionY * PLAYER_ATTACK_BOX_FORWARD_OFFSET;

        float width = PLAYER_ATTACK_BOX_HALF_LENGTH * 2f;
        float height = PLAYER_ATTACK_BOX_HALF_WIDTH * 2f;

        renderer.setColor(1f, 0.9f, 0.1f, 1f);
        renderer.rect(
                centerX - PLAYER_ATTACK_BOX_HALF_LENGTH,
                centerY - PLAYER_ATTACK_BOX_HALF_WIDTH,
                PLAYER_ATTACK_BOX_HALF_LENGTH,
                PLAYER_ATTACK_BOX_HALF_WIDTH,
                width,
                height,
                1f,
                1f,
                angle);
    }

    // Firebolt collision uses the same compact enemy hurtbox as melee combat.
    @Override
    public boolean receiveFireboltHit(Player source, float fireboltX, float fireboltY) {
        if (dead || state == State.HURT) {
            return false;
        }

        float dx = x - fireboltX;
        float dy = y - fireboltY;
        float hitRadius = 18f;
        if (dx * dx + dy * dy > hitRadius * hitRadius) {
            return false;
        }

        takeDamage(playerDamage, source, false);
        return true;
    }

    @Override
    public boolean receiveFireUltimateHit(Player source, float explosionX, float explosionY,
                                          float hitRadius, int damage) {
        if (dead || state == State.HURT) {
            return false;
        }

        float dx = x - explosionX;
        float dy = y - explosionY;
        if (dx * dx + dy * dy > hitRadius * hitRadius) {
            return false;
        }

        takeDamage(damage, source, false);
        return true;
    }

    private static final float FIRE_ULTIMATE_PULL_RADIUS = 170f;

    @Override
    public void pullToward(float targetX, float targetY, float strength, float delta) {
        if (dead || state == State.HURT) return;
        float dx = targetX - x;
        float dy = targetY - y;
        float distance = (float) Math.sqrt(dx * dx + dy * dy);
        if (distance < 1f || distance > FIRE_ULTIMATE_PULL_RADIUS) return;
        float pull = Math.min(distance, strength * delta);
        x += dx / distance * pull;
        y += dy / distance * pull;
    }

    private void takeDamage(int amount, Player source, boolean applyKnockback) {

        if (dead || state == State.HURT) {
            return;
        }

        health = Math.max(0, health - amount);
        healthBarVisible = true;
        hitFlashTime = HIT_FLASH_DURATION;
        hurtEvent = true;

        // Only melee hits physically push the slime away.
        if (applyKnockback) {
            float awayX = x - source.getX();
            float awayY = y - source.getY();
            float awayLength = (float) Math.sqrt(
                    awayX * awayX + awayY * awayY);

            if (awayLength > 0.001f) {
                knockbackX = awayX / awayLength;
                knockbackY = awayY / awayLength;
            } else {
                knockbackX = source.getAttackDirectionX();
                knockbackY = source.getAttackDirectionY();
            }

            knockbackTimer = knockbackDuration;
        } else {
            knockbackTimer = 0f;
        }

        // Face the attacker during the hurt/death animation.
        faceTarget(
                source.getX() - x,
                source.getY() - y);

        attacking = false;
        stateTime = 0f;

        if (health <= 0) {

            dead = true;
            chasing = false;
            state = State.DEAD;
            deathElapsed = 0f;

        } else {

            state = State.HURT;
        }
    }

    // ROAMING

    private void roam(float delta) {

        roamTimer -= delta;

        float dx = targetX - x;
        float dy = targetY - y;

        float distance = (float) Math.sqrt(dx * dx + dy * dy);

        if (distance < 5f || roamTimer <= 0f) {

            chooseRoamTarget();

            state = State.IDLE;
            return;
        }

        faceTarget(dx, dy);

        state = State.WALK;

        moveToward(
                targetX,
                targetY,
                roamSpeed,
                delta);
    }

    private void chooseRoamTarget() {

        targetX = spawnX + MathUtils.random(
                -roamRadius,
                roamRadius);

        targetY = spawnY + MathUtils.random(
                -roamRadius,
                roamRadius);

        roamTimer = MathUtils.random(2f, 5f);
    }

    // MOVEMENT + COLLISION

    private void updateElevationJump(float delta) {
        if (!elevationJumping) return;
        elevationJumpElapsed += delta;
        if (!elevationJumpShapesCaptured && elevationJumpElapsed >= ELEVATION_JUMP_APEX) {
            elevationJumpShapesCaptured = true;
            if (mapCollision != null) {
                temporarilyDisabledElevationShapes.addAll(
                        mapCollision.getNearbySlimeElevationShapes(
                                x, y, ELEVATION_JUMP_CLEAR_RADIUS));
            }
        }
        if (mapCollision != null && !temporarilyDisabledElevationShapes.isEmpty()) {
            // Scan nearby elevation triangles once, rather than scanning the
            // entire map separately for every temporarily disabled shape.
            temporarilyDisabledElevationShapes.retainAll(
                    mapCollision.getNearbySlimeElevationShapes(
                            x, y, ELEVATION_JUMP_CLEAR_RADIUS));
        }
        if (elevationJumpElapsed >= ELEVATION_JUMP_DURATION
                && temporarilyDisabledElevationShapes.isEmpty()) {
            elevationJumping = false;
            elevationJumpShapesCaptured = false;
            elevationJumpElapsed = 0f;
        }
    }

    protected float getElevationJumpVisualOffsetY() {
        if (!elevationJumping) return 0f;
        float progress = MathUtils.clamp(
                elevationJumpElapsed / ELEVATION_JUMP_DURATION, 0f, 1f);
        return MathUtils.sin(progress * MathUtils.PI) * ELEVATION_JUMP_HEIGHT;
    }

    private boolean canMoveToEnemyPosition(float targetX, float targetY) {
        if (mapCollision == null) return true;
        if (elevationJumpShapesCaptured && !temporarilyDisabledElevationShapes.isEmpty()) {
            return mapCollision.canMoveSlimeToIgnoringElevationShapes(
                    targetX, targetY, temporarilyDisabledElevationShapes);
        }
        return mapCollision.canMoveSlimeTo(targetX, targetY);
    }

    private void tryStartElevationJump(float targetX, float targetY) {
        if (elevationJumping || mapCollision == null) return;
        if (mapCollision.isSlimeBlockedOnlyByElevation(targetX, targetY)) {
            elevationJumping = true;
            elevationJumpElapsed = 0f;
            elevationJumpShapesCaptured = false;
            temporarilyDisabledElevationShapes.clear();
        }
    }

    private void moveToward(
            float targetX,
            float targetY,
            float speed,
            float delta) {

        if (mapCollision == null) {
            moveDirectlyToward(targetX, targetY, speed, delta);
            return;
        }

        pathReplanTimer = Math.max(0f, pathReplanTimer - delta);
        if (chasePath.isEmpty()) {
            if (moveDirectlyToward(targetX, targetY, speed, delta)) {
                return;
            }
            if (pathReplanTimer <= 0f) {
                rebuildChasePath(targetX, targetY);
                followChasePath(speed, delta);
            }
            return;
        }

        // Never rebuild once per frame just because the player moved beyond
        // the target threshold. Wait for the replan cooldown before searching again.
        if (pathReplanTimer <= 0f) {
            rebuildChasePath(targetX, targetY);
        }

        if (!followChasePath(speed, delta)
                && chasePath.isEmpty() && pathReplanTimer <= 0f) {
            rebuildChasePath(targetX, targetY);
            followChasePath(speed, delta);
        }
    }

    private boolean moveDirectlyToward(
            float targetX, float targetY, float speed, float delta) {
        float dx = targetX - x;
        float dy = targetY - y;
        float distance = (float) Math.sqrt(dx * dx + dy * dy);
        if (distance < 0.001f) return true;

        dx /= distance;
        dy /= distance;
        float moveX = dx * speed * delta;
        float moveY = dy * speed * delta;
        float nextX = x + moveX;
        float nextY = y + moveY;

        if (canMoveToEnemyPosition(nextX, nextY)) {
            x = nextX;
            y = nextY;
            return true;
        }

        tryStartElevationJump(nextX, nextY);
        if (canMoveToEnemyPosition(x + moveX, y)) {
            x += moveX;
        }
        if (canMoveToEnemyPosition(x, y + moveY)) {
            y += moveY;
        } else {
            tryStartElevationJump(x, y + moveY);
        }
        // Even if a small sideways slide was possible, the direct route
        // is obstructed. Trigger A* so the enemy can navigate around it.
        return false;
    }

    private void rebuildChasePath(float targetX, float targetY) {
        chasePath = EnemyPathfinder.findPath(
                mapCollision, x, y, targetX, targetY);
        plannedTargetX = targetX;
        plannedTargetY = targetY;
        pathReplanTimer = 0.65f;
    }

    private boolean followChasePath(float speed, float delta) {
        while (!chasePath.isEmpty()) {
            Vector2 waypoint = chasePath.get(0);
            float dx = waypoint.x - x;
            float dy = waypoint.y - y;
            float distance = (float) Math.sqrt(dx * dx + dy * dy);

            if (distance <= 7f) {
                chasePath.remove(0);
                continue;
            }

            float step = Math.min(distance, speed * delta);
            float nextX = x + dx / distance * step;
            float nextY = y + dy / distance * step;
            if (!canMoveToEnemyPosition(nextX, nextY)) {
                chasePath.clear();
                // A blocked waypoint should not trigger another expensive A* search
                // on the very next frame. Retry after the normal cooldown.
                pathReplanTimer = 0.65f;
                return false;
            }

            x = nextX;
            y = nextY;
            return true;
        }
        return false;
    }

    // Short knockback that still respects map collision.
    private void applyKnockback(float delta) {

        if (knockbackTimer <= 0f) {
            return;
        }

        float step = Math.min(delta, knockbackTimer);
        float distance = knockbackSpeed * step;

        float moveX = knockbackX * distance;
        float moveY = knockbackY * distance;

        float nextX = x + moveX;
        float nextY = y + moveY;

        if (canMoveTo(nextX, nextY)) {

            x = nextX;
            y = nextY;

        } else {

            // Slide along a wall if the full knockback direction is blocked.
            if (canMoveTo(x + moveX, y)) {
                x += moveX;
            }

            if (canMoveTo(x, y + moveY)) {
                y += moveY;
            }
        }

        knockbackTimer -= step;
    }

    private boolean canMoveTo(float targetX, float targetY) {

        return mapCollision == null
                || mapCollision.canMoveSlimeTo(
                        targetX,
                        targetY);
    }

    // DIRECTION

    private void faceTarget(float dx, float dy) {

        if (Math.abs(dx) > Math.abs(dy)) {

            direction = dx < 0
                    ? Direction.LEFT
                    : Direction.RIGHT;

        } else {

            direction = dy < 0
                    ? Direction.FRONT
                    : Direction.BACK;
        }
    }

    // SLIME ATTACK

    private void startAttack() {

        attacking = true;
        state = State.ATTACK;
        stateTime = 0f;
    }

    // RENDER

    public void render(SpriteBatch batch) {

        int index = direction.ordinal();

        TextureRegion currentFrame;

        switch (state) {

            case WALK:
                currentFrame = walkAnimations[index].getKeyFrame(stateTime);
                break;

            case RUN:
                currentFrame = runAnimations[index].getKeyFrame(stateTime);
                break;

            case ATTACK:
                currentFrame = attackAnimations[index].getKeyFrame(
                        stateTime,
                        false);
                break;

            case HURT:
                currentFrame = hurtAnimations[index].getKeyFrame(
                        stateTime,
                        false);
                break;

            case DEAD:
                currentFrame = deathAnimations[index].getKeyFrame(
                        deathElapsed,
                        false);
                break;

            case IDLE:
            default:
                currentFrame = idleAnimations[index].getKeyFrame(stateTime);
                break;
        }

        // Fade the corpse only after its full death animation has finished.
        float corpseAlpha = dead ? getCorpseAlpha(index) : 1f;

        if (dead && corpseAlpha <= 0f) {
            return;
        }

        // Apply the same opacity to the body and its shadow.
        batch.setColor(1f, 1f, 1f, corpseAlpha);

        // Shadow stays beneath the slime.
        batch.draw(
                shadow,
                x - 16f,
                y - 20f,
                32f,
                18f);

        // Flash the first hurt frame completely white, preserving transparency.
        if (hitFlashTime > 0f || (state == State.HURT && stateTime < HURT_FLASH_DURATION)) {

            TextureRegion whiteFrame = whiteHurtFrames[index][0];

            batch.draw(
                    whiteFrame,
                    x - FRAME_WIDTH / 2f,
                    y - FRAME_HEIGHT / 2f + getElevationJumpVisualOffsetY(),
                    FRAME_WIDTH,
                    FRAME_HEIGHT);

        } else {

            batch.draw(
                    currentFrame,
                    x - FRAME_WIDTH / 2f,
                    y - FRAME_HEIGHT / 2f + getElevationJumpVisualOffsetY(),
                    FRAME_WIDTH,
                    FRAME_HEIGHT);
        }

        // Restore the batch color so other game objects render normally.
        batch.setColor(1f, 1f, 1f, 1f);

        if (!dead && healthBarVisible) {
            renderHealthBar(batch);
        }
    }

    // Keep the corpse fully visible through the death animation,
    // wait briefly, then fade its body and shadow out.
    private float getCorpseAlpha(int directionIndex) {

        float deathAnimationDuration = deathAnimations[directionIndex].getAnimationDuration();

        float fadeStartTime = deathAnimationDuration + DEATH_FADE_DELAY;

        if (deathElapsed <= fadeStartTime) {
            return 1f;
        }

        float fadeElapsed = deathElapsed - fadeStartTime;

        return Math.max(
                0f,
                1f - fadeElapsed / DEATH_FADE_DURATION);
    }

    protected boolean hasTakenDamage() {
        return healthBarVisible;
    }

    protected void renderHealthBar(SpriteBatch batch) {

        float barWidth = 18f;
        float barHeight = 2f;
        float barBorder = 0.2f;
        float barX = x - barWidth / 2f;
        float barY = y + 15f;
        float healthRatio = health / (float) maxHealth;

        // Dark outline.
        batch.setColor(0.05f, 0.05f, 0.05f, 1f);
        batch.draw(
                healthBarPixel,
                barX - barBorder,
                barY - barBorder,
                barWidth + barBorder * 2f,
                barHeight + barBorder * 2f);

        // Red background.
        batch.setColor(0.65f, 0.12f, 0.12f, 1f);
        batch.draw(
                healthBarPixel,
                barX,
                barY,
                barWidth,
                barHeight);

        // Green remaining HP.
        batch.setColor(0.2f, 0.85f, 0.25f, 1f);
        batch.draw(
                healthBarPixel,
                barX,
                barY,
                barWidth * healthRatio,
                barHeight);

        // Restore the batch color for other game objects.
        batch.setColor(1f, 1f, 1f, 1f);
    }

    public void dispose() {

        idleTexture.dispose();
        walkTexture.dispose();
        runTexture.dispose();
        attackTexture.dispose();
        hurtTexture.dispose();
        whiteHurtTexture.dispose();
        deathTexture.dispose();
        shadowTexture.dispose();
        healthBarPixel.dispose();
    }
}
