
package io.github.some_example_name;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

public class FirstScreen implements Screen {

    private SpriteBatch batch;
    private OrthographicCamera camera;
    private Player player;

    @Override
    public void show() {

        batch = new SpriteBatch();

        camera = new OrthographicCamera();
        camera.setToOrtho(false, 960, 540);

        player = new Player();
    }

    @Override
    public void render(float delta) {

        // Clear screen
        Gdx.gl.glClearColor(0.12f, 0.12f, 0.16f, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        // Update player
        player.update(delta);

        // Apply camera
        camera.update();
        batch.setProjectionMatrix(camera.combined);

        // Draw everything
        batch.begin();

        player.render(batch);

        batch.end();
    }

    @Override
    public void resize(int width, int height) {

        camera.setToOrtho(false, width, height);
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

        batch.dispose();
        player.dispose();
    }
}
