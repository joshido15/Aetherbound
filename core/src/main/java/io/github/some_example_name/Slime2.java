package io.github.some_example_name;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

public class Slime2 implements SlimeEnemy {

    private static final int FRAME_WIDTH = 64;
    private static final int FRAME_HEIGHT = 64;

    private static final float IDLE_FRAME_DURATION = 0.15f;
    private static final float WALK_FRAME_DURATION = 0.12f;
    private static final float RUN_FRAME_DURATION = 0.12f;
    private static final float ATTACK_FRAME_DURATION = 0.10f;
    private static final float HURT_FRAME_DURATION = 0.14f;
    private static final float DEATH_FRAME_DURATION = 0.12f;
    private static final float DEATH_FADE_DELAY = 1.0f;
    private static final float DEATH_FADE_DURATION = 2.0f;
    private static final float HURT_FLASH_DURATION = 0.075f;
    private static final float KNOCKBACK_SPEED = 170f;
    private static final float KNOCKBACK_DURATION = 0.13f;

    private static final float DETECTION_RANGE = 200f;
    private static final float ATTACK_RANGE = 65f;
    private static final float RETURN_RANGE = 280f;

    private static final float ROAM_RADIUS = 100f;
    private static final float ROAM_SPEED = 35f;

    // Use the walk cycle when close, and the run cycle when farther away.
    private static final float RUN_DISTANCE_THRESHOLD = 100f;
    private static final float CHASE_WALK_SPEED = 38f;
    private static final float CHASE_RUN_SPEED = 65f;

    private static final float ATTACK_COOLDOWN = 0.7f;
    private static final float ATTACK_WINDUP_DURATION = 0.45f;

    // Total forward movement, completed during the first 35% of the attack animation.
    private static final float ATTACK_LUNGE_DISTANCE = 90f;
    private static final float ATTACK_LUNGE_DURATION_RATIO = 0.35f;

    // Slime health and incoming player damage.
    private static final int MAX_HEALTH = 100;
    private static final int PLAYER_DAMAGE = 25;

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
    private Texture idleShadowTexture;
    private Texture walkShadowTexture;
    private Texture runShadowTexture;
    private Texture attackShadowTexture;
    private Texture hurtShadowTexture;
    private Texture deathShadowTexture;
    private Texture healthBarPixel;

    private Animation<TextureRegion>[] idleAnimations;
    private Animation<TextureRegion>[] walkAnimations;
    private Animation<TextureRegion>[] runAnimations;
    private Animation<TextureRegion>[] attackAnimations;
    private Animation<TextureRegion>[] hurtAnimations;
    private Animation<TextureRegion>[] deathAnimations;

    private Animation<TextureRegion>[] idleShadowAnimations;
    private Animation<TextureRegion>[] walkShadowAnimations;
    private Animation<TextureRegion>[] runShadowAnimations;
    private Animation<TextureRegion>[] attackShadowAnimations;
    private Animation<TextureRegion>[] hurtShadowAnimations;
    private Animation<TextureRegion>[] deathShadowAnimations;

    private float x;
    private float y;

    private float spawnX;
    private float spawnY;

    private float targetX;
    private float targetY;

    private float stateTime;
    private float deathElapsed;
    private float roamTimer;
    private float attackTimer;
    private float windupTimer;
    private float knockbackTimer;
    private float knockbackX;
    private float knockbackY;
    private float attackDirectionX;
    private float attackDirectionY;

    private boolean hurtEvent;

    private int health = MAX_HEALTH;
    private int lastHitAttackSequence;
    private boolean healthBarVisible;

    private boolean attacking;
    private boolean chasing;
    private boolean dead;

    private MapCollision mapCollision;

    private enum State {
        IDLE,
        WALK,
        RUN,
        WINDUP,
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
    public Slime2() {

        // Slime2 uses separate body and shadow sprite sheets.
        idleTexture = loadTexture("Enemies/Slime2/Slime2_Idle_body.png");
        walkTexture = loadTexture("Enemies/Slime2/Slime2_Walk_body.png");
        runTexture = loadTexture("Enemies/Slime2/Slime2_Run_body.png");
        attackTexture = loadTexture("Enemies/Slime2/Slime2_Attack_body.png");
        hurtTexture = loadTexture("Enemies/Slime2/Slime2_Hurt_body.png");
        whiteHurtTexture = createWhiteAlphaTexture(
                "Enemies/Slime2/Slime2_Hurt_body.png");
        whiteHurtFrames = TextureRegion.split(
                whiteHurtTexture,
                FRAME_WIDTH,
                FRAME_HEIGHT);
        deathTexture = loadTexture("Enemies/Slime2/Slime2_Death_body.png");

        idleShadowTexture = loadTexture("Enemies/Slime2/Slime2_Idle_shadow.png");
        walkShadowTexture = loadTexture("Enemies/Slime2/Slime2_Walk_shadow.png");
        runShadowTexture = loadTexture("Enemies/Slime2/Slime2_Run_shadow.png");
        attackShadowTexture = loadTexture("Enemies/Slime2/Slime2_Attack_shadow.png");
        hurtShadowTexture = loadTexture("Enemies/Slime2/Slime2_Hurt_shadow.png");
        deathShadowTexture = loadTexture("Enemies/Slime2/Slime2_Death_shadow.png");

        idleAnimations = new Animation[4];
        walkAnimations = new Animation[4];
        runAnimations = new Animation[4];
        attackAnimations = new Animation[4];
        hurtAnimations = new Animation[4];
        deathAnimations = new Animation[4];

        idleShadowAnimations = new Animation[4];
        walkShadowAnimations = new Animation[4];
        runShadowAnimations = new Animation[4];
        attackShadowAnimations = new Animation[4];
        hurtShadowAnimations = new Animation[4];
        deathShadowAnimations = new Animation[4];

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
                11,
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

        // Shadow sheets use the same 64x64 frame grid and row order as the bodies.
        createAnimations(idleShadowTexture, idleShadowAnimations, IDLE_FRAME_DURATION,
                6, Animation.PlayMode.LOOP);
        createAnimations(walkShadowTexture, walkShadowAnimations, WALK_FRAME_DURATION,
                8, Animation.PlayMode.LOOP);
        createAnimations(runShadowTexture, runShadowAnimations, RUN_FRAME_DURATION,
                8, Animation.PlayMode.LOOP);
        createAnimations(attackShadowTexture, attackShadowAnimations, ATTACK_FRAME_DURATION,
                11, Animation.PlayMode.NORMAL);
        createAnimations(hurtShadowTexture, hurtShadowAnimations, HURT_FRAME_DURATION,
                5, Animation.PlayMode.NORMAL);
        createAnimations(deathShadowTexture, deathShadowAnimations, DEATH_FRAME_DURATION,
                10, Animation.PlayMode.NORMAL);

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
        return MAX_HEALTH;
    }

    public boolean isDead() {
        return dead;
    }

    // Exposes the attack state so FirstScreen can trigger the slime attack sound.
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

        // Wind up before lunging so the player can read the incoming attack.
        if (state == State.WINDUP) {
            faceTarget(dx, dy);
            windupTimer -= delta;
            stateTime += delta;

            if (windupTimer <= 0f) {
                startAttack(dx, dy);
            }

            return;
        }

        // Finish the slime's current attack before choosing another action.
        if (attacking) {

            // Complete the lunge during the first 35% of the attack animation.
            // The remaining animation frames play without additional forward movement.
            float attackDuration = attackAnimations[direction.ordinal()]
                    .getAnimationDuration();
            float lungeDuration = attackDuration * ATTACK_LUNGE_DURATION_RATIO;
            float previousProgress = Math.min(stateTime / lungeDuration, 1f);
            float nextProgress = Math.min((stateTime + delta) / lungeDuration, 1f);
            float lungeDistance = ATTACK_LUNGE_DISTANCE
                    * (nextProgress - previousProgress);

            moveByAttackLunge(
                    attackDirectionX * lungeDistance,
                    attackDirectionY * lungeDistance);

            stateTime += delta;

            if (stateTime >= attackDuration) {

                attacking = false;
                attackTimer = ATTACK_COOLDOWN;
                stateTime = 0f;
                state = State.IDLE;
            }

            return;
        }

        // Detect the player and start chasing.
        if (!player.isDead()
                && distance <= DETECTION_RANGE
                && spawnDistance <= RETURN_RANGE) {

            chasing = true;

        } else if (distance > DETECTION_RANGE
                || spawnDistance > RETURN_RANGE
                || player.isDead()) {

            chasing = false;
        }

        if (chasing) {

            faceTarget(dx, dy);

            if (distance <= ATTACK_RANGE) {

                state = State.IDLE;

                if (attackTimer <= 0f) {
                    startWindup(dx, dy);
                }

                return;
            }

            // Walk while relatively close to the player; use the Run
            // sprite sheet when the player is farther away.
            State chaseState = distance >= RUN_DISTANCE_THRESHOLD
                    ? State.RUN
                    : State.WALK;

            if (state != chaseState) {
                stateTime = 0f;
                state = chaseState;
            }

            float chaseSpeed = chaseState == State.RUN
                    ? CHASE_RUN_SPEED
                    : CHASE_WALK_SPEED;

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
        takeDamage(PLAYER_DAMAGE, player, true);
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

        takeDamage(PLAYER_DAMAGE, source, false);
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

            knockbackTimer = KNOCKBACK_DURATION;
        } else {
            knockbackTimer = 0f;
        }

        // Face the attacker during the hurt/death animation.
        faceTarget(
                source.getX() - x,
                source.getY() - y);

        attacking = false;
        // Start the hurt animation at frame zero for every successful hit.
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
                ROAM_SPEED,
                delta);
    }

    private void chooseRoamTarget() {

        targetX = spawnX + MathUtils.random(
                -ROAM_RADIUS,
                ROAM_RADIUS);

        targetY = spawnY + MathUtils.random(
                -ROAM_RADIUS,
                ROAM_RADIUS);

        roamTimer = MathUtils.random(2f, 5f);
    }

    // MOVEMENT + COLLISION

    private void moveToward(
            float targetX,
            float targetY,
            float speed,
            float delta) {

        float dx = targetX - x;
        float dy = targetY - y;

        float distance = (float) Math.sqrt(dx * dx + dy * dy);

        if (distance < 0.001f) {
            return;
        }

        dx /= distance;
        dy /= distance;

        float moveX = dx * speed * delta;
        float moveY = dy * speed * delta;

        float nextX = x + moveX;
        float nextY = y + moveY;

        if (canMoveTo(nextX, nextY)) {

            x = nextX;
            y = nextY;

        } else {

            if (canMoveTo(x + moveX, y)) {
                x += moveX;
            }

            if (canMoveTo(x, y + moveY)) {
                y += moveY;
            }
        }
    }

    // Short knockback that still respects map collision.
    private void applyKnockback(float delta) {

        if (knockbackTimer <= 0f) {
            return;
        }

        float step = Math.min(delta, knockbackTimer);
        float distance = KNOCKBACK_SPEED * step;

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

    private void startWindup(float dx, float dy) {
        faceTarget(dx, dy);
        windupTimer = ATTACK_WINDUP_DURATION;
        stateTime = 0f;
        attacking = false;
        state = State.WINDUP;
    }

    private void startAttack(float dx, float dy) {

        float distance = (float) Math.sqrt(dx * dx + dy * dy);

        if (distance > 0.001f) {
            attackDirectionX = dx / distance;
            attackDirectionY = dy / distance;
        } else {
            attackDirectionX = 0f;
            attackDirectionY = 0f;
        }

        attacking = true;
        state = State.ATTACK;
        stateTime = 0f;
    }

    // Apply the attack lunge while respecting the same map collision used by walking.
    private void moveByAttackLunge(float moveX, float moveY) {

        float nextX = x + moveX;
        float nextY = y + moveY;

        if (canMoveTo(nextX, nextY)) {
            x = nextX;
            y = nextY;
        } else {
            // Allow a small slide along walls when the full lunge is blocked.
            if (canMoveTo(x + moveX, y)) {
                x += moveX;
            }

            if (canMoveTo(x, y + moveY)) {
                y += moveY;
            }
        }
    }

    // RENDER

    public void render(SpriteBatch batch) {

        int index = direction.ordinal();

        TextureRegion currentFrame;
        TextureRegion currentShadowFrame;

        switch (state) {

            case WALK:
                currentFrame = walkAnimations[index].getKeyFrame(stateTime);
                currentShadowFrame = walkShadowAnimations[index].getKeyFrame(stateTime);
                break;

            case RUN:
                currentFrame = runAnimations[index].getKeyFrame(stateTime);
                currentShadowFrame = runShadowAnimations[index].getKeyFrame(stateTime);
                break;

            case WINDUP:
                currentFrame = idleAnimations[index].getKeyFrame(stateTime);
                currentShadowFrame = idleShadowAnimations[index].getKeyFrame(stateTime);
                break;

            case ATTACK:
                currentFrame = attackAnimations[index].getKeyFrame(
                        stateTime,
                        false);
                currentShadowFrame = attackShadowAnimations[index].getKeyFrame(stateTime, false);
                break;

            case HURT:
                currentFrame = hurtAnimations[index].getKeyFrame(
                        stateTime,
                        false);
                currentShadowFrame = hurtShadowAnimations[index].getKeyFrame(stateTime, false);
                break;

            case DEAD:
                currentFrame = deathAnimations[index].getKeyFrame(
                        deathElapsed,
                        false);
                currentShadowFrame = deathShadowAnimations[index].getKeyFrame(deathElapsed, false);
                break;

            case IDLE:
            default:
                currentFrame = idleAnimations[index].getKeyFrame(stateTime);
                currentShadowFrame = idleShadowAnimations[index].getKeyFrame(stateTime);
                break;
        }

        // Fade the corpse only after its full death animation has finished.
        float corpseAlpha = dead ? getCorpseAlpha(index) : 1f;

        if (dead && corpseAlpha <= 0f) {
            return;
        }

        // Shrink during the wind-up, then gradually return to normal size
        // as the slime travels forward during its lunge.
        float bodyScale = 1f;

        if (state == State.WINDUP) {
            float windupProgress = 1f - (windupTimer / ATTACK_WINDUP_DURATION);
            bodyScale = 1f - 0.35f * windupProgress;
        } else if (state == State.ATTACK) {
            float attackDuration = attackAnimations[index].getAnimationDuration();
            float lungeDuration = attackDuration * ATTACK_LUNGE_DURATION_RATIO;
            float lungeProgress = Math.min(stateTime / lungeDuration, 1f);
            bodyScale = 0.65f + 0.35f * lungeProgress;
        }

        // Apply the same opacity and size change to the body and its shadow.
        batch.setColor(1f, 1f, 1f, corpseAlpha);

        batch.draw(
                currentShadowFrame,
                x - FRAME_WIDTH / 2f,
                y - FRAME_HEIGHT / 2f,
                FRAME_WIDTH / 2f,
                FRAME_HEIGHT / 2f,
                FRAME_WIDTH,
                FRAME_HEIGHT,
                bodyScale,
                bodyScale,
                0f);

        // Flash the first hurt frame completely white, preserving transparency.
        if (state == State.HURT && stateTime < HURT_FLASH_DURATION) {

            TextureRegion whiteFrame = whiteHurtFrames[index][0];

            batch.draw(
                    whiteFrame,
                    x - FRAME_WIDTH / 2f,
                    y - FRAME_HEIGHT / 2f,
                    FRAME_WIDTH,
                    FRAME_HEIGHT);

        } else {

            if (state == State.WINDUP) {
                batch.setColor(1f, 0.88f, 0.55f, corpseAlpha);
            }

            batch.draw(
                    currentFrame,
                    x - FRAME_WIDTH / 2f,
                    y - FRAME_HEIGHT / 2f,
                    FRAME_WIDTH / 2f,
                    FRAME_HEIGHT / 2f,
                    FRAME_WIDTH,
                    FRAME_HEIGHT,
                    bodyScale,
                    bodyScale,
                    0f);
        }

        // Restore the batch color so other game objects render normally.
        batch.setColor(1f, 1f, 1f, 1f);

        if (healthBarVisible && !dead) {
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

    private void renderHealthBar(SpriteBatch batch) {

        float barWidth = 18f;
        float barHeight = 2f;
        float barBorder = 0.2f;
        float barX = x - barWidth / 2f;
        float barY = y + 15f;
        float healthRatio = health / (float) MAX_HEALTH;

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
        idleShadowTexture.dispose();
        walkShadowTexture.dispose();
        runShadowTexture.dispose();
        attackShadowTexture.dispose();
        hurtShadowTexture.dispose();
        deathShadowTexture.dispose();
        healthBarPixel.dispose();
    }
}
