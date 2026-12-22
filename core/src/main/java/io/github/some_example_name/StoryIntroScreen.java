package io.github.some_example_name;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import com.badlogic.gdx.utils.viewport.FitViewport;

/**
 * First story scene: introduces the player character in his room.
 * Later scenes (including the kitchen scene) can be added without
 * changing the name-entry flow.
 */
public class StoryIntroScreen extends ScreenAdapter {

    private static final float WIDTH = 1280f;
    private static final float HEIGHT = 720f;

    private final Game game;
    private final String playerName;

    private Stage stage;
    private Skin skin;
    private Texture roomTexture;
    private Texture cityTexture;
    private Texture dialogueTexture;
    private Texture brotherTexture;
    private Texture brotherFrustratedTexture;
    private Texture brotherAngryTexture;
    private Texture sisterTexture;
    private Music backgroundMusic;
    private Sound footstepsSound;

    private int dialogueIndex;
    private Label continueHint;
    private Label unfinishedNotice;
    private Image brotherPortrait;
    private Image sisterPortrait;
    private Image cityBackground;
    private Image roomBackground;

    private final String[] speakers = {
        "Narration", "Narration", "Narration", "Narration",
        "Ayla", "PLAYER", "Ayla", "PLAYER"
    };

    private final String[] dialogue = {
        "Every day begins with the rising sun, bringing life to the busy streets of the city.",
        "People go about their daily lives, each following their own routines, unaware of what the day might bring.",
        "And in one of these ordinary homes, a brother and his younger sister are about to begin another day.",
        "Though their lives may seem ordinary, their relationship is far from peaceful...",
        "HEY! Are you still sleeping?!",
        "Can you stop shouting? I'm already awake!",
        "You've been saying that for the past ten minutes!",
        "Yeah, yeah. I'm getting ready."
    };

    public StoryIntroScreen(Game game, String playerName) {
        this.game = game;
        this.playerName = playerName;
    }

    @Override
    public void show() {
        stage = new Stage(new FitViewport(WIDTH, HEIGHT));
        skin = new Skin(Gdx.files.internal("ui/uiskin.json"));

        roomTexture = loadTexture("ui/Story UI/Brother's_Room.png");
        cityTexture = loadTexture("ui/Story UI/Modern_City_View.png");
        dialogueTexture = loadTexture("ui/Story UI/Dialogue box.png");
        brotherTexture = loadTexture("ui/Story UI/MC Casual clothing/MC_Normal.png");
        brotherFrustratedTexture = loadTexture("ui/Story UI/MC Casual clothing/MC_Pissed.png");
        brotherAngryTexture = loadTexture("ui/Story UI/MC Casual clothing/MC_Angry.png");
        sisterTexture = loadTexture("ui/Story UI/Lil sister Casual clothing/Sister_Angry_in casual wear.png");

        backgroundMusic = Gdx.audio.newMusic(
                Gdx.files.internal("ui/Story UI/Soundtrack/Lunch Time (Rena) - Higurashi no Naku Koro ni.mp3"));
        backgroundMusic.setLooping(true);
        backgroundMusic.setVolume(0.35f);
        backgroundMusic.play();

        footstepsSound = Gdx.audio.newSound(
                Gdx.files.internal("ui/Story UI/Soundtrack/Footstep.mp3"));

        // Begin with the city establishing shot, then crossfade to the bedroom.
        cityBackground = new Image(cityTexture);
        cityBackground.setFillParent(true);
        stage.addActor(cityBackground);

        roomBackground = new Image(roomTexture);
        roomBackground.setFillParent(true);
        roomBackground.getColor().a = 0f;
        roomBackground.setVisible(false);
        stage.addActor(roomBackground);

        // Keep both portraits available, but show only the current speaker.
        sisterPortrait = new Image(sisterTexture);
        sisterPortrait.setScaling(Scaling.fit);
        sisterPortrait.setSize(330f, 370f);
        sisterPortrait.setPosition(45f, 195f);
        sisterPortrait.setVisible(false);
        stage.addActor(sisterPortrait);

        brotherPortrait = new Image(brotherTexture);
        brotherPortrait.setScaling(Scaling.fit);
        brotherPortrait.setSize(360f, 390f);
        brotherPortrait.setPosition(875f, 180f);
        brotherPortrait.setVisible(false);
        stage.addActor(brotherPortrait);

        Image dialogueBox = new Image(dialogueTexture);
        dialogueBox.setSize(980f, 205f);
        dialogueBox.setPosition(150f, 18f);
        stage.addActor(dialogueBox);

        Table dialogueContent = new Table();
        dialogueContent.setSize(850f, 135f);
        dialogueContent.setPosition(215f, 48f);
        dialogueContent.top().left();

        Label speakerLabel = new Label("", skin, "subtitle");
        speakerLabel.setName("speaker");
        Label dialogueLabel = new Label("", skin, "subtitle");
        dialogueLabel.setName("dialogue");
        dialogueLabel.setWrap(true);
        dialogueLabel.setFontScale(1.8f);
        speakerLabel.setFontScale(1.8f);
        dialogueLabel.setAlignment(Align.topLeft);

        dialogueContent.add(speakerLabel).left().padBottom(8f).row();
        dialogueContent.add(dialogueLabel).width(840f).left().top().expandY().fillY();
        stage.addActor(dialogueContent);

        continueHint = new Label("CLICK / ENTER  to continue", skin);
        continueHint.setPosition(890f, 28f);
        stage.addActor(continueHint);

        unfinishedNotice = new Label(
                "STORY IN PROGRESS  -  MORE SCENES COMING SOON", skin, "subtitle");
        unfinishedNotice.setAlignment(Align.center);
        unfinishedNotice.setPosition(340f, 630f);
        unfinishedNotice.setSize(600f, 42f);
        unfinishedNotice.setVisible(false);
        stage.addActor(unfinishedNotice);

        TextButton backToTitleButton = new TextButton("BACK TO TITLE", skin);
        backToTitleButton.setSize(190f, 48f);
        backToTitleButton.setPosition(28f, 650f);
        backToTitleButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                returnToTitle();
            }
        });
        stage.addActor(backToTitleButton);

        updateDialogue();
        Gdx.input.setInputProcessor(stage);
    }

    private Texture loadTexture(String path) {
        Texture texture = new Texture(Gdx.files.internal(path));
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        return texture;
    }

    private void updateDialogue() {
        // The labels are found by their stable actor names.
        Label speaker = stage.getRoot().findActor("speaker");
        Label line = stage.getRoot().findActor("dialogue");
        if (speaker != null && line != null) {
            String currentSpeaker = speakers[dialogueIndex];
            boolean sisterSpeaking = "Ayla".equals(currentSpeaker);
            boolean brotherSpeaking = "PLAYER".equals(currentSpeaker);
            speaker.setText(brotherSpeaking ? playerName : currentSpeaker);
            line.setText(dialogue[dialogueIndex]);

            if (dialogueIndex == 3) {
                beginBedroomTransition();
            }

            sisterPortrait.clearActions();
            sisterPortrait.setPosition(45f, 195f);
            sisterPortrait.setVisible(sisterSpeaking);
            brotherPortrait.setVisible(brotherSpeaking);
            if (brotherSpeaking) {
                if (dialogueIndex == 5) {
                    brotherPortrait.setDrawable(
                            new TextureRegionDrawable(new TextureRegion(brotherFrustratedTexture)));
                } else if (dialogueIndex == 7) {
                    brotherPortrait.setDrawable(
                            new TextureRegionDrawable(new TextureRegion(brotherAngryTexture)));
                }
            }

            // Ayla's angry line gets a short, controlled portrait shake.
            if (sisterSpeaking) {
                sisterPortrait.addAction(Actions.sequence(
                    Actions.repeat(3, Actions.sequence(
                        Actions.moveBy(-7f, 0f, 0.035f),
                        Actions.moveBy(14f, 0f, 0.07f),
                        Actions.moveBy(-7f, 0f, 0.035f)
                    )),
                    Actions.run(() -> sisterPortrait.setPosition(45f, 195f))
                ));
            }
        }
        if (dialogueIndex == dialogue.length - 1) {
            continueHint.setText("SCENE 1 COMPLETE");
            unfinishedNotice.setVisible(true);
        }
    }

    private void beginBedroomTransition() {
        if (roomBackground.isVisible()) return;

        roomBackground.getColor().a = 0f;
        roomBackground.setVisible(true);
        roomBackground.addAction(Actions.sequence(
                Actions.fadeIn(1.1f),
                // Ayla's footsteps play as she approaches her brother's room.
                Actions.delay(0.2f),
                Actions.run(() -> footstepsSound.play(0.7f))
        ));
        cityBackground.addAction(Actions.sequence(
            Actions.fadeOut(1.1f),
            Actions.run(() -> cityBackground.setVisible(false))
        ));
    }

    private void returnToTitle() {
        game.setScreen(new TitleScreen(game));
        dispose();
    }

    private void advanceDialogue() {
        if (dialogueIndex >= dialogue.length - 1) return;
        dialogueIndex++;
        updateDialogue();
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        if (Gdx.input.justTouched() ||
                Gdx.input.isKeyJustPressed(com.badlogic.gdx.Input.Keys.ENTER) ||
                Gdx.input.isKeyJustPressed(com.badlogic.gdx.Input.Keys.SPACE)) {
            advanceDialogue();
        }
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
        if (roomTexture != null) roomTexture.dispose();
        if (cityTexture != null) cityTexture.dispose();
        if (dialogueTexture != null) dialogueTexture.dispose();
        if (brotherTexture != null) brotherTexture.dispose();
        if (brotherFrustratedTexture != null) brotherFrustratedTexture.dispose();
        if (brotherAngryTexture != null) brotherAngryTexture.dispose();
        if (sisterTexture != null) sisterTexture.dispose();
        if (backgroundMusic != null) {
            backgroundMusic.stop();
            backgroundMusic.dispose();
        }
        if (footstepsSound != null) footstepsSound.dispose();
        stage = null;
        skin = null;
    }
}
