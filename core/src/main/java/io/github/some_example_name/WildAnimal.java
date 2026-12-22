package io.github.some_example_name;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;

import java.util.HashMap;
import java.util.Map;

/**
 * Animated wildlife that roams around forest trees. Deer, foxes, hares and
 * black grouse flee after being hit. Boars are defensive and fight back.
 *
 * Every source sheet is made from 32x32 frames with four direction rows:
 * down, up, left, right. The column count is read from each individual sheet.
 */
public class WildAnimal {

    public enum Species {
        BLACK_GROUSE, BOAR, DEER, FOX, HARE
    }

    private static final int FRAME_SIZE = 32;
    private static final int DOWN = 0;
    private static final int UP = 1;
    private static final int LEFT = 2;
    private static final int RIGHT = 3;

    private static final int IDLE = 0;
    private static final int WALK = 1;
    private static final int RUN = 2;
    private static final int ATTACK = 3;
    private static final int HURT = 4;
    private static final int DEATH = 5;
    private static final int FLIGHT = 6;

    // Sprite sheets are shared by every animal using the same asset path.
    // Each animal holds one reference per unique path and releases it on disposal.
    private static final Map<String, SharedSheet> SHARED_SHEETS = new HashMap<>();

    private static class SharedSheet {
        final Texture texture;
        final TextureRegion[][] frames;
        int references;

        SharedSheet(Texture texture) {
            this.texture = texture;
            this.frames = TextureRegion.split(texture, FRAME_SIZE, FRAME_SIZE);
            this.references = 1;
        }
    }

    private final Species species;
    private final Texture[] sheets = new Texture[7];
    private Texture whiteHurtTexture;
    private TextureRegion[][] whiteHurtFrames;
    private final Map<String, SharedSheet> acquiredSheets = new HashMap<>();
    private final Animation<TextureRegion>[][] animations =
            new Animation[7][4];
    private final MapCollision mapCollision;

    private float x;
    private float y;
    private float homeX;
    private float homeY;
    private float targetX;
    private float targetY;
    private float animationTime;
    private float hurtTime;
    private float hitFlashTime;
    private float deathTime;
    private float fleeTime;
    private float attackCooldown;
    private float attackTime;
    private float moveSpeed;
    private int direction = DOWN;
    private int animationState = IDLE;
    private int previousAnimationState = -1;
    private int health;
    private int maxHealth;
    private boolean healthBarVisible;
    private final Texture healthBarPixel;
    private int lastPlayerAttackSequence = -1;
    private boolean moving;
    private boolean dead;
    private boolean attackHitApplied;

    public WildAnimal(Species species, float x, float y,
                      MapCollision mapCollision) {
        this.species = species;
        this.x = x;
        this.y = y;
        this.homeX = x;
        this.homeY = y;
        this.mapCollision = mapCollision;

        if (species == Species.BOAR) {
            maxHealth = 150;
            health = maxHealth;
            moveSpeed = 30f;
        } else if (species == Species.DEER) {
            maxHealth = 75;
            health = maxHealth;
            moveSpeed = 35f;
        } else if (species == Species.FOX) {
            maxHealth = 65;
            health = maxHealth;
            moveSpeed = 39f;
        } else if (species == Species.HARE) {
            maxHealth = 45;
            health = maxHealth;
            moveSpeed = 44f;
        } else {
            maxHealth = 55;
            health = maxHealth;
            moveSpeed = 36f;
        }

        Pixmap healthPixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        healthPixel.setColor(1f, 1f, 1f, 1f);
        healthPixel.fill();
        healthBarPixel = new Texture(healthPixel);
        healthPixel.dispose();

        // Animation textures are loaded lazily when this animal approaches the camera.
        chooseWanderTarget();
    }

    private boolean animationsLoaded;

    private void ensureAnimationsLoaded() {
        if (animationsLoaded) return;
        loadSpeciesAnimations();
        animationsLoaded = true;
    }

    private void loadSpeciesAnimations() {
        String folder;
        String prefix;
        String idle;
        String walk;
        String run;
        String attack = null;
        String hurt;
        String death;
        String special = null;
        String specialName = null;

        switch (species) {
            case BLACK_GROUSE:
                folder = "Animals/Wild Animals/Black_grouse/";
                prefix = "Black_grouse_";
                idle = "Idle";
                walk = "Walk";
                run = "Walk";
                hurt = "Hurt";
                death = "Death";
                special = "Flight";
                specialName = "flight";
                break;
            case BOAR:
                folder = "Animals/Wild Animals/Boar/";
                prefix = "Boar_";
                idle = "Idle";
                walk = "Walk";
                run = "Run";
                attack = "Attack";
                hurt = "Hurt";
                death = "Death";
                break;
            case DEER:
                folder = "Animals/Wild Animals/Deer/";
                prefix = "Deer_";
                idle = "Idle";
                walk = "Walk";
                run = "Run";
                hurt = "Hurt";
                death = "Death";
                break;
            case FOX:
                folder = "Animals/Wild Animals/Fox/";
                prefix = "Fox_";
                idle = "Idle";
                walk = "walk";
                run = "Run";
                hurt = "Hurt";
                death = "Death";
                break;
            case HARE:
            default:
                folder = "Animals/Wild Animals/Hare/";
                prefix = "Hare_";
                idle = "Idle";
                walk = "Walk";
                run = "Run";
                hurt = "Hurt";
                death = "Death";
                break;
        }

        loadSheet(IDLE, folder + prefix + idle + "_with_shadow.png", 0.18f, true);
        loadSheet(WALK, folder + prefix + walk + "_with_shadow.png", 0.13f, true);
        loadSheet(RUN, folder + prefix + run + "_with_shadow.png", 0.09f, true);
        String hurtPath = folder + prefix + hurt + "_with_shadow.png";
        loadSheet(HURT, hurtPath, 0.10f, false);
        whiteHurtTexture = HitFlash.createWhiteAlphaTexture(hurtPath);
        whiteHurtFrames = TextureRegion.split(
                whiteHurtTexture, FRAME_SIZE, FRAME_SIZE);
        loadSheet(DEATH, folder + prefix + death + "_with_shadow.png", 0.12f, false);

        if (attack != null) {
            loadSheet(ATTACK, folder + prefix + attack + "_with_shadow.png",
                    0.11f, false);
        }
        if (special != null) {
            loadSheet(FLIGHT, folder + prefix + special + "_with_shadow.png",
                    0.085f, true);
        }
    }

    private void loadSheet(int state, String path, float frameDuration,
                           boolean looping) {
        SharedSheet shared = acquiredSheets.get(path);
        if (shared == null) {
            shared = SHARED_SHEETS.get(path);
            if (shared == null) {
                Texture texture = new Texture(Gdx.files.internal(path));
                texture.setFilter(Texture.TextureFilter.Nearest,
                        Texture.TextureFilter.Nearest);

                if (texture.getHeight() % FRAME_SIZE != 0
                        || texture.getWidth() % FRAME_SIZE != 0
                        || texture.getHeight() / FRAME_SIZE != 4) {
                    texture.dispose();
                    throw new IllegalArgumentException(
                            "Invalid wild animal sheet " + path + ": expected 32x32 "
                            + "frames and exactly 4 rows.");
                }

                shared = new SharedSheet(texture);
                SHARED_SHEETS.put(path, shared);
            } else {
                shared.references++;
            }
            acquiredSheets.put(path, shared);
        }

        sheets[state] = shared.texture;
        for (int row = 0; row < 4; row++) {
            animations[state][row] = new Animation<>(
                    frameDuration, shared.frames[row]);
            animations[state][row].setPlayMode(looping
                    ? Animation.PlayMode.LOOP : Animation.PlayMode.NORMAL);
        }
    }

    public void update(float delta, Player player) {
        if (delta <= 0f) return;
        ensureAnimationsLoaded();

        float safeDelta = Math.min(delta, 0.05f);
        hitFlashTime = Math.max(0f, hitFlashTime - safeDelta);
        animationTime += safeDelta;
        if (attackCooldown > 0f) attackCooldown -= delta;

        if (dead) {
            deathTime += safeDelta;
            animationState = DEATH;
            return;
        }

        if (hurtTime > 0f) {
            hurtTime -= delta;
            animationState = HURT;
            if (hurtTime <= 0f) {
                hurtTime = 0f;
                animationTime = 0f;
            }
            return;
        }

        if (species == Species.BOAR) {
            updateBoar(delta, player);
        } else if (fleeTime > 0f) {
            updateFlee(delta, player);
        } else {
            updateWander(delta);
        }

        if (animationState != previousAnimationState) {
            animationTime = 0f;
            previousAnimationState = animationState;
        }
    }

    private void updateWander(float delta) {
        float dx = targetX - x;
        float dy = targetY - y;
        if (dx * dx + dy * dy < 8f * 8f) {
            chooseWanderTarget();
            animationState = IDLE;
            return;
        }

        moveToward(targetX, targetY, moveSpeed, delta);
        animationState = moving ? WALK : IDLE;
    }

    private void updateFlee(float delta, Player player) {
        fleeTime = Math.max(0f, fleeTime - delta);
        float awayX = x - player.getX();
        float awayY = y - player.getY();
        float length = (float) Math.sqrt(awayX * awayX + awayY * awayY);

        if (length < 0.001f) {
            awayX = MathUtils.random(-1f, 1f);
            awayY = MathUtils.random(-1f, 1f);
            length = (float) Math.sqrt(awayX * awayX + awayY * awayY);
        }

        float fleeDistance = species == Species.BLACK_GROUSE ? 230f : 190f;
        float destinationX = x + awayX / length * fleeDistance;
        float destinationY = y + awayY / length * fleeDistance;
        moveToward(destinationX, destinationY,
                moveSpeed * (species == Species.BLACK_GROUSE ? 2.15f : 2.0f),
                delta);

        if (length > 190f && fleeTime < 2.5f) {
            fleeTime = 0f;
            homeX = x;
            homeY = y;
            chooseWanderTarget();
        }

        animationState = species == Species.BLACK_GROUSE ? FLIGHT : RUN;
    }

    private void updateBoar(float delta, Player player) {
        float dx = player.getX() - x;
        float dy = player.getY() - y;
        float distanceSquared = dx * dx + dy * dy;

        if (attackTime > 0f) {
            attackTime += delta;
            animationState = ATTACK;
            if (!attackHitApplied && attackTime >= 0.32f) {
                attackHitApplied = true;
                if (distanceSquared <= 42f * 42f && !player.isDead()) {
                    player.takeDamage(16f);
                }
            }
            if (attackTime >= 0.82f) {
                attackTime = 0f;
                attackCooldown = 1.1f;
                animationTime = 0f;
            }
            return;
        }

        if (distanceSquared <= 155f * 155f) {
            if (distanceSquared <= 29f * 29f && attackCooldown <= 0f) {
                attackTime = 0.0001f;
                attackHitApplied = false;
                animationState = ATTACK;
                return;
            }

            moveToward(player.getX(), player.getY(), 48f, delta);
            animationState = moving ? RUN : IDLE;
        } else {
            updateWander(delta);
        }
    }

    private void chooseWanderTarget() {
        float angle = MathUtils.random(0f, MathUtils.PI2);
        float radius = MathUtils.random(35f, 115f);
        targetX = homeX + MathUtils.cos(angle) * radius;
        targetY = homeY + MathUtils.sin(angle) * radius;
    }

    private void moveToward(float targetX, float targetY,
                            float speed, float delta) {
        float dx = targetX - x;
        float dy = targetY - y;
        float distance = (float) Math.sqrt(dx * dx + dy * dy);
        if (distance < 0.001f) {
            moving = false;
            return;
        }

        if (Math.abs(dx) > Math.abs(dy)) {
            direction = dx < 0f ? LEFT : RIGHT;
        } else {
            direction = dy < 0f ? DOWN : UP;
        }

        float step = Math.min(distance, speed * delta);
        float nextX = x + dx / distance * step;
        float nextY = y + dy / distance * step;

        if (canMove(nextX, nextY)) {
            x = nextX;
            y = nextY;
            moving = true;
        } else if (canMove(nextX, y)) {
            x = nextX;
            moving = true;
        } else if (canMove(x, nextY)) {
            y = nextY;
            moving = true;
        } else {
            moving = false;
            chooseWanderTarget();
        }
    }

    private boolean canMove(float targetX, float targetY) {
        return mapCollision == null
                || mapCollision.canMoveSlimeTo(targetX, targetY);
    }

    /** Returns true when this animal was hit by the current player melee swing. */
    public boolean receivePlayerAttack(Player player) {
        if (dead || !player.isAttacking()) return false;
        int sequence = player.getAttackSequence();
        if (sequence == lastPlayerAttackSequence) return false;

        float dx = x - player.getX();
        float dy = y - player.getY();
        float distanceSquared = dx * dx + dy * dy;
        if (distanceSquared > 43f * 43f) return false;

        float forward = dx * player.getAttackDirectionX()
                + dy * player.getAttackDirectionY();
        if (forward < -5f) return false;

        lastPlayerAttackSequence = sequence;
        receiveDamage(species == Species.BOAR ? 38 : 45, player);
        return true;
    }

    public boolean receiveFireboltHit(Player player, float fireboltX,
                                      float fireboltY) {
        if (dead) return false;
        float dx = x - fireboltX;
        float dy = y - fireboltY;
        if (dx * dx + dy * dy > 20f * 20f) return false;
        receiveDamage(40, player);
        return true;
    }

    public boolean receiveFireUltimateHit(Player player, float centerX,
                                          float centerY, float radius,
                                          int damage) {
        if (dead) return false;
        float dx = x - centerX;
        float dy = y - centerY;
        if (dx * dx + dy * dy > radius * radius) return false;
        receiveDamage(damage, player);
        return true;
    }

    private void receiveDamage(int amount, Player player) {
        if (dead) return;
        hitFlashTime = 0.12f;
        direction = directionToward(player.getX() - x, player.getY() - y);
        health = Math.max(0, health - amount);
        healthBarVisible = true;
        if (health <= 0) {
            dead = true;
            fleeTime = 0f;
            attackTime = 0f;
            deathTime = 0f;
            animationTime = 0f;
            animationState = DEATH;
            return;
        }

        hurtTime = 0.30f;
        animationTime = 0f;

        if (species == Species.BOAR) {
            attackCooldown = 0f;
        } else {
            fleeTime = 4.5f;
            animationState = species == Species.BLACK_GROUSE ? FLIGHT : RUN;
        }
    }

    private int directionToward(float dx, float dy) {
        if (Math.abs(dx) > Math.abs(dy)) return dx < 0f ? LEFT : RIGHT;
        return dy < 0f ? DOWN : UP;
    }

    public void render(SpriteBatch batch) {
        ensureAnimationsLoaded();
        int state = animationState;
        if (state == ATTACK && animations[ATTACK][direction] == null) {
            state = WALK;
        }
        if (state == FLIGHT && animations[FLIGHT][direction] == null) {
            state = RUN;
        }

        Animation<TextureRegion> animation = animations[state][direction];
        if (animation == null) {
            animation = animations[IDLE][direction];
        }

        float time = state == DEATH ? deathTime
                : state == HURT ? 0.30f - hurtTime : animationTime;
        TextureRegion frame = animation.getKeyFrame(time,
                state != ATTACK && state != HURT && state != DEATH);
        if (hitFlashTime > 0f && whiteHurtFrames != null
                && direction < whiteHurtFrames.length
                && whiteHurtFrames[direction].length > 0) {
            frame = whiteHurtFrames[direction][0];
        } else if (state == HURT && time < 0.075f
                && whiteHurtFrames != null
                && direction < whiteHurtFrames.length
                && whiteHurtFrames[direction].length > 0) {
            frame = whiteHurtFrames[direction][0];
        }

        float alpha = 1f;
        if (dead) {
            float deathLength = animation.getAnimationDuration();
            if (deathTime > deathLength + 0.8f) {
                alpha = Math.max(0f, 1f
                        - (deathTime - deathLength - 0.8f) / 1.5f);
            }
        }
        if (alpha <= 0f) return;

        batch.setColor(1f, 1f, 1f, alpha);
        batch.draw(frame, x - FRAME_SIZE / 2f, y - FRAME_SIZE / 2f,
                FRAME_SIZE, FRAME_SIZE);
        batch.setColor(1f, 1f, 1f, 1f);
        if (healthBarVisible && !dead) renderHealthBar(batch);
    }

    private void renderHealthBar(SpriteBatch batch) {
        float width = 18f;
        float height = 2f;
        float barX = x - width * 0.5f;
        float barY = y + FRAME_SIZE * 0.5f + 2f;
        float ratio = health / (float) maxHealth;
        batch.setColor(0.05f, 0.05f, 0.05f, 1f);
        batch.draw(healthBarPixel, barX - 0.2f, barY - 0.2f, width + 0.4f, height + 0.4f);
        batch.setColor(0.65f, 0.12f, 0.12f, 1f);
        batch.draw(healthBarPixel, barX, barY, width, height);
        batch.setColor(0.2f, 0.85f, 0.25f, 1f);
        batch.draw(healthBarPixel, barX, barY, width * ratio, height);
        batch.setColor(1f, 1f, 1f, 1f);
    }

    public boolean isDead() {
        return dead;
    }

    public boolean isCorpseExpired() {
        return dead && deathTime >= 4f;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public float getDrawHeight() {
        return FRAME_SIZE;
    }

    public Species getSpecies() {
        return species;
    }

    public void dispose() {
        healthBarPixel.dispose();
        if (whiteHurtTexture != null) whiteHurtTexture.dispose();
        for (Map.Entry<String, SharedSheet> entry : acquiredSheets.entrySet()) {
            SharedSheet shared = entry.getValue();
            shared.references--;
            if (shared.references <= 0) {
                SHARED_SHEETS.remove(entry.getKey());
                shared.texture.dispose();
            }
        }
        acquiredSheets.clear();
    }
}
