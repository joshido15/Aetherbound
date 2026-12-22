
package io.github.some_example_name;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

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
    private static final float MANA_REGEN_RATE = 8f;
    private static final float FIREBOLT_MANA_COST = 10f;
    private static final float FIRE_ULTIMATE_MANA_COST = 40f;
    private static final float MAX_STAMINA = 100f;
    private static final float DASH_STAMINA_COST = 25f;
    private static final float STAMINA_REGEN_RATE = 20f;

    private static final float JUMP_FRAME_DURATION = 0.09f;
    private static final float JUMP_DUST_DURATION = 0.35f;
    private static final float JUMP_DUST_FRAME_DURATION = 0.07f;

    private static final float ATTACK_FRAME_DURATION = 0.07f;
    private static final float ATTACK_LUNGE_DISTANCE = 20f;
    private static final float FIREBOLT_FRAME_DURATION = 0.08f;
    private static final float FIREBOLT_SPEED = 260f;
    private static final float FIREBOLT_RANGE = 220f;
    private static final float FIREBOLT_FADE_DURATION = 0.45f;
    private static final float FIRE_ULTIMATE_FRAME_DURATION = 0.08f;
    private static final float FIRE_ULTIMATE_OFFSET = 100f;
    private static final float FIRE_ULTIMATE_SIZE = 96f;
    private static final float FIRE_ULTIMATE_DAMAGE_RADIUS = 54f;
    private static final int FIRE_ULTIMATE_DAMAGE = 100;
    private static final float FIRE_ULTIMATE_PRE_DELAY = 1.0f;
    private static final float FIRE_ULTIMATE_POST_DELAY = 0.3f;
    private static final float FIRE_ULTIMATE_SUSTAIN_DURATION = 2.4f;
    private static final float FIRE_ULTIMATE_DAMAGE_INTERVAL = 0.5f;

    private static final float DASH_DUST_DURATION = 0.35f;
    private static final float DASH_DUST_FRAME_DURATION = 0.07f;

    // World-space spawn position selected with the F4 coordinate inspector.
    public static final float SPAWN_X = 2013.6f;
    public static final float SPAWN_Y = -3414.0f;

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
    private Animation<TextureRegion> fireboltFlightAnimation;
    private Animation<TextureRegion> fireboltImpactAnimation;
    private Animation<TextureRegion> fireUltimateStartAnimation;
    private Animation<TextureRegion> fireUltimateBombAnimation;
    private Animation<TextureRegion> fireUltimateSustainAnimation;
    private Animation<TextureRegion> fireUltimateFadeAnimation;

    private final Map<String, Texture> loadedTextures = new HashMap<>();

    private Texture normalShadow;
    private TextureRegion minimapArrowFrame;

    private MapCollision mapCollision;

    private float x;
    private float y;
    private int direction = DOWN;

    private boolean moving;
    private boolean jumping;
    private static final float APEX_COLLISION_CLEAR_RADIUS = 16f;
    private final Set<Object> temporarilyDisabledElevationShapes =
            Collections.newSetFromMap(new IdentityHashMap<>());
    private boolean elevationCrossingUnlocked;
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

    // Small recoil applied only when a knife attack successfully hits an enemy.
    private static final float MELEE_RECOIL_SPEED = 180f;
    private static final float MELEE_RECOIL_DURATION = 0.20f;
    private float meleeRecoilTimer;
    private float meleeRecoilX;
    private float meleeRecoilY;

    // One active firebolt at a time; the last seven sheet frames are its impact.
    private boolean fireboltActive;
    private boolean fireboltImpacting;
    private boolean fireboltFading;
    private float fireboltFadeElapsed;
    private float fireboltElapsed;
    private float fireboltTravelled;
    private float fireboltX;
    private float fireboltY;
    private float fireboltDirectionX;
    private float fireboltDirectionY;
    private float fireboltAngle;
    private float fireboltTargetX;
    private float fireboltTargetY;
    private boolean hasFireboltTarget;
    // 0 = inactive, 1 = opening burst, 2 = bomb appearance, 3 = sustained blast, 4 = fading fire.
    private int fireUltimatePhase;
    private float fireUltimateElapsed;
    private float fireUltimateSustainElapsed;
    private float fireUltimateDamageTimer;
    private float fireUltimateX;
    private float fireUltimateY;
    private float fireUltimateAngle;
    private float fireUltimateDirectionX;
    private float fireUltimateDirectionY;
    private boolean fireUltimateDamageEvent;
    private boolean fireUltimateInitialSoundEvent;
    private boolean fireUltimateDurationSoundEvent;
    private boolean fireUltimateStopSoundEvent;
    private boolean ultimateTargeting;
    private boolean suppressNextMouseAttack;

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
        x = SPAWN_X;
        y = SPAWN_Y;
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

        // The 11-frame sheet uses four frames for flight and seven for impact.
        TextureRegion[][] fireboltFrames = TextureRegion.split(
                loadTexture("effects/Fire Effect 1/Firebolt SpriteSheet.png"),
                48,
                48);
        fireboltFlightAnimation = new Animation<>(FIREBOLT_FRAME_DURATION,
                fireboltFrames[0][0], fireboltFrames[0][1],
                fireboltFrames[0][2], fireboltFrames[0][3],
                fireboltFrames[0][4]);
        // The impact animation begins on the sixth 48x48 cell of the sheet.
        fireboltImpactAnimation = new Animation<>(FIREBOLT_FRAME_DURATION,
                fireboltFrames[0][5], fireboltFrames[0][6], fireboltFrames[0][7],
                fireboltFrames[0][8], fireboltFrames[0][9], fireboltFrames[0][10]);
        fireboltFlightAnimation.setPlayMode(Animation.PlayMode.LOOP);
        fireboltImpactAnimation.setPlayMode(Animation.PlayMode.NORMAL);

        // Fire Effect 2: 6-frame opening, 2-frame bomb reveal, 4-frame loop, 6-frame fade.
        TextureRegion[][] fireUltimateFrames = TextureRegion.split(
                loadTexture("effects/Fire Effect 2/Explosion 2 SpriteSheet.png"),
                48,
                48);
        fireUltimateStartAnimation = new Animation<>(FIRE_ULTIMATE_FRAME_DURATION,
                fireUltimateFrames[0][0], fireUltimateFrames[0][1],
                fireUltimateFrames[0][2], fireUltimateFrames[0][3],
                fireUltimateFrames[0][4], fireUltimateFrames[0][5]);
        fireUltimateBombAnimation = new Animation<>(FIRE_ULTIMATE_FRAME_DURATION,
                fireUltimateFrames[0][6], fireUltimateFrames[0][7]);
        fireUltimateSustainAnimation = new Animation<>(FIRE_ULTIMATE_FRAME_DURATION,
                fireUltimateFrames[0][8], fireUltimateFrames[0][9],
                fireUltimateFrames[0][10], fireUltimateFrames[0][11]);
        fireUltimateFadeAnimation = new Animation<>(FIRE_ULTIMATE_FRAME_DURATION,
                fireUltimateFrames[0][12], fireUltimateFrames[0][13],
                fireUltimateFrames[0][14], fireUltimateFrames[0][15],
                fireUltimateFrames[0][16], fireUltimateFrames[0][17]);
        fireUltimateStartAnimation.setPlayMode(Animation.PlayMode.NORMAL);
        fireUltimateBombAnimation.setPlayMode(Animation.PlayMode.NORMAL);
        fireUltimateSustainAnimation.setPlayMode(Animation.PlayMode.LOOP);
        fireUltimateFadeAnimation.setPlayMode(Animation.PlayMode.NORMAL);
    }

    private void loadEffects() {
        normalShadow = loadTexture("Sprites/Player/Shadow.png");

        // Use the exact head crop from the dedicated idle-down sprite.
        // The minimap arrow asset points upward by default.
        Texture minimapArrowTexture = loadTexture(
                "Maps/Map_test/Objects/Icons/64x64/fc675.png");
        minimapArrowFrame = new TextureRegion(minimapArrowTexture);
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
        update(delta, delta);
    }

    // Gameplay can run in slow motion while the ultimate's own frames keep normal timing.
    public void update(float delta, float animationDelta) {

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

        // Mana regenerates gradually while the player is alive.
        if (mana < MAX_MANA) {
            mana = Math.min(MAX_MANA, mana + MANA_REGEN_RATE * delta);
        }

        if (ultimateTargeting) return;

        // Stamina recovers gradually whenever the player is not dashing.
        if (!dashing && stamina < MAX_STAMINA) {
            stamina = Math.min(MAX_STAMINA, stamina + STAMINA_REGEN_RATE * delta);
        }

        readMovement();

        if (moving && !dashing && !attacking && !jumping && !fireboltActive) {
            updateDirection(movementX, movementY);
        }

        if (jumping) {
            jumpElapsed += delta;

            // Unlock elevation crossing as soon as the jump reaches its apex
            // frame. Keep the unlock for the rest of this jump so a brief
            // frame timing difference cannot make the crossing opportunity
            // disappear before the player reaches the boundary.
            if (isJumpAtApex()) {
                elevationCrossingUnlocked = true;
                if (mapCollision != null) {
                    // Temporarily remove elevated-terrain collision shapes
                    // within one tile of the player at the jump's apex.
                    temporarilyDisabledElevationShapes.addAll(
                            mapCollision.getNearbyElevationShapes(
                                    x, y, APEX_COLLISION_CLEAR_RADIUS));
                }
            }

            float duration = jumpAnimations[jumpDirection].getAnimationDuration();

            if (jumpElapsed >= duration) {
                jumping = false;
                elevationCrossingUnlocked = false;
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

        applyMeleeRecoil(delta);
        updateFirebolt(delta);
        updateFireUltimate(animationDelta);

        if (Gdx.input.isKeyJustPressed(Input.Keys.K)) {
            die();
            return;
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.J)
                || (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)
                        && !suppressNextMouseAttack)) {
            attack();
        }
        suppressNextMouseAttack = false;

        if (Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            jump();
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.SHIFT_LEFT)
                || Gdx.input.isButtonJustPressed(Input.Buttons.RIGHT)) {
            tryStartDash();
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.E)) {
            launchFirebolt();
        }


        if (attacking) {
            return;
        }

        if (dashing) {
            updateDash(delta);
        } else if (moving) {
            moveWithCollision(
                    movementX * SPEED * delta,
                    movementY * SPEED * delta);
        }

    }

    // Improved collision movement.
    // Horizontal and vertical axes are resolved independently.
    private void launchFirebolt() {
        if (dead || attacking || dashing || jumping || fireboltActive
                || mana < FIREBOLT_MANA_COST) {
            return;
        }

        mana -= FIREBOLT_MANA_COST;
        if (hasFireboltTarget) {
            float targetDeltaX = fireboltTargetX - x;
            float targetDeltaY = fireboltTargetY - y;
            float targetLength = (float) Math.sqrt(
                    targetDeltaX * targetDeltaX + targetDeltaY * targetDeltaY);
            if (targetLength > 0.001f) {
                fireboltDirectionX = targetDeltaX / targetLength;
                fireboltDirectionY = targetDeltaY / targetLength;
                // Snap the player's facing to the same eight-way direction as the shot.
                updateDirection(fireboltDirectionX, fireboltDirectionY);
            } else {
                float[] directionVector = getDirectionVector(direction);
                fireboltDirectionX = directionVector[0];
                fireboltDirectionY = directionVector[1];
            }
        } else {
            float[] directionVector = getDirectionVector(direction);
            fireboltDirectionX = directionVector[0];
            fireboltDirectionY = directionVector[1];
        }
        fireboltAngle = (float) Math.toDegrees(
                Math.atan2(fireboltDirectionY, fireboltDirectionX));
        fireboltX = x + fireboltDirectionX * 28f;
        fireboltY = y + fireboltDirectionY * 28f;
        fireboltElapsed = 0f;
        fireboltFadeElapsed = 0f;
        fireboltTravelled = 0f;
        fireboltImpacting = false;
        fireboltFading = false;
        fireboltActive = true;
    }

    public void setFireboltTarget(float targetX, float targetY, boolean available) {
        hasFireboltTarget = available;
        if (available) {
            fireboltTargetX = targetX;
            fireboltTargetY = targetY;
        }
    }

    public boolean isFireboltFlying() {
        return fireboltActive && !fireboltImpacting;
    }

    public float getFireboltX() {
        return fireboltX;
    }

    public float getFireboltY() {
        return fireboltY;
    }

    public void impactFirebolt() {
        if (!isFireboltFlying()) {
            return;
        }
        fireboltImpacting = true;
        fireboltElapsed = 0f;
    }

    public boolean canStartFireUltimate() {
        return !dead && !attacking && !dashing && !jumping
                && !fireboltActive && fireUltimatePhase == 0
                && mana >= FIRE_ULTIMATE_MANA_COST;
    }

    public void castFireUltimateAt(float targetX, float targetY) {
        if (!canStartFireUltimate()) return;
        mana -= FIRE_ULTIMATE_MANA_COST;
        fireUltimateX = targetX;
        fireUltimateY = targetY;
        fireUltimateElapsed = 0f;
        fireUltimateSustainElapsed = 0f;
        fireUltimateDamageTimer = 0f;
        fireUltimateDamageEvent = false;
        fireUltimateInitialSoundEvent = true;
        fireUltimateDurationSoundEvent = false;
        fireUltimateStopSoundEvent = false;
        // Play the initial SFX as soon as the target click confirms the cast.
        fireUltimatePhase = 5;
    }

    public void setUltimateTargeting(boolean targeting) {
        ultimateTargeting = targeting;
    }

    // The mouse click used to confirm an ultimate target must not trigger a basic attack.
    public void suppressNextMouseAttack() {
        suppressNextMouseAttack = true;
    }

    public boolean consumeFireUltimateInitialSoundEvent() {
        boolean event = fireUltimateInitialSoundEvent;
        fireUltimateInitialSoundEvent = false;
        return event;
    }

    public boolean consumeFireUltimateDurationSoundEvent() {
        boolean event = fireUltimateDurationSoundEvent;
        fireUltimateDurationSoundEvent = false;
        return event;
    }

    public boolean consumeFireUltimateStopSoundEvent() {
        boolean event = fireUltimateStopSoundEvent;
        fireUltimateStopSoundEvent = false;
        return event;
    }

    public boolean consumeFireUltimateDamageEvent() {
        if (!fireUltimateDamageEvent) {
            return false;
        }
        fireUltimateDamageEvent = false;
        return true;
    }

    public float getFireUltimateX() {
        return fireUltimateX;
    }

    public float getFireUltimateY() {
        return fireUltimateY;
    }

    public boolean isFireUltimateActive() {
        // Enemy pull begins only once the bomb and fire effect actually appear.
        return fireUltimatePhase >= 2 && fireUltimatePhase <= 4;
    }

    public float getFireUltimateDamageRadius() {
        return FIRE_ULTIMATE_DAMAGE_RADIUS;
    }

    public int getFireUltimateDamage() {
        return FIRE_ULTIMATE_DAMAGE;
    }

    private void updateFireUltimate(float delta) {
        if (fireUltimatePhase == 0) {
            return;
        }

        fireUltimateElapsed += delta;
        if (fireUltimatePhase == 5) {
            if (fireUltimateElapsed >= FIRE_ULTIMATE_PRE_DELAY) {
                fireUltimatePhase = 1;
                fireUltimateElapsed = 0f;
            }
        } else if (fireUltimatePhase == 1
                && fireUltimateStartAnimation.isAnimationFinished(fireUltimateElapsed)) {
            // Keep the world in slow motion for one more second before the bomb appears.
            fireUltimatePhase = 6;
            fireUltimateElapsed = 0f;
        } else if (fireUltimatePhase == 6) {
            if (fireUltimateElapsed >= FIRE_ULTIMATE_POST_DELAY) {
                fireUltimatePhase = 2;
                fireUltimateDurationSoundEvent = true;
                fireUltimateElapsed = 0f;
            }
        } else if (fireUltimatePhase == 2
                && fireUltimateBombAnimation.isAnimationFinished(fireUltimateElapsed)) {
            fireUltimatePhase = 3;
            fireUltimateElapsed = 0f;
            fireUltimateSustainElapsed = 0f;
            // Start damage ticks as soon as the sustained explosion begins.
            fireUltimateDamageEvent = true;
            fireUltimateDamageTimer = 0f;
        } else if (fireUltimatePhase == 3) {
            fireUltimateSustainElapsed += delta;
            fireUltimateDamageTimer += delta;
            if (fireUltimateDamageTimer >= FIRE_ULTIMATE_DAMAGE_INTERVAL) {
                fireUltimateDamageTimer -= FIRE_ULTIMATE_DAMAGE_INTERVAL;
                fireUltimateDamageEvent = true;
            }
            if (fireUltimateSustainElapsed >= FIRE_ULTIMATE_SUSTAIN_DURATION) {
                fireUltimatePhase = 4;
                fireUltimateStopSoundEvent = true;
                fireUltimateElapsed = 0f;
            }
        } else if (fireUltimatePhase == 4
                && fireUltimateFadeAnimation.isAnimationFinished(fireUltimateElapsed)) {
            fireUltimatePhase = 0;
            fireUltimateElapsed = 0f;
        }
    }

    private void updateFirebolt(float delta) {
        if (!fireboltActive) {
            return;
        }

        fireboltElapsed += delta;

        if (fireboltFading) {
            // Fade out naturally when the bolt reaches its range without hitting an enemy.
            fireboltFadeElapsed += delta;
            if (fireboltFadeElapsed >= FIREBOLT_FADE_DURATION) {
                fireboltActive = false;
            }
            return;
        }

        if (!fireboltImpacting) {
            float distance = FIREBOLT_SPEED * delta;
            fireboltX += fireboltDirectionX * distance;
            fireboltY += fireboltDirectionY * distance;
            fireboltTravelled += distance;

            if (fireboltTravelled >= FIREBOLT_RANGE) {
                fireboltFading = true;
                fireboltFadeElapsed = 0f;
            }
        } else if (fireboltImpactAnimation.isAnimationFinished(fireboltElapsed)) {
            fireboltActive = false;
        }
    }

    private void moveWithCollision(float dx, float dy) {

        // Elevation crossing is allowed only on the middle (apex) frame
        // of the directional jump animation, not during takeoff or landing.
        moveWithCollision(dx, dy, isJumpAtApex());
    }

    private boolean isJumpAtApex() {
        if (!jumping || jumpAnimations == null || jumpAnimations[jumpDirection] == null) {
            return false;
        }

        Animation<TextureRegion> animation = jumpAnimations[jumpDirection];
        int apexFrame = animation.getKeyFrames().length / 2;

        // Match the exact frame currently shown by the jump animation.
        return animation.getKeyFrameIndex(jumpElapsed) == apexFrame;
    }

    private void moveWithCollision(float dx, float dy, boolean canCrossElevation) {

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

        // Refresh once per movement update, not once for every 1-pixel substep.
        // The collision broad phase below handles each substep's local area.
        temporarilyDisabledElevationShapes.retainAll(
                mapCollision.getNearbyElevationShapes(
                        x, y, APEX_COLLISION_CLEAR_RADIUS));

        for (int i = 0; i < steps; i++) {

            boolean hasX = Math.abs(stepX) > 0.0001f;
            boolean hasY = Math.abs(stepY) > 0.0001f;

            if (!hasX && !hasY) {
                continue;
            }

            // First try the full diagonal step. This keeps movement smooth
            // whenever the player's collision oval can pass the corner.
            if (hasX && hasY
                    && mapCollision.canMoveToIgnoringElevationShapes(
                            x + stepX, y + stepY,
                            temporarilyDisabledElevationShapes)) {
                x += stepX;
                y += stepY;
                continue;
            }

            // If the direct step is blocked, rotate the movement direction
            // toward the nearest passable direction. This approximates sliding
            // along the obstacle's tangent, including rounded and diagonal edges.
            float intendedLength = (float) Math.sqrt(
                    stepX * stepX + stepY * stepY);
            float intendedAngle = (float) Math.atan2(stepY, stepX);
            float bestScore = -Float.MAX_VALUE;
            float bestX = 0f;
            float bestY = 0f;
            boolean foundSlide = false;

            // Search both sides in small angular increments. The first valid
            // direction closest to the player's input wins, preserving as much
            // forward movement as the collision boundary allows.
            for (int angleStep = 1; angleStep <= 18; angleStep++) {
                float angleOffset = (float) Math.toRadians(angleStep * 5f);

                for (int side = -1; side <= 1; side += 2) {
                    float candidateAngle = intendedAngle + angleOffset * side;
                    float candidateX = (float) Math.cos(candidateAngle) * intendedLength;
                    float candidateY = (float) Math.sin(candidateAngle) * intendedLength;

                    if (!mapCollision.canMoveToIgnoringElevationShapes(
                            x + candidateX, y + candidateY,
                            temporarilyDisabledElevationShapes)) {
                        continue;
                    }

                    float score = (candidateX * stepX + candidateY * stepY)
                            / (intendedLength * intendedLength);

                    if (!foundSlide || score > bestScore) {
                        foundSlide = true;
                        bestScore = score;
                        bestX = candidateX;
                        bestY = candidateY;
                    }
                }

                // Once a close direction works, wider angles cannot be better.
                if (foundSlide) {
                    break;
                }
            }

            if (foundSlide) {
                x += bestX;
                y += bestY;
            }
        }
    }

    // Finds the nearest safe position along a blocked movement axis.
    private float findSafePosition(
            float currentX,
            float currentY,
            float movement,
            boolean horizontal) {
        return findSafePosition(currentX, currentY, movement, horizontal, null);
    }

    private float findSafePosition(
            float currentX,
            float currentY,
            float movement,
            boolean horizontal,
            String ignoredLayer) {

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

            if (mapCollision.canMoveToIgnoringLayer(testX, testY, ignoredLayer)) {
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

    // When movement is blocked at an elevated edge, identify the exact
    // terrain layer causing the block. Ignore only that layer, and only when
    // a lower terrain layer has a tile beneath the destination.
    private String findElevationLayerToDrop(
            float currentX,
            float currentY,
            float targetX,
            float targetY) {

        if (mapCollision == null) {
            return null;
        }

        String[] elevationLayers = {
                "4rthLayer_Land",
                "3rdLayer_Land",
                "2ndLayer_Land"
        };

        for (int currentLevel = 0;
                currentLevel < elevationLayers.length;
                currentLevel++) {

            String currentLayer = elevationLayers[currentLevel];

            // The collision boundary can sit inside the edge tile, so the
            // destination may still belong to this layer's tile cell.
            // Confirm that this layer is the blocker by testing the exact
            // same destination with only this layer ignored.
            if (mapCollision.canMoveTo(targetX, targetY)
                    || !mapCollision.canMoveToIgnoringLayer(
                            targetX, targetY, currentLayer)) {
                continue;
            }

            // A drop is valid only when a lower terrain layer supports the
            // destination. Other collision layers remain enabled.
            for (int lowerLevel = currentLevel + 1;
                    lowerLevel < elevationLayers.length + 1;
                    lowerLevel++) {

                String lowerLayer = lowerLevel == elevationLayers.length
                        ? "BaseLand"
                        : elevationLayers[lowerLevel];

                if (mapCollision.hasTerrainAt(lowerLayer, targetX, targetY)) {
                    return currentLayer;
                }
            }
        }

        return null;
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
        elevationCrossingUnlocked = false;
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

    // Called only after a melee hitbox confirms a successful hit.
    public void applyMeleeRecoil() {
        if (dead || dashing) {
            return;
        }

        meleeRecoilX = -getAttackDirectionX();
        meleeRecoilY = -getAttackDirectionY();
        meleeRecoilTimer = MELEE_RECOIL_DURATION;
    }

    private void applyMeleeRecoil(float delta) {
        if (meleeRecoilTimer <= 0f) {
            return;
        }

        float step = Math.min(delta, meleeRecoilTimer);
        float distance = MELEE_RECOIL_SPEED * step;
        moveWithCollision(meleeRecoilX * distance, meleeRecoilY * distance);
        meleeRecoilTimer -= step;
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
        fireboltActive = false;
        fireboltImpacting = false;
        fireboltFading = false;
        fireboltFadeElapsed = 0f;
        fireboltElapsed = 0f;

        dashDustTimer = 0f;
        jumpDustTimer = 0f;

        movementX = 0f;
        movementY = 0f;

        attackLungeAppliedDistance = 0f;

        deathDirection = direction;
        deathElapsed = 0f;
    }

    public void resetPlayer() {

        x = SPAWN_X;
        y = SPAWN_Y;
        direction = DOWN;
        health = MAX_HEALTH;
        mana = MAX_MANA;
        stamina = MAX_STAMINA;

        jumping = false;
        dashing = false;
        attacking = false;
        dead = false;
        moving = false;
        fireboltActive = false;
        fireboltImpacting = false;
        fireboltFading = false;
        fireboltFadeElapsed = 0f;
        fireboltElapsed = 0f;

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

    // Return the minimap arrow, which is rotated to match the player's facing.
    public TextureRegion getMinimapArrowFrame() {
        return minimapArrowFrame;
    }

    // The arrow asset points up at 0 degrees; rotate it to the current facing.
    public float getMinimapArrowAngle() {
        float[] facing = getDirectionVector(direction);
        return (float) Math.toDegrees(Math.atan2(facing[1], facing[0])) - 90f;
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

        // Render the ultimate explosion in front of the player.
        if (fireUltimatePhase != 0 && fireUltimatePhase != 5 && fireUltimatePhase != 6) {
            Animation<TextureRegion> ultimateAnimation = fireUltimatePhase == 1
                    ? fireUltimateStartAnimation
                    : fireUltimatePhase == 2 ? fireUltimateBombAnimation
                    : fireUltimatePhase == 3 ? fireUltimateSustainAnimation
                    : fireUltimateFadeAnimation;
            TextureRegion ultimateFrame = ultimateAnimation.getKeyFrame(fireUltimateElapsed,
                    fireUltimatePhase == 3);
            float sustainProgress = Math.min(1f,
                    fireUltimateSustainElapsed / FIRE_ULTIMATE_SUSTAIN_DURATION);
            float fadeProgress = Math.min(1f,
                    fireUltimateElapsed / fireUltimateFadeAnimation.getAnimationDuration());
            float ultimateScale = fireUltimatePhase == 1 ? 1.5f
                    : fireUltimatePhase == 2 ? 1f
                    : fireUltimatePhase == 3 ? 1f + 0.65f * sustainProgress
                    : 1.65f + 0.25f * fadeProgress;
            float ultimateSize = FIRE_ULTIMATE_SIZE * ultimateScale;
            batch.draw(ultimateFrame,
                    fireUltimateX - ultimateSize / 2f,
                    fireUltimateY - ultimateSize / 2f,
                    ultimateSize / 2f,
                    ultimateSize / 2f,
                    ultimateSize,
                    ultimateSize,
                    1f,
                    1f,
                    fireUltimateAngle);
        }

        // Render the bolt; only enemy contact triggers the impact animation.
        if (fireboltActive) {
            TextureRegion fireboltFrame = fireboltImpacting
                    ? fireboltImpactAnimation.getKeyFrame(fireboltElapsed, false)
                    : fireboltFlightAnimation.getKeyFrame(fireboltElapsed, true);
            float fireboltSize = fireboltImpacting ? 64f : 40f;
            Color previousColor = batch.getColor().cpy();
            float alpha = fireboltFading
                    ? 1f - Math.min(1f, fireboltFadeElapsed / FIREBOLT_FADE_DURATION)
                    : 1f;
            batch.setColor(previousColor.r, previousColor.g, previousColor.b,
                    previousColor.a * alpha);
            batch.draw(fireboltFrame,
                    fireboltX - fireboltSize / 2f,
                    fireboltY - fireboltSize / 2f,
                    fireboltSize / 2f,
                    fireboltSize / 2f,
                    fireboltSize,
                    fireboltSize,
                    1f,
                    1f,
                    fireboltAngle);
            batch.setColor(previousColor);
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
