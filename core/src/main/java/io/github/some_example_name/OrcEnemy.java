package io.github.some_example_name;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;

/**
 * Orc variants share the existing enemy movement, collision, health and combat
 * behavior while rendering their own directional sprite sheets.
 *
 * Each sheet uses 64x64 frames and four direction rows:
 * down, up, left, right.
 */
public class OrcEnemy extends Slime {
    private static final int FRAME_WIDTH = 64;
    private static final int FRAME_HEIGHT = 64;

    private static final int IDLE_FRAMES = 4;
    private static final int WALK_FRAMES = 6;
    private static final int RUN_FRAMES = 8;
    private static final int ATTACK_FRAMES = 8;
    private static final int HURT_FRAMES = 6;
    private static final int DEATH_FRAMES = 8;

    private static final float IDLE_DURATION = 0.16f;
    private static final float WALK_DURATION = 0.12f;
    private static final float RUN_DURATION = 0.09f;
    private static final float ATTACK_DURATION = 0.11f;
    private static final float HURT_DURATION = 0.10f;
    private static final float DEATH_DURATION = 0.13f;

    private final int variant;
    private boolean warlordBuffed;
    private final Texture[] sheets = new Texture[6];
    private Texture whiteHurtTexture;
    private TextureRegion[][] whiteHurtFrames;
    private final Animation<TextureRegion>[][] animations = new Animation[6][4];

    private float animationTime;
    private float hurtTime;
    private float deathTime;
    private float previousX;
    private float previousY;
    private int directionRow;
    private int animationState;
    private int previousAnimationState = -1;
    private boolean wasDead;

    // Animation indices: idle, walk, run, attack, hurt, death.
    public OrcEnemy(int variant) {
        super();

        if (variant < 1 || variant > 3) {
            throw new IllegalArgumentException("Orc variant must be 1, 2, or 3.");
        }

        this.variant = variant;
        if (variant == 1) {
            configureStats(250, 25, 34f, 22f, 1.8f);
        } else if (variant == 2) {
            configureStats(110, 12, 88f, 14f, 0.55f);
        } else {
            configureStats(190, 16, 52f, 18f, 1.25f);
        }

        String folder = "Enemies/Orc" + variant + "/";
        String prefix = "orc" + variant + "_";
        String[] names = {
                "idle", "walk", "run", "attack", "hurt", "death"
        };
        int[] columns = {
                IDLE_FRAMES, WALK_FRAMES, RUN_FRAMES,
                ATTACK_FRAMES, HURT_FRAMES, DEATH_FRAMES
        };
        float[] durations = {
                IDLE_DURATION, WALK_DURATION, RUN_DURATION,
                ATTACK_DURATION, HURT_DURATION, DEATH_DURATION
        };

        for (int i = 0; i < names.length; i++) {
            sheets[i] = new Texture(Gdx.files.internal(
                    folder + prefix + names[i] + "_with_shadow.png"));
            sheets[i].setFilter(Texture.TextureFilter.Nearest,
                    Texture.TextureFilter.Nearest);

            TextureRegion[][] split = TextureRegion.split(
                    sheets[i], FRAME_WIDTH, FRAME_HEIGHT);
            if (split.length != 4) {
                throw new IllegalArgumentException(
                        "Invalid Orc" + variant + " " + names[i]
                                + " sheet: expected 4 rows, found " + split.length);
            }

            for (int row = 0; row < 4; row++) {
                if (split[row].length != columns[i]) {
                    throw new IllegalArgumentException(
                            "Invalid Orc" + variant + " " + names[i]
                                    + " row " + (row + 1) + ": expected "
                                    + columns[i] + " frames, found "
                                    + split[row].length);
                }
                animations[i][row] = new Animation<>(durations[i], split[row]);
                animations[i][row].setPlayMode(i == 0 || i == 1 || i == 2
                        ? Animation.PlayMode.LOOP : Animation.PlayMode.NORMAL);
            }
        }

        String hurtPath = folder + prefix + "hurt_with_shadow.png";
        whiteHurtTexture = HitFlash.createWhiteAlphaTexture(hurtPath);
        whiteHurtFrames = TextureRegion.split(
                whiteHurtTexture, FRAME_WIDTH, FRAME_HEIGHT);
    }

    public int getVariant() {
        return variant;
    }

    public int getContactDamage() {
        if (variant == 1) return 22;
        if (variant == 2) return 8;
        return 14;
    }

    public boolean isWarlord() {
        return variant == 3;
    }

    public void setWarlordBuffed(boolean buffed) {
        if (variant == 3 || warlordBuffed == buffed) return;
        warlordBuffed = buffed;
        float baseSpeed = variant == 1 ? 34f : 88f;
        float baseCooldown = variant == 1 ? 1.8f : 0.55f;
        chaseSpeed = buffed ? baseSpeed * 1.25f : baseSpeed;
        attackCooldown = buffed ? baseCooldown * 0.8f : baseCooldown;
    }

    @Override
    public void setPosition(float x, float y) {
        super.setPosition(x, y);
        previousX = x;
        previousY = y;
    }

    @Override
    public void update(float delta, Player player) {
        super.update(delta, player);

        if (delta <= 0f) return;
        animationTime += Math.min(delta, 0.05f);

        float dx = player.getX() - getX();
        float dy = player.getY() - getY();
        float movedX = getX() - previousX;
        float movedY = getY() - previousY;
        boolean moving = movedX * movedX + movedY * movedY > 0.01f;

        // Chasing enemies face the player. Roaming enemies face their
        // movement direction. Idle, attacking, and dead enemies keep
        // their last facing direction.
        if (!isDead() && !isAttacking()) {
            if (isChasing()) {
                updateDirection(dx, dy);
            } else if (moving) {
                updateDirection(movedX, movedY);
            }
        }

        if (isDead()) {
            if (!wasDead) {
                deathTime = 0f;
                wasDead = true;
            } else {
                deathTime += Math.min(delta, 0.05f);
            }
            animationState = 5;
        } else if (hurtTime > 0f) {
            hurtTime += Math.min(delta, 0.05f);
            animationState = 4;
            if (hurtTime >= HURT_DURATION * HURT_FRAMES) {
                hurtTime = 0f;
                animationTime = 0f;
            }
        } else if (isAttacking()) {
            animationState = 3;
        } else {
            if (moving) {
                float distanceToPlayer = (float) Math.sqrt(dx * dx + dy * dy);
                animationState = distanceToPlayer <= 200f ? 2 : 1;
            } else {
                animationState = 0;
            }
        }

        if (animationState != previousAnimationState) {
            animationTime = 0f;
            previousAnimationState = animationState;
        }

        previousX = getX();
        previousY = getY();
    }

    private void updateDirection(float dx, float dy) {
        if (Math.abs(dx) > Math.abs(dy)) {
            directionRow = dx < 0f ? 2 : 3;
        } else if (Math.abs(dy) > 0.0001f) {
            directionRow = dy < 0f ? 0 : 1;
        }
    }

    @Override
    public boolean consumeHurtEvent() {
        boolean hurt = super.consumeHurtEvent();
        if (hurt && !isDead()) {
            hurtTime = 0.0001f;
            animationTime = 0f;
            animationState = 4;
            previousAnimationState = 4;
        }
        return hurt;
    }

    @Override
    public void render(SpriteBatch batch) {
        int state = animationState;
        float time = animationTime;

        if (state == 4) time = Math.max(0f, hurtTime);
        if (state == 5) time = Math.max(0f, deathTime);

        TextureRegion frame = animations[state][directionRow].getKeyFrame(
                time, state != 3 && state != 4 && state != 5);
        if (getHitFlashTime() > 0f && whiteHurtFrames != null
                && directionRow < whiteHurtFrames.length
                && whiteHurtFrames[directionRow].length > 0) {
            frame = whiteHurtFrames[directionRow][0];
        } else if (state == 4 && time < 0.075f
                && whiteHurtFrames != null
                && directionRow < whiteHurtFrames.length
                && whiteHurtFrames[directionRow].length > 0) {
            frame = whiteHurtFrames[directionRow][0];
        }

        float alpha = 1f;
        if (state == 5) {
            float deathLength = DEATH_DURATION * DEATH_FRAMES;
            float fadeStart = deathLength + 1f;
            if (time > fadeStart) {
                alpha = Math.max(0f, 1f - (time - fadeStart) / 2f);
            }
        }
        if (alpha <= 0f) return;

        if (warlordBuffed) {
            batch.setColor(1f, 0.82f, 0.35f, alpha);
        } else {
            batch.setColor(1f, 1f, 1f, alpha);
        }
        batch.draw(frame,
                getX() - FRAME_WIDTH / 2f,
                getY() - FRAME_HEIGHT / 2f + getElevationJumpVisualOffsetY(),
                FRAME_WIDTH,
                FRAME_HEIGHT);
        batch.setColor(1f, 1f, 1f, 1f);
        if (!isDead() && hasTakenDamage()) renderHealthBar(batch);
    }

    @Override
    public boolean isCorpseExpired() {
        if (!isDead()) return false;
        return deathTime >= DEATH_DURATION * DEATH_FRAMES + 3f;
    }

    @Override
    public void dispose() {
        if (whiteHurtTexture != null) whiteHurtTexture.dispose();
        for (Texture sheet : sheets) {
            if (sheet != null) sheet.dispose();
        }
        super.dispose();
    }
}
