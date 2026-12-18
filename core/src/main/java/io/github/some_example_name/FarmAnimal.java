package io.github.some_example_name;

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
 * Every cell is 64x64 and each row contains six frames.
 */
public class FarmAnimal {

    private static final int FRAME_WIDTH = 64;
    private static final int FRAME_HEIGHT = 64;
    private static final int FRAME_COLUMNS = 6;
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
    private final Animation<TextureRegion>[] walkAnimations;
    private final Animation<TextureRegion>[] idleAnimations;
    private final MapCollision mapCollision;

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
        if (sheetWidth % FRAME_WIDTH != 0
                || sheetHeight % FRAME_HEIGHT != 0) {
            texture.dispose();
            throw new IllegalArgumentException(
                    "Invalid animal sprite dimensions for " + name
                    + ". Expected multiples of 64x64, got "
                    + sheetWidth + "x" + sheetHeight);
        }

        TextureRegion[][] frames = TextureRegion.split(
                texture, FRAME_WIDTH, FRAME_HEIGHT);

        if (frames.length < 8 || frames[0].length < FRAME_COLUMNS) {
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
        Animation<TextureRegion> animation = moving
                ? walkAnimations[direction]
                : idleAnimations[direction];

        TextureRegion frame = animation.getKeyFrame(stateTime, true);
        batch.draw(frame, x - FRAME_WIDTH / 2f,
                y - FRAME_HEIGHT / 2f, FRAME_WIDTH, FRAME_HEIGHT);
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

    public void dispose() {
        texture.dispose();
    }
}
