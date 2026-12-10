package io.github.some_example_name;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

// Shared operations used by FirstScreen for all three slime variants.
public interface SlimeEnemy {
    void setPosition(float x, float y);
    void setMapCollision(MapCollision mapCollision);
    float getX();
    float getY();
    boolean isDead();
    boolean isAttacking();
    boolean isCorpseExpired();
    boolean consumeHurtEvent();
    boolean receiveFireboltHit(Player source, float fireboltX, float fireboltY);
    boolean receiveFireUltimateHit(Player source, float explosionX, float explosionY,
                                   float hitRadius, int damage);
    void pullToward(float targetX, float targetY, float strength, float delta);
    void update(float delta, Player player);
    void debugDrawHurtbox(ShapeRenderer renderer);
    void render(SpriteBatch batch);
    void dispose();
}
