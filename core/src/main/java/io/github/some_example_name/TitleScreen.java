package io.github.some_example_name;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.FitViewport;

public class TitleScreen extends ScreenAdapter {

    private static final float SCREEN_WIDTH = 1280f;
    private static final float SCREEN_HEIGHT = 720f;

    private final Game game;

    private Texture backgroundTexture;
    private final com.badlogic.gdx.utils.Array<Texture> menuButtonTextures = new com.badlogic.gdx.utils.Array<>();
    private Skin skin;
    private Stage stage;
    private Music titleMusic;
    private Sound uiHoverSound;
    private Sound uiConfirmSound;
    private Sound uiDeclineSound;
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
        uiHoverSound = loadSoundSafely("Sounds/UI_Menu/001_Hover_01.wav");
        uiConfirmSound = loadSoundSafely("Sounds/UI_Menu/013_Confirm_03.wav");
        uiDeclineSound = loadSoundSafely("Sounds/UI_Menu/029_Decline_09.wav");
        stage = new Stage(new FitViewport(SCREEN_WIDTH, SCREEN_HEIGHT));

        // The generated background already contains the AETHERBOUND logo.
        Image background = new Image(backgroundTexture);
        background.setSize(SCREEN_WIDTH, SCREEN_HEIGHT);
        background.setPosition(0f, 0f);
        stage.addActor(background);

        createMenu();

        // Reuse the game's background track while the title screen is open.
        titleMusic = Gdx.audio.newMusic(
                Gdx.files.internal("Sounds/Enemy/background_music.mp3"));
        titleMusic.setLooping(true);
        titleMusic.setVolume(settings.getFloat("musicVolume", 0.05f));
        titleMusic.play();

        previousInputProcessor = Gdx.input.getInputProcessor();
        Gdx.input.setInputProcessor(stage);
    }

    // Unsupported WAV bit depths should not prevent the game from starting.
    private Sound loadSoundSafely(String path) {
        try {
            return Gdx.audio.newSound(Gdx.files.internal(path));
        } catch (com.badlogic.gdx.utils.GdxRuntimeException ex) {
            Gdx.app.error("Audio", "Skipping unsupported sound: " + path, ex);
            return null;
        }
    }

    private void createMenu() {

        Table root = new Table();
        root.setFillParent(true);
        root.bottom().right().padRight(215f).padBottom(42f);

        Table menu = new Table();
        menu.defaults().pad(3f);

        addImageButton(menu, "ui/Game UI/buttons/Continue.png", this::startAdventureWorld);
        addImageButton(menu, "ui/Game UI/buttons/Load Game.png", this::showLoadUnavailable);
        addImageButton(menu, "ui/Game UI/buttons/New Game.png", this::startAdventureWorld);
        addImageButton(menu, "ui/Game UI/buttons/Options.png", this::showSettings);
        addImageButton(menu, "ui/Game UI/buttons/Story mode.png", this::startStoryMode);
        addImageButton(menu, "ui/Game UI/buttons/Exit Game.png", () -> {
            playUiSound(uiConfirmSound);
            Gdx.app.exit();
        });

        root.add(menu);
        stage.addActor(root);
    }

    private void addImageButton(Table menu, String texturePath, Runnable action) {
        Texture texture = new Texture(Gdx.files.internal(texturePath));
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        menuButtonTextures.add(texture);

        Image button = new Image(texture);
        button.setSize(260f, 52f);
        final float[] restingY = {Float.NaN};
        button.addListener(new InputListener() {
            @Override
            public void enter(InputEvent event, float x, float y, int pointer,
                    com.badlogic.gdx.scenes.scene2d.Actor fromActor) {
                if (Float.isNaN(restingY[0])) restingY[0] = button.getY();
                playUiSound(uiHoverSound);
                button.clearActions();
                button.addAction(Actions.moveTo(
                        button.getX(), restingY[0] + 5f, 0.07f, Interpolation.sine));
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer,
                    com.badlogic.gdx.scenes.scene2d.Actor toActor) {
                if (Float.isNaN(restingY[0])) return;
                button.clearActions();
                button.addAction(Actions.moveTo(
                        button.getX(), restingY[0], 0.07f, Interpolation.sine));
            }
        });
        button.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                playUiSound(uiConfirmSound);
                action.run();
            }
        });

        menu.add(button).size(260f, 52f).row();
    }

    private void showLoadUnavailable() {
        new Dialog("LOAD GAME", skin) {
            @Override
            protected void result(Object object) {
                playUiSound(uiDeclineSound);
            }
        }.text("Load Game is not available yet.").button("OK", false).show(stage);
    }

    private void playUiSound(Sound sound) {
        playUiSound(sound, settings.getFloat("sfxVolume", 1f));
    }

    private void playUiSound(Sound sound, float volume) {
        if (sound != null) sound.play(Math.min(1f, volume * 0.6f), 0.8f, 0f);
    }

    private void showSettings() {

        final float previousMusicVolume = settings.getFloat("musicVolume", 0.13f);
        final float previousSfxVolume = settings.getFloat("sfxVolume", 1f);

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
                    playUiSound(uiConfirmSound, sfxSlider.getValue());
                    settings.putFloat("musicVolume", musicSlider.getValue());
                    settings.putFloat("sfxVolume", sfxSlider.getValue());
                    settings.flush();
                } else {
                    playUiSound(uiDeclineSound, sfxSlider.getValue());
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

    private void startStoryMode() {

        if (titleMusic != null) {
            titleMusic.stop();
        }

        // Story Mode begins with player naming and the opening story scene.
        game.setScreen(new NameEntryScreen(game));
        dispose();
    }

    private void startAdventureWorld() {
        if (titleMusic != null) {
            titleMusic.stop();
        }

        // Adventure World opens the existing free-play gameplay screen directly.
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
        if (uiHoverSound != null) uiHoverSound.dispose();
        if (uiConfirmSound != null) uiConfirmSound.dispose();
        if (uiDeclineSound != null) uiDeclineSound.dispose();

        if (stage != null) {
            stage.dispose();
            stage = null;
        }

        if (skin != null) {
            skin.dispose();
            skin = null;
        }

        for (Texture texture : menuButtonTextures) texture.dispose();
        menuButtonTextures.clear();

        if (backgroundTexture != null) {
            backgroundTexture.dispose();
            backgroundTexture = null;
        }
    }
}
