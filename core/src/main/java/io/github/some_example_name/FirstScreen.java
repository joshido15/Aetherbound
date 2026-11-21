package io.github.some_example_name;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

/** First playable test screen for Aetherbound. */
public class FirstScreen implements Screen {
    private ShapeRenderer shapeRenderer;
    private PlayerMovement player;

    @Override
    public void show() {
        shapeRenderer = new ShapeRenderer();
        player = new PlayerMovement();
    }

    @Override
    public void render(float delta) {
        player.update(delta);

        Gdx.gl.glClearColor(0.08f, 0.09f, 0.14f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        // Draw a simple platform so the player has a visible ground reference.
        shapeRenderer.setColor(0.22f, 0.25f, 0.30f, 1f);
        shapeRenderer.rect(0f, 70f, 640f, 30f);

        // Draw a temporary rectangle in place of the character sprite.
        shapeRenderer.setColor(0.2f, 0.75f, 1f, 1f);
        shapeRenderer.rect(player.getPosition().x, player.getPosition().y, 32f, 48f);

        shapeRenderer.end();
    }

    @Override
    public void resize(int width, int height) {
        // The default test screen uses the launcher's 640x480 window.
    }

    @Override
    public void pause() {
    }

    @Override
    public void resume() {
    }

    @Override
    public void hide() {
    }

    @Override
    public void dispose() {
        if (shapeRenderer != null) {
            shapeRenderer.dispose();
        }
    }
}