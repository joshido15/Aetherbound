
package io.github.some_example_name;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;

public class Slime {

    private static final int FRAME_WIDTH = 64;
    private static final int FRAME_HEIGHT = 64;

    private static final float IDLE_FRAME_DURATION = 0.15f;
    private static final float WALK_FRAME_DURATION = 0.12f;
    private static final float RUN_FRAME_DURATION = 0.09f;
    private static final float ATTACK_FRAME_DURATION = 0.10f;

    private static final float DETECTION_RANGE = 200f;
    private static final float ATTACK_RANGE = 30f;
    private static final float RETURN_RANGE = 280f;

    private static final float ROAM_RADIUS = 100f;
    private static final float ROAM_SPEED = 35f;
    private static final float CHASE_SPEED = 50f;

    private static final float ATTACK_COOLDOWN = 0.7f;

    private Texture idleTexture;
    private Texture walkTexture;
    private Texture runTexture;
    private Texture attackTexture;
    private Texture shadowTexture;

    private Animation<TextureRegion>[] idleAnimations;
    private Animation<TextureRegion>[] walkAnimations;
    private Animation<TextureRegion>[] runAnimations;
    private Animation<TextureRegion>[] attackAnimations;

    private TextureRegion shadow;

    private float x;
    private float y;

    private float spawnX;
    private float spawnY;

    private float targetX;
    private float targetY;

    private float stateTime;
    private float roamTimer;
    private float attackTimer;

    private boolean attacking;
    private boolean chasing;

    private MapCollision mapCollision;

    private enum State {
        IDLE,
        WALK,
        RUN,
        ATTACK
    }

    private State state = State.IDLE;

    public enum Direction {
        FRONT,
        BACK,
        LEFT,
        RIGHT
    }

    private Direction direction = Direction.FRONT;

    @SuppressWarnings("unchecked")
    public Slime() {

        idleTexture = new Texture("Enemies/Slime1/Idle.png");
        walkTexture = new Texture("Enemies/Slime1/Walk.png");
        runTexture = new Texture("Enemies/Slime1/Run.png");
        attackTexture = new Texture("Enemies/Slime1/Attack.png");

        shadowTexture = new Texture("Enemies/Slime1/Shadows/Shadow.png");

        idleAnimations = new Animation[4];
        walkAnimations = new Animation[4];
        runAnimations = new Animation[4];
        attackAnimations = new Animation[4];

        createAnimations(idleTexture, idleAnimations,
                IDLE_FRAME_DURATION);

        createAnimations(walkTexture, walkAnimations,
                WALK_FRAME_DURATION);

        createAnimations(runTexture, runAnimations,
                RUN_FRAME_DURATION);

        createAnimations(attackTexture, attackAnimations,
                ATTACK_FRAME_DURATION);

        shadow = new TextureRegion(shadowTexture);
    }

    @SuppressWarnings("unchecked")
    private void createAnimations(
            Texture texture,
            Animation<TextureRegion>[] animations,
            float frameDuration) {

        TextureRegion[][] frames = TextureRegion.split(
                texture,
                FRAME_WIDTH,
                FRAME_HEIGHT);

        for (int i = 0; i < 4; i++) {

            animations[i] = new Animation<>(
                    frameDuration,
                    frames[i]);

            animations[i].setPlayMode(
                    Animation.PlayMode.LOOP);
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

    public void update(float delta, Player player) {

        if (player == null) {
            return;
        }

        // Prevent unusually large movement after a lag spike.
        delta = Math.min(delta, 0.05f);

        if (attackTimer > 0f) {
            attackTimer -= delta;
        }

        float dx = player.getX() - x;
        float dy = player.getY() - y;

        float distance = (float) Math.sqrt(dx * dx + dy * dy);

        // Keep the slime from chasing too far from its spawn.
        float spawnDx = x - spawnX;
        float spawnDy = y - spawnY;

        float spawnDistance = (float) Math.sqrt(
                spawnDx * spawnDx +
                        spawnDy * spawnDy);

        if (attacking) {

            stateTime += delta;

            if (stateTime >= attackAnimations[direction.ordinal()]
                    .getAnimationDuration()) {

                attacking = false;
                attackTimer = ATTACK_COOLDOWN;
                stateTime = 0f;
                state = State.IDLE;
            }

            return;
        }

        // Detect player.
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
                    startAttack();
                }

                return;
            }

            state = State.RUN;

            moveToward(
                    player.getX(),
                    player.getY(),
                    CHASE_SPEED,
                    delta);

        } else {

            roam(delta);
        }

        stateTime += delta;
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

            // Try horizontal movement separately.
            if (canMoveTo(x + moveX, y)) {
                x += moveX;
            }

            // Try vertical movement separately.
            if (canMoveTo(x, y + moveY)) {
                y += moveY;
            }
        }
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

    // ATTACK

    private void startAttack() {

        attacking = true;
        state = State.ATTACK;
        stateTime = 0f;
    }

    // RENDER

    public void render(SpriteBatch batch) {

        TextureRegion currentFrame;

        int index = direction.ordinal();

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

            case IDLE:
            default:
                currentFrame = idleAnimations[index].getKeyFrame(stateTime);
                break;
        }

        // Shadow
        batch.draw(
                shadow,
                x - 16f,
                y - 20f,
                32f,
                18f);

        // Body
        batch.draw(
                currentFrame,
                x - FRAME_WIDTH / 2f,
                y - FRAME_HEIGHT / 2f,
                FRAME_WIDTH,
                FRAME_HEIGHT);
    }

    public void dispose() {

        idleTexture.dispose();
        walkTexture.dispose();
        runTexture.dispose();
        attackTexture.dispose();
        shadowTexture.dispose();
    }
}
