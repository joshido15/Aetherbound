package io.github.some_example_name;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

/**
 * A peacefully roaming farm animal.
 *
 * Sprite-sheet layout (top-to-bottom):
 * rows 0-3 = walk down, up, left, right
 * rows 4-7 = idle down, up, left, right
 * Every sheet contains six columns and eight rows. Source frame sizes may
 * differ between animals; each animal keeps its sheet's native frame size in
 * world units so larger and smaller species remain proportional.
 */
public class FarmAnimal {

    private static final int FRAME_COLUMNS = 6;
    private static final int TOTAL_ROWS = 8;
    private static final int DIRECTION_ROWS = 4;

    private static final float WALK_FRAME_DURATION = 0.14f;
    private static final float IDLE_FRAME_DURATION = 0.20f;
    private static final float ARRIVAL_DISTANCE = 4f;
    private static final float COLLISION_STEP_DISTANCE = 3f;

    // Same forward-facing knife hitbox used by the slime combat system.
    private static final float PLAYER_ATTACK_FORWARD_OFFSET = 7.5f;
    private static final float PLAYER_ATTACK_HALF_LENGTH = 7.5f;
    private static final float PLAYER_ATTACK_HALF_WIDTH = 10f;
    private static final float DEATH_FADE_DURATION = 0.45f;

    private static final int DOWN = 0;
    private static final int UP = 1;
    private static final int LEFT = 2;
    private static final int RIGHT = 3;

    private final String name;
    private final Texture texture;
    private final Animation<TextureRegion>[] walkAnimations;
    private final Animation<TextureRegion>[] idleAnimations;
    private final MapCollision mapCollision;
    private final float drawWidth;
    private final float drawHeight;

    private final float homeX;
    private final float homeY;
    private final float roamRadius;
    private final float moveSpeed;

    private float x;
    private float y;
    private float targetX;
    private float targetY;
    private float stateTime;
    private float idleTimer;
    private int direction = DOWN;
    private boolean moving;
    private boolean dead;
    private float deathTimer;
    private int lastHitAttackSequence = -1;

    @SuppressWarnings("unchecked")
    public FarmAnimal(String name, String spritePath,
                      float startX, float startY,
                      MapCollision mapCollision) {
        this.name = name;
        this.x = startX;
        this.y = startY;
        this.homeX = startX;
        this.homeY = startY;
        this.mapCollision = mapCollision;
        this.roamRadius = MathUtils.random(75f, 125f);
        this.moveSpeed = MathUtils.random(22f, 36f);

        texture = new Texture(com.badlogic.gdx.Gdx.files.internal(spritePath));
        texture.setFilter(Texture.TextureFilter.Nearest,
                Texture.TextureFilter.Nearest);

        int sheetWidth = texture.getWidth();
        int sheetHeight = texture.getHeight();
        // Some sheets are authored at a smaller pixel resolution (for
        // example, Chick is 96x128: six 16x16 frames across and eight rows).
        // Derive the source frame size from the required 6x8 grid, then
        // scale every animal to the same 64x64 size in the game world.
        if (sheetWidth % FRAME_COLUMNS != 0
                || sheetHeight % TOTAL_ROWS != 0) {
            texture.dispose();
            throw new IllegalArgumentException(
                    "Invalid animal sprite dimensions for " + name
                    + ". Expected a 6-column by 8-row sheet, got "
                    + sheetWidth + "x" + sheetHeight);
        }

        int sourceFrameWidth = sheetWidth / FRAME_COLUMNS;
        int sourceFrameHeight = sheetHeight / TOTAL_ROWS;

        // Use the frame's native pixel dimensions as its world dimensions.
        // This keeps 64px, 32px, and 16px animal sheets at different natural
        // sizes instead of enlarging every species to the same 64x64 box.
        this.drawWidth = sourceFrameWidth;
        this.drawHeight = sourceFrameHeight;

        TextureRegion[][] frames = TextureRegion.split(
                texture, sourceFrameWidth, sourceFrameHeight);

        if (frames.length != TOTAL_ROWS || frames[0].length != FRAME_COLUMNS) {
            texture.dispose();
            throw new IllegalArgumentException(
                    "Animal sprite sheet " + spritePath
                    + " must contain at least 8 rows and 6 columns.");
        }

        walkAnimations = new Animation[DIRECTION_ROWS];
        idleAnimations = new Animation[DIRECTION_ROWS];

        for (int row = 0; row < DIRECTION_ROWS; row++) {
            TextureRegion[] walkFrames = new TextureRegion[FRAME_COLUMNS];
            TextureRegion[] idleFrames = new TextureRegion[FRAME_COLUMNS];

            for (int column = 0; column < FRAME_COLUMNS; column++) {
                walkFrames[column] = frames[row][column];
                idleFrames[column] = frames[row + 4][column];
            }

            walkAnimations[row] = new Animation<>(
                    WALK_FRAME_DURATION, walkFrames);
            idleAnimations[row] = new Animation<>(
                    IDLE_FRAME_DURATION, idleFrames);

            walkAnimations[row].setPlayMode(Animation.PlayMode.LOOP);
            idleAnimations[row].setPlayMode(Animation.PlayMode.LOOP);
        }

        startIdle(MathUtils.random(0.5f, 2.0f));
    }

    public void update(float delta) {
        if (delta <= 0f) return;

        if (dead) {
            deathTimer += delta;
            return;
        }

        stateTime += delta;

        if (!moving) {
            idleTimer -= delta;
            if (idleTimer <= 0f) {
                chooseDestination();
                moving = true;
                stateTime = 0f;
            }
            return;
        }

        float dx = targetX - x;
        float dy = targetY - y;
        float distanceSquared = dx * dx + dy * dy;

        if (distanceSquared <= ARRIVAL_DISTANCE * ARRIVAL_DISTANCE) {
            startIdle(MathUtils.random(1.0f, 3.5f));
            return;
        }

        // The sheets provide four cardinal directions, so move on one axis
        // at a time instead of displaying a misleading diagonal direction.
        float moveX = 0f;
        float moveY = 0f;

        if (Math.abs(dx) > Math.abs(dy)) {
            if (dx < 0f) {
                direction = LEFT;
                moveX = -1f;
            } else {
                direction = RIGHT;
                moveX = 1f;
            }
        } else {
            if (dy < 0f) {
                direction = DOWN;
                moveY = -1f;
            } else {
                direction = UP;
                moveY = 1f;
            }
        }

        float distance = moveSpeed * delta;
        float nextX = x + moveX * distance;
        float nextY = y + moveY * distance;

        // Check short movement increments so an animal cannot step through
        // a narrow wall when a frame has a long delta time.
        int steps = Math.max(1,
                MathUtils.ceil(distance / COLLISION_STEP_DISTANCE));
        boolean blocked = false;

        for (int i = 1; i <= steps; i++) {
            float testX = x + (nextX - x) * (i / (float) steps);
            float testY = y + (nextY - y) * (i / (float) steps);

            if (mapCollision != null
                    && !mapCollision.canMoveSlimeTo(testX, testY)) {
                blocked = true;
                break;
            }
        }

        if (blocked) {
            startIdle(MathUtils.random(0.8f, 2.0f));
            return;
        }

        x = nextX;
        y = nextY;
    }

    private void chooseDestination() {
        // Pick a destination inside a circle around this animal's home point.
        float angle = MathUtils.random(0f, MathUtils.PI2);
        float radius = MathUtils.random(roamRadius * 0.25f, roamRadius);
        targetX = homeX + MathUtils.cos(angle) * radius;
        targetY = homeY + MathUtils.sin(angle) * radius;

        if (Math.abs(targetX - x) + Math.abs(targetY - y) < 12f) {
            targetX = homeX - (x - homeX);
            targetY = homeY - (y - homeY);
        }
    }

    private void startIdle(float duration) {
        moving = false;
        idleTimer = duration;
        stateTime = 0f;
    }

    public void render(SpriteBatch batch) {
        if (dead && deathTimer >= DEATH_FADE_DURATION) return;

        Animation<TextureRegion> animation = moving
                ? walkAnimations[direction]
                : idleAnimations[direction];

        TextureRegion frame = animation.getKeyFrame(stateTime, true);

        if (dead) {
            float alpha = 1f - deathTimer / DEATH_FADE_DURATION;
            batch.setColor(1f, 1f, 1f, MathUtils.clamp(alpha, 0f, 1f));
        }

        batch.draw(frame, x - drawWidth / 2f,
                y - drawHeight / 2f, drawWidth, drawHeight);

        if (dead) {
            batch.setColor(1f, 1f, 1f, 1f);
        }
    }

    /**
     * Tests the player's current knife swing against this animal's compact
     * hurtbox. Each attack sequence can hit this animal only once.
     *
     * @return true when this swing successfully kills the animal.
     */
    public boolean tryHitByPlayer(Player player) {
        if (player == null || dead || player.isDead()
                || !player.isAttacking() || player.isDashing()
                || player.isJumping()) {
            return false;
        }

        int attackSequence = player.getAttackSequence();
        if (attackSequence == lastHitAttackSequence) return false;

        float directionX = player.getAttackDirectionX();
        float directionY = player.getAttackDirectionY();
        float sideX = -directionY;
        float sideY = directionX;

        float attackCenterX = player.getX()
                + directionX * PLAYER_ATTACK_FORWARD_OFFSET;
        float attackCenterY = player.getY()
                + directionY * PLAYER_ATTACK_FORWARD_OFFSET;

        float dx = x - attackCenterX;
        float dy = y - attackCenterY;

        // A small hurtbox scaled to each animal's actual sprite dimensions.
        float hurtHalfWidth = Math.max(5f, drawWidth * 0.30f);
        float hurtHalfHeight = Math.max(4f, drawHeight * 0.20f);

        float attackRadiusX = PLAYER_ATTACK_HALF_LENGTH * Math.abs(directionX)
                + PLAYER_ATTACK_HALF_WIDTH * Math.abs(sideX);
        float attackRadiusY = PLAYER_ATTACK_HALF_LENGTH * Math.abs(directionY)
                + PLAYER_ATTACK_HALF_WIDTH * Math.abs(sideY);

        if (Math.abs(dx) > hurtHalfWidth + attackRadiusX
                || Math.abs(dy) > hurtHalfHeight + attackRadiusY) {
            return false;
        }

        float forwardDistance = dx * directionX + dy * directionY;
        float hurtRadiusForward = hurtHalfWidth * Math.abs(directionX)
                + hurtHalfHeight * Math.abs(directionY);
        if (Math.abs(forwardDistance)
                > PLAYER_ATTACK_HALF_LENGTH + hurtRadiusForward) {
            return false;
        }

        float sideDistance = dx * sideX + dy * sideY;
        float hurtRadiusSide = hurtHalfWidth * Math.abs(sideX)
                + hurtHalfHeight * Math.abs(sideY);
        if (Math.abs(sideDistance)
                > PLAYER_ATTACK_HALF_WIDTH + hurtRadiusSide) {
            return false;
        }

        lastHitAttackSequence = attackSequence;
        dead = true;
        moving = false;
        deathTimer = 0f;
        stateTime = 0f;
        return true;
    }

    /** Draws this animal's red combat hurtbox while collision debug is enabled. */
    public void debugDrawHurtbox(ShapeRenderer renderer) {
        if (dead) return;
        float halfWidth = Math.max(5f, drawWidth * 0.30f);
        float halfHeight = Math.max(4f, drawHeight * 0.20f);
        renderer.setColor(1f, 0.2f, 0.2f, 1f);
        renderer.rect(x - halfWidth, y - halfHeight,
                halfWidth * 2f, halfHeight * 2f);
    }

    public boolean isDead() {
        return dead;
    }

    public boolean isCorpseExpired() {
        return dead && deathTimer >= DEATH_FADE_DURATION;
    }

    public String getName() {
        return name;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public float getDrawHeight() {
        return drawHeight;
    }

    public void dispose() {
        texture.dispose();
    }
}
