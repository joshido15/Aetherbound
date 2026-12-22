package io.github.some_example_name;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;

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

    private static final int DOWN = 0;
    private static final int UP = 1;
    private static final int LEFT = 2;
    private static final int RIGHT = 3;

    private final String name;
    private final Texture texture;
    private final Texture whiteTexture;
    private final Texture healthBarPixel;
    private final TextureRegion[][] whiteFrames;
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
    private static final int MAX_HEALTH = 90;
    private int health = MAX_HEALTH;
    private boolean healthBarVisible;
    private int lastAttackSequence = -1;
    private float hitFlashTime;
    private float deathTime;
    private boolean dead;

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

        Pixmap healthPixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        healthPixel.setColor(1f, 1f, 1f, 1f);
        healthPixel.fill();
        healthBarPixel = new Texture(healthPixel);
        healthPixel.dispose();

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
        whiteTexture = HitFlash.createWhiteAlphaTexture(spritePath);
        whiteFrames = TextureRegion.split(
                whiteTexture, sourceFrameWidth, sourceFrameHeight);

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
        hitFlashTime = Math.max(0f, hitFlashTime - delta);
        if (dead) {
            deathTime += delta;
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

        // Clamp each step to the remaining distance on the chosen axis.
        // Without this, a frame can overshoot a short target and make the
        // animal repeatedly reverse direction near its destination.
        float stepDistance = moveSpeed * delta;
        float nextX = x + moveX * Math.min(stepDistance, Math.abs(dx));
        float nextY = y + moveY * Math.min(stepDistance, Math.abs(dy));

        // Check short movement increments so an animal cannot step through
        // a narrow wall when a frame has a long delta time.
        float movedDistance = Math.abs(nextX - x) + Math.abs(nextY - y);
        int steps = Math.max(1,
                MathUtils.ceil(movedDistance / COLLISION_STEP_DISTANCE));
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
        Animation<TextureRegion> animation = moving
                ? walkAnimations[direction]
                : idleAnimations[direction];

        TextureRegion frame = animation.getKeyFrame(stateTime, true);
        if (hitFlashTime > 0f) {
            int row = moving ? direction : direction + 4;
            frame = whiteFrames[row][0];
        }
        float alpha = dead ? Math.max(0f, 1f - deathTime / 0.8f) : 1f;
        if (alpha <= 0f) return;
        batch.setColor(1f, 1f, 1f, alpha);
        batch.draw(frame, x - drawWidth / 2f,
                y - drawHeight / 2f, drawWidth, drawHeight);
        batch.setColor(1f, 1f, 1f, 1f);
        if (healthBarVisible && !dead) renderHealthBar(batch);
    }

    private void renderHealthBar(SpriteBatch batch) {
        float width = 18f;
        float height = 2f;
        float xPos = x - width * 0.5f;
        float yPos = y + drawHeight * 0.5f + 2f;
        float ratio = health / (float) MAX_HEALTH;
        batch.setColor(0.05f, 0.05f, 0.05f, 1f);
        batch.draw(healthBarPixel, xPos - 0.2f, yPos - 0.2f, width + 0.4f, height + 0.4f);
        batch.setColor(0.65f, 0.12f, 0.12f, 1f);
        batch.draw(healthBarPixel, xPos, yPos, width, height);
        batch.setColor(0.2f, 0.85f, 0.25f, 1f);
        batch.draw(healthBarPixel, xPos, yPos, width * ratio, height);
        batch.setColor(1f, 1f, 1f, 1f);
    }

    /** Registers one melee hit per player swing. */
    public boolean receivePlayerAttack(Player player) {
        if (dead || player == null || !player.isAttacking()) return false;
        int sequence = player.getAttackSequence();
        if (sequence == lastAttackSequence) return false;
        float dx = x - player.getX();
        float dy = y - player.getY();
        if (dx * dx + dy * dy > 43f * 43f) return false;
        float forward = dx * player.getAttackDirectionX()
                + dy * player.getAttackDirectionY();
        if (forward < -5f) return false;
        lastAttackSequence = sequence;
        receiveDamage(45);
        return true;
    }

    public boolean receiveFireboltHit(float fireX, float fireY) {
        if (dead) return false;
        float dx = x - fireX;
        float dy = y - fireY;
        if (dx * dx + dy * dy > 20f * 20f) return false;
        receiveDamage(40);
        return true;
    }

    public boolean receiveFireUltimateHit(float centerX, float centerY,
                                          float radius, int damage) {
        if (dead) return false;
        float dx = x - centerX;
        float dy = y - centerY;
        if (dx * dx + dy * dy > radius * radius) return false;
        receiveDamage(damage);
        return true;
    }

    private void receiveDamage(int amount) {
        if (dead) return;
        health = Math.max(0, health - amount);
        healthBarVisible = true;
        hitFlashTime = 0.12f;
        moving = false;
        stateTime = 0f;
        if (health <= 0) {
            dead = true;
            deathTime = 0f;
        }
    }

    public boolean isDead() {
        return dead;
    }

    public boolean isCorpseExpired() {
        return dead && deathTime >= 0.8f;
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
        whiteTexture.dispose();
        healthBarPixel.dispose();
    }
}
