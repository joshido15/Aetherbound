package io.github.some_example_name;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.FitViewport;

public class TitleScreen extends ScreenAdapter {

    private static final float SCREEN_WIDTH = 1280f;
    private static final float SCREEN_HEIGHT = 720f;

    private final Game game;

    private Texture backgroundTexture;
    private Skin skin;
    private Stage stage;
    private Music titleMusic;
    private Preferences settings;
    private InputProcessor previousInputProcessor;

    public TitleScreen(Game game) {
        this.game = game;
    }

    @Override
    public void show() {

        settings = Gdx.app.getPreferences("AetherboundSettings");

        backgroundTexture = new Texture(
                Gdx.files.internal("ui/Game UI/title_background.png"));
        backgroundTexture.setFilter(
                Texture.TextureFilter.Nearest,
                Texture.TextureFilter.Nearest);

        skin = new Skin(Gdx.files.internal("ui/uiskin.json"));
        stage = new Stage(new FitViewport(SCREEN_WIDTH, SCREEN_HEIGHT));

        // The generated background already contains the AETHERBOUND logo.
        Image background = new Image(backgroundTexture);
        background.setSize(SCREEN_WIDTH, SCREEN_HEIGHT);
        background.setPosition(0f, 0f);
        stage.addActor(background);

        createMenu();

        // Reuse the game's background track while the title screen is open.
        titleMusic = Gdx.audio.newMusic(
                Gdx.files.internal("Sounds/background_music.mp3"));
        titleMusic.setLooping(true);
        titleMusic.setVolume(settings.getFloat("musicVolume", 0.13f));
        titleMusic.play();

        previousInputProcessor = Gdx.input.getInputProcessor();
        Gdx.input.setInputProcessor(stage);
    }

    private void createMenu() {

        Table root = new Table();
        root.setFillParent(true);
        root.bottom().right().padRight(82f).padBottom(72f);

        Table menu = new Table();
        menu.defaults().width(260f).height(56f).pad(7f);

        Label heading = new Label("MAIN MENU", skin, "subtitle");
        heading.setAlignment(Align.center);
        menu.add(heading).padBottom(10f).row();

        TextButton newGameButton = new TextButton("New Game", skin);
        newGameButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                startGame();
            }
        });
        menu.add(newGameButton).row();

        TextButton settingsButton = new TextButton("Settings", skin);
        settingsButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                showSettings();
            }
        });
        menu.add(settingsButton).row();

        TextButton quitButton = new TextButton("Quit", skin);
        quitButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                Gdx.app.exit();
            }
        });
        menu.add(quitButton).row();

        root.add(menu);
        stage.addActor(root);
    }

    private void showSettings() {

        final float previousMusicVolume =
                settings.getFloat("musicVolume", 0.13f);
        final float previousSfxVolume =
                settings.getFloat("sfxVolume", 1f);

        final Slider musicSlider = new Slider(
                0f, 1f, 0.01f, false, skin);
        musicSlider.setValue(previousMusicVolume);

        final Slider sfxSlider = new Slider(
                0f, 1f, 0.01f, false, skin);
        sfxSlider.setValue(previousSfxVolume);

        musicSlider.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                titleMusic.setVolume(musicSlider.getValue());
            }
        });

        Dialog dialog = new Dialog("SETTINGS", skin) {
            @Override
            protected void result(Object object) {
                if (Boolean.TRUE.equals(object)) {
                    settings.putFloat("musicVolume", musicSlider.getValue());
                    settings.putFloat("sfxVolume", sfxSlider.getValue());
                    settings.flush();
                } else {
                    titleMusic.setVolume(previousMusicVolume);
                }
            }
        };

        Table content = dialog.getContentTable();
        content.pad(18f);

        content.add(new Label("Music Volume", skin)).width(125f).left();
        content.add(musicSlider).width(220f).height(24f).row();

        content.add(new Label("Sound Effects", skin)).width(125f).left();
        content.add(sfxSlider).width(220f).height(24f).row();

        dialog.button("Apply", true);
        dialog.button("Cancel", false);
        dialog.show(stage);
    }

    private void startGame() {

        if (titleMusic != null) {
            titleMusic.stop();
        }

        // FirstScreen remains the existing gameplay screen.
        game.setScreen(new FirstScreen());
        dispose();
    }

    @Override
    public void resize(int width, int height) {
        if (stage != null) {
            stage.getViewport().update(width, height, true);
        }
    }

    @Override
    public void render(float delta) {
        stage.act(delta);
        stage.draw();
    }

    @Override
    public void hide() {
        Gdx.input.setInputProcessor(previousInputProcessor);

        if (titleMusic != null) {
            titleMusic.stop();
        }
    }

    @Override
    public void dispose() {
        if (titleMusic != null) {
            titleMusic.dispose();
            titleMusic = null;
        }

        if (stage != null) {
            stage.dispose();
            stage = null;
        }

        if (skin != null) {
            skin.dispose();
            skin = null;
        }

        if (backgroundTexture != null) {
            backgroundTexture.dispose();
            backgroundTexture = null;
        }
    }
}
