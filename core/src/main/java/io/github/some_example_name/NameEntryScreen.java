package io.github.some_example_name;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.FitViewport;

/** Collects the custom player character name before the opening scene. */
public class NameEntryScreen extends ScreenAdapter {

    private static final float WIDTH = 1280f;
    private static final float HEIGHT = 720f;

    private final Game game;
    private Stage stage;
    private Skin skin;
    private TextField nameField;

    public NameEntryScreen(Game game) {
        this.game = game;
    }

    @Override
    public void show() {
        stage = new Stage(new FitViewport(WIDTH, HEIGHT));
        skin = new Skin(Gdx.files.internal("ui/uiskin.json"));

        Table root = new Table();
        root.setFillParent(true);
        root.center();

        Label title = new Label("THE WAKING BLOOM", skin, "subtitle");
        title.setAlignment(Align.center);
        Label prompt = new Label("Enter your name", skin);
        prompt.setAlignment(Align.center);

        nameField = new TextField("", skin);
        nameField.setMessageText("Your character's name");
        nameField.setMaxLength(18);
        nameField.setAlignment(Align.center);

        TextButton continueButton = new TextButton("Continue", skin);
        continueButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                beginStory();
            }
        });

        root.add(title).width(620f).padBottom(34f).row();
        root.add(prompt).padBottom(12f).row();
        root.add(nameField).width(420f).height(54f).padBottom(20f).row();
        root.add(continueButton).width(220f).height(54f).row();
        stage.addActor(root);

        Gdx.input.setInputProcessor(stage);
        Gdx.input.setOnscreenKeyboardVisible(false);
        nameField.setTextFieldListener((field, character) -> {
            if (character == '\n' || character == '\r') beginStory();
        });
        nameField.setFocusTraversal(false);
        stage.setKeyboardFocus(nameField);
    }

    private void beginStory() {
        String playerName = nameField.getText().trim();
        if (playerName.isEmpty()) playerName = "Player";

        game.setScreen(new StoryIntroScreen(game, playerName));
        dispose();
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0.035f, 0.045f, 0.075f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) beginStory();
        stage.act(delta);
        stage.draw();
    }

    @Override
    public void resize(int width, int height) {
        if (stage != null) stage.getViewport().update(width, height, true);
    }

    @Override
    public void hide() {
        Gdx.input.setInputProcessor(null);
    }

    @Override
    public void dispose() {
        if (stage != null) stage.dispose();
        if (skin != null) skin.dispose();
        stage = null;
        skin = null;
    }
}
