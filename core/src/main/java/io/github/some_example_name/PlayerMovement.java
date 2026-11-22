package io.github.some_example_name;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Vector2;

/** Basic player movement with jump, gravity, and a single air dash. */
public class PlayerMovement {
    private final Vector2 position = new Vector2(200f, 100f);
    private final Vector2 dashDirection = new Vector2();

    private float moveSpeed = 220f;
    private float jumpStrength = 450f;
    private float gravity = 1100f;
    private float velocityY = 0f;

    private float dashSpeed = 650f;
    private float dashDuration = 0.16f;
    private float dashTimer = 0f;

    private float facingDirection = 1f;
    private boolean grounded = true;
    private boolean airDashAvailable = true;

    public void update(float delta) {
        float horizontal = 0f;

        if (Gdx.input.isKeyPressed(Input.Keys.A)) horizontal -= 1f;
        if (Gdx.input.isKeyPressed(Input.Keys.D)) horizontal += 1f;

        if (horizontal != 0f) facingDirection = horizontal;

        if (grounded && Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            velocityY = jumpStrength;
            grounded = false;
            airDashAvailable = true;
        }

        if (!grounded && airDashAvailable && Gdx.input.isKeyJustPressed(Input.Keys.SHIFT_LEFT)) {
            dashDirection.set(horizontal, 0f);

            if (Gdx.input.isKeyPressed(Input.Keys.W)) dashDirection.y += 1f;
            if (Gdx.input.isKeyPressed(Input.Keys.S)) dashDirection.y -= 1f;

            if (dashDirection.isZero()) dashDirection.set(facingDirection, 0f);

            dashDirection.nor();
            dashTimer = dashDuration;
            airDashAvailable = false;
        }

        if (dashTimer > 0f) {
            position.mulAdd(dashDirection, dashSpeed * delta);
            dashTimer -= delta;
        } else {
            position.x += horizontal * moveSpeed * delta;

            if (!grounded) velocityY -= gravity * delta;
            position.y += velocityY * delta;
        }

        if (position.y <= 100f) {
            position.y = 100f;
            velocityY = 0f;
            grounded = true;
            airDashAvailable = true;
        }
    }

    public Vector2 getPosition() {
        return position;
    }

    public float getFacingDirection() {
        return facingDirection;
    }

    public boolean isGrounded() {
        return grounded;
    }

    public boolean isDashing() {
        return dashTimer > 0f;
    }
}
