package io.github.some_example_name;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import com.badlogic.gdx.utils.viewport.FitViewport;

/**
 * Opening chapter of The Waking Bloom.
 *
 * Covers the modern-world introduction, bedroom, family breakfast,
 * walk to school, and the accident. The story intentionally ends
 * at the blackout; the fantasy-world awakening is a later chapter.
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
    private Texture kitchenTexture;
    private Texture truckTexture;
    private Texture dialogueTexture;

    private Texture brotherCasualNormal;
    private Texture brotherCasualAngry;
    private Texture brotherCasualPissed;
    private Texture brotherSchoolNormal;
    private Texture brotherSchoolSpeaks;
    private Texture brotherSchoolHappy;
    private Texture brotherSchoolAngry;
    private Texture brotherSchoolSlightlyMad;
    private Texture brotherShouts;

    private Texture sisterCasualNormal;
    private Texture sisterCasualAngry;
    private Texture sisterSchoolNormal;
    private Texture sisterSchoolSpeaking;
    private Texture sisterSchoolAngry;
    private Texture sisterSchoolSlightlyMad;
    private Texture sisterSchoolForgotGesture;
    private Texture sisterSchoolVeryAngry;

    private Texture momNormal;
    private Texture momSpeaking;
    private Texture dadPortrait;

    private Texture blackTexture;
    private Texture whiteTexture;
    private Music backgroundMusic;
    private Sound footstepsSound;
    private Sound truckHornSound;
    private Sound truckCrashSound;

    private Image background;
    private Image brotherPortrait;
    private Image sisterPortrait;
    private Image momPortrait;
    private Image dadPortraitImage;
    private Image blackOverlay;
    private Image whiteOverlay;

    private Label speakerLabel;
    private Label dialogueLabel;
    private Label continueHint;
    private Label endingLabel;

    private int dialogueIndex;
    private float displayedCharacters;
    private static final float TYPEWRITER_SPEED = 42f;
    private boolean endingStarted;
    private boolean endingReady;
    private boolean transitionToForest;
    private float shakeTimer;
    private float shakeDuration;
    private float shakeIntensity;
    private float cameraBaseX;
    private float cameraBaseY;

    private final String[] speakers = {
        "Narration", "Narration", "Narration", "Narration",
        "Ayla", "PLAYER", "Ayla", "PLAYER",
        "Mom", "Ayla", "PLAYER", "Ayla", "Mom", "Dad", "PLAYER",
        "Narration", "Ayla", "PLAYER", "Ayla", "PLAYER", "Ayla",
        "PLAYER", "Ayla", "PLAYER", "Ayla", "Narration",
        "Narration", "Ayla", "Narration", "PLAYER",
        "Narration", "Narration", "Narration", "Narration"
    };

    private final String[] dialogue = {
        // City introduction
        "Every day begins with the rising sun, bringing life to the busy streets of the city.",
        "People go about their daily lives, each following their own routines, unaware of what the day might bring.",
        "And in one of these ordinary homes, a brother and his younger sister are about to begin another day.",
        "Though their lives may seem ordinary, their relationship is far from peaceful...",

        // Bedroom
        "HEY! Are you still sleeping?!",
        "Can you stop shouting? I'm already awake!",
        "You've been saying that for the past ten minutes!",
        "Yeah, yeah. I'm getting ready.",

        // Kitchen / family breakfast
        "You two, breakfast is ready! Come downstairs before it gets cold.",
        "Coming, Mom!",
        "I was already getting up.",
        "You were still under the blanket!",
        "Please, no arguing first thing in the morning.",
        "Your mother is right. Eat first. You can complain afterward.",
        "I'm not complaining.",

        // Walk to school — their resentment escalates
        "A little later, after breakfast, the siblings finally set off for school. The morning streets are busy, but familiar.",
        "Try not to walk so slowly. We're going to be late.",
        "You're the one who kept going back upstairs.",
        "I forgot something!",
        "You always forget something. It's getting annoying.",
        "And you're always complaining! Do you ever stop?",
        "Maybe when you stop giving me reasons to.",
        "Ugh! Why do I even bother talking to you?",
        "I was wondering the same thing.",
        "Fine! Just leave me alone!",
        "Frustrated, Ayla turns away from her brother and continues walking, refusing to look at him. Still irritated, she barely pays attention to the road ahead.",

        // Accident
        "Suddenly, a loud engine roar cuts through the familiar morning sounds.",
        "Huh...?",
        "A truck has lost control and is heading toward the crossing. Ayla doesn't notice it approaching.",
        "AYLA!",
        "He moves before he has time to think.",
        "He rushes toward his sister, pulling her away and placing himself between her and the approaching truck.",
        "A blinding flash. The noise of the street disappears.",
        "And then... darkness."
    };

    public StoryIntroScreen(Game game, String playerName) {
        this.game = game;
        this.playerName = playerName;
    }

    @Override
    public void show() {
        stage = new Stage(new FitViewport(WIDTH, HEIGHT));
        skin = new Skin(Gdx.files.internal("ui/uiskin.json"));

        loadAssets();

        background = new Image(cityTexture);
        background.setFillParent(true);
        background.setScaling(Scaling.stretch);
        background.setOrigin(Align.center);
        stage.addActor(background);

        brotherPortrait = createPortrait(875f, 180f, 360f, 390f);
        sisterPortrait = createPortrait(45f, 195f, 330f, 370f);
        momPortrait = createPortrait(875f, 175f, 350f, 390f);
        dadPortraitImage = createPortrait(875f, 175f, 350f, 390f);

        Image dialogueBox = new Image(dialogueTexture);
        dialogueBox.setSize(980f, 420f);
        dialogueBox.setPosition(150f, 18f);
        stage.addActor(dialogueBox);

        Table dialogueContent = new Table();
        dialogueContent.setSize(850f, 170f);
        dialogueContent.setPosition(215f, 0f);
        dialogueContent.top().left();

        // Position the speaker name inside the marked nameplate area of Dialogue box.png.
        // The source-image area (115, 347) to (455, 289) is scaled to the dialogue box size.
        speakerLabel = new Label("", skin, "subtitle");
        speakerLabel.setFontScale(1.8f);
        speakerLabel.setAlignment(Align.left);
        speakerLabel.setSize(223.2f, 38.1f);
        speakerLabel.setPosition(241.5f, 210.3f);
        stage.addActor(speakerLabel);

        dialogueLabel = new Label("", skin, "subtitle");
        dialogueLabel.setWrap(true);
        dialogueLabel.setFontScale(1.8f);
        dialogueLabel.setAlignment(Align.topLeft);

        dialogueContent.add(dialogueLabel).width(840f).left().top().expandY().fillY();
        stage.addActor(dialogueContent);

        continueHint = new Label("CLICK / ENTER  to continue", skin);
        continueHint.setPosition(890f, 28f);
        stage.addActor(continueHint);

        // The black overlay is used for the final blackout.
        Pixmap blackPixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        blackPixmap.setColor(0f, 0f, 0f, 1f);
        blackPixmap.fill();
        blackTexture = new Texture(blackPixmap);
        blackPixmap.dispose();

        blackOverlay = new Image(blackTexture);
        blackOverlay.setFillParent(true);
        blackOverlay.getColor().a = 0f;
        stage.addActor(blackOverlay);

        Pixmap whitePixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        whitePixmap.setColor(1f, 1f, 1f, 1f);
        whitePixmap.fill();
        whiteTexture = new Texture(whitePixmap);
        whitePixmap.dispose();

        whiteOverlay = new Image(whiteTexture);
        whiteOverlay.setFillParent(true);
        whiteOverlay.getColor().a = 0f;
        stage.addActor(whiteOverlay);

        cameraBaseX = stage.getCamera().position.x;
        cameraBaseY = stage.getCamera().position.y;

        endingLabel = new Label("CHAPTER II\nA WORLD UNKNOWN", skin, "subtitle");
        endingLabel.setAlignment(Align.center);
        endingLabel.setFontScale(2.1f);
        endingLabel.setSize(700f, 130f);
        endingLabel.setPosition((WIDTH - 700f) / 2f, (HEIGHT - 130f) / 2f);
        endingLabel.setVisible(false);
        stage.addActor(endingLabel);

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

        backgroundMusic = Gdx.audio.newMusic(
                Gdx.files.internal("ui/Story UI/Soundtrack/Lunch Time (Rena) - Higurashi no Naku Koro ni.mp3"));
        backgroundMusic.setLooping(true);
        backgroundMusic.setVolume(0.10f);
        backgroundMusic.play();

        footstepsSound = Gdx.audio.newSound(
                Gdx.files.internal("ui/Story UI/Soundtrack/Footstep.mp3"));
        truckHornSound = Gdx.audio.newSound(
                Gdx.files.internal("ui/Story UI/sfx/Truck horn.mp3"));
        truckCrashSound = Gdx.audio.newSound(
                Gdx.files.internal("ui/Story UI/sfx/truck crash.mp3"));

        updateDialogue();
        Gdx.input.setInputProcessor(stage);
    }

    private void loadAssets() {
        roomTexture = loadTexture("ui/Story UI/Brother's_Room.png");
        cityTexture = loadTexture("ui/Story UI/Modern_City_View.png");
        kitchenTexture = loadTexture("ui/Story UI/Kitchen area.jpeg");
        truckTexture = loadTexture("ui/Story UI/upcoming truck background.jpeg");
        dialogueTexture = loadTexture("ui/Story UI/Dialogue box.png");

        brotherCasualNormal = loadTexture("ui/Story UI/MC Casual clothing/MC_Normal.png");
        brotherCasualAngry = loadTexture("ui/Story UI/MC Casual clothing/MC_Angry.png");
        brotherCasualPissed = loadTexture("ui/Story UI/MC Casual clothing/MC_Pissed.png");

        brotherSchoolNormal = loadTexture("ui/Story UI/MC in school Uniform/MC_Normal_School.png");
        brotherSchoolSpeaks = loadTexture("ui/Story UI/MC in school Uniform/MC_speaks.png");
        brotherSchoolHappy = loadTexture("ui/Story UI/MC in school Uniform/MC speak happily.png");
        brotherSchoolAngry = loadTexture("ui/Story UI/MC in school Uniform/MC speaks angry uniform.png");
        brotherSchoolSlightlyMad = loadTexture("ui/Story UI/MC in school Uniform/Slightly mad.png");
        brotherShouts = loadTexture("ui/Story UI/MC in school Uniform/Shout to save her sister.png");

        sisterCasualNormal = loadTexture("ui/Story UI/Lil sister Casual clothing/Sister_Normal_casual wear.png");
        sisterCasualAngry = loadTexture("ui/Story UI/Lil sister Casual clothing/Sister_Angry_in casual wear.png");

        sisterSchoolNormal = loadTexture("ui/Story UI/Lil sister shool uniform/Sister_Normal_School.png");
        sisterSchoolSpeaking = loadTexture("ui/Story UI/Lil sister shool uniform/SIster Speaking while wearing uniform.png");
        sisterSchoolAngry = loadTexture("ui/Story UI/Lil sister shool uniform/Sister angry in uniform.png");
        sisterSchoolSlightlyMad = loadTexture("ui/Story UI/Lil sister shool uniform/Sister slightly mad.png");
        sisterSchoolForgotGesture = loadTexture("ui/Story UI/Lil sister shool uniform/Forgotten something gesture.png");
        sisterSchoolVeryAngry = loadTexture("ui/Story UI/Lil sister shool uniform/Speaks very angrly.png");

        momNormal = loadTexture("ui/Story UI/mom.png");
        momSpeaking = loadTexture("ui/Story UI/mom speaking.png");
        dadPortrait = loadTexture("ui/Story UI/Dad.png");
    }

    private Texture loadTexture(String path) {
        Texture texture = new Texture(Gdx.files.internal(path));
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        return texture;
    }

    private Image createPortrait(float x, float y, float width, float height) {
        Image portrait = new Image(brotherCasualNormal);
        portrait.setScaling(Scaling.fit);
        portrait.setSize(width, height);
        portrait.setPosition(x, y);
        portrait.setVisible(false);
        stage.addActor(portrait);
        return portrait;
    }

    private void setPortrait(Image portrait, Texture texture) {
        portrait.setDrawable(new TextureRegionDrawable(new TextureRegion(texture)));
        portrait.setVisible(true);
    }

    private void transitionBackground(Texture texture) {
        background.clearActions();
        background.addAction(Actions.sequence(
                Actions.fadeOut(0.35f),
                Actions.run(() -> background.setDrawable(
                        new TextureRegionDrawable(new TextureRegion(texture)))),
                Actions.fadeIn(0.55f)
        ));
    }

    private void updateDialogue() {
        String currentSpeaker = speakers[dialogueIndex];
        speakerLabel.setText("PLAYER".equals(currentSpeaker) ? playerName : currentSpeaker);
        // Start each line empty; render() reveals its characters over time.
        displayedCharacters = 0f;
        dialogueLabel.setText("");

        // Scene changes follow the story's chronological order.
        if (dialogueIndex == 4) {
            transitionBackground(roomTexture);
            footstepsSound.play(0.7f);
        } else if (dialogueIndex == 8) {
            transitionBackground(kitchenTexture);
        } else if (dialogueIndex == 15) {
            transitionBackground(cityTexture);
            footstepsSound.play(0.55f);
        } else if (dialogueIndex == 26) {
            // Stop the peaceful music and let the truck horn break the silence.
            if (backgroundMusic != null) backgroundMusic.stop();
            if (truckHornSound != null) truckHornSound.play(0.03f);
        } else if (dialogueIndex == 27) {
            // The approaching danger makes the scene shake more urgently.
            triggerScreenShake(1.0f, 4.0f);
        } else if (dialogueIndex == 28) {
            // Reveal the truck as the narration explains that it has lost control.
            transitionBackground(truckTexture);
            triggerScreenShake(1.8f, 2.5f);
            background.addAction(Actions.sequence(
                    Actions.delay(0.8f),
                    Actions.scaleTo(1.08f, 1.08f, 4.0f)
            ));
        } else if (dialogueIndex == 29) {
            triggerScreenShake(0.7f, 5.5f);
        } else if (dialogueIndex == 32) {
            // Play the crash exactly when the narration describes the blinding flash.
            if (truckCrashSound != null) truckCrashSound.play(1.0f);
            whiteOverlay.clearActions();
            whiteOverlay.getColor().a = 0f;
            whiteOverlay.addAction(Actions.sequence(
                    Actions.fadeIn(0.07f),
                    Actions.delay(0.08f),
                    Actions.fadeOut(0.5f)
            ));
            triggerScreenShake(0.55f, 7.0f);
        }

        brotherPortrait.setVisible(false);
        sisterPortrait.setVisible(false);
        momPortrait.setVisible(false);
        dadPortraitImage.setVisible(false);

        // Select the matching portrait and expression for this line.
        if ("PLAYER".equals(currentSpeaker)) {
            Texture selected = brotherCasualNormal;
            if (dialogueIndex == 5) selected = brotherCasualPissed;
            else if (dialogueIndex == 7) selected = brotherCasualAngry;
            else if (dialogueIndex == 10) {
                selected = brotherCasualNormal;
            } else if (dialogueIndex == 14) {
                selected = brotherCasualAngry;
            } else if (dialogueIndex == 17 || dialogueIndex == 21 || dialogueIndex == 23) {
                selected = brotherSchoolSlightlyMad;
            } else if (dialogueIndex == 19) {
                selected = brotherSchoolAngry;
            } else if (dialogueIndex == 29) {
                selected = brotherShouts;
            }
            setPortrait(brotherPortrait, selected);
        } else if ("Ayla".equals(currentSpeaker)) {
            Texture selected = sisterCasualNormal;
            if (dialogueIndex == 4) selected = sisterCasualAngry;
            else if (dialogueIndex == 6) selected = sisterCasualAngry;
            else if (dialogueIndex == 9) selected = sisterCasualNormal;
            else if (dialogueIndex == 11) selected = sisterCasualAngry;
            else if (dialogueIndex == 16) selected = sisterSchoolSlightlyMad;
            else if (dialogueIndex == 18) selected = sisterSchoolForgotGesture;
            else if (dialogueIndex == 20 || dialogueIndex == 24) selected = sisterSchoolVeryAngry;
            else if (dialogueIndex == 22) selected = sisterSchoolAngry;
            else if (dialogueIndex == 27) selected = sisterSchoolNormal;
            setPortrait(sisterPortrait, selected);
        } else if ("Mom".equals(currentSpeaker)) {
            setPortrait(momPortrait, dialogueIndex == 8 || dialogueIndex == 12 ? momSpeaking : momNormal);
        } else if ("Dad".equals(currentSpeaker)) {
            setPortrait(dadPortraitImage, dadPortrait);
        }

        if ("Ayla".equals(currentSpeaker) && (dialogueIndex == 4 || dialogueIndex == 6 || dialogueIndex == 11 || dialogueIndex == 16 || dialogueIndex == 20 || dialogueIndex == 22 || dialogueIndex == 24)) {
            sisterPortrait.clearActions();
            sisterPortrait.setPosition(45f, 195f);
            sisterPortrait.addAction(Actions.sequence(
                    Actions.repeat(2, Actions.sequence(
                            Actions.moveBy(-6f, 0f, 0.04f),
                            Actions.moveBy(12f, 0f, 0.08f),
                            Actions.moveBy(-6f, 0f, 0.04f)
                    )),
                    Actions.run(() -> sisterPortrait.setPosition(45f, 195f))
            ));
        }

        if (dialogueIndex == 9) {
            continueHint.setText("CLICK / ENTER  to continue");
        }
        if (dialogueIndex == dialogue.length - 1) {
            continueHint.setText("CLICK / ENTER  to reveal");
        }
    }

    private void triggerScreenShake(float duration, float intensity) {
        shakeDuration = Math.max(shakeDuration, duration);
        shakeTimer = Math.max(shakeTimer, duration);
        shakeIntensity = Math.max(shakeIntensity, intensity);
    }

    private void updateScreenShake(float delta) {
        if (shakeTimer > 0f) {
            shakeTimer -= delta;
            float strength = shakeIntensity * Math.min(1f, shakeTimer / Math.max(0.001f, shakeDuration));
            stage.getCamera().position.set(
                    cameraBaseX + MathUtils.random(-strength, strength),
                    cameraBaseY + MathUtils.random(-strength, strength),
                    0f
            );
        } else {
            stage.getCamera().position.set(cameraBaseX, cameraBaseY, 0f);
            shakeDuration = 0f;
            shakeIntensity = 0f;
        }
        stage.getCamera().update();
    }

    private void beginEnding() {
        if (endingStarted) return;
        endingStarted = true;
        blackOverlay.addAction(Actions.sequence(
                Actions.delay(1.8f),
                Actions.fadeIn(2.0f),
                Actions.run(() -> {
                    endingLabel.setVisible(true);
                    endingReady = true;
                }),
                // Automatically begin the isekai chapter after the blackout title card.
                Actions.delay(1.6f),
                Actions.run(() -> transitionToForest = true)
        ));
    }

    private void returnToTitle() {
        game.setScreen(new TitleScreen(game));
        dispose();
    }

    private void revealFullDialogue() {
        displayedCharacters = dialogue[dialogueIndex].length();
        dialogueLabel.setText(dialogue[dialogueIndex]);
        if (dialogueIndex == dialogue.length - 1) {
            continueHint.setText("");
            beginEnding();
        }
    }

    private void updateTypewriter(float delta) {
        if (displayedCharacters >= dialogue[dialogueIndex].length()) return;

        displayedCharacters += TYPEWRITER_SPEED * delta;
        int visibleCount = Math.min(dialogue[dialogueIndex].length(), (int) displayedCharacters);
        dialogueLabel.setText(dialogue[dialogueIndex].substring(0, visibleCount));

        // Start the ending only after the final line has finished typing.
        if (visibleCount >= dialogue[dialogueIndex].length()
                && dialogueIndex == dialogue.length - 1) {
            continueHint.setText("");
            beginEnding();
        }
    }

    private void advanceDialogue() {
        if (displayedCharacters < dialogue[dialogueIndex].length()) {
            // First press reveals the complete current line; the next press advances.
            revealFullDialogue();
            return;
        }
        if (endingStarted) {
            if (endingReady) transitionToForest = true;
            return;
        }
        if (dialogueIndex >= dialogue.length - 1) return;
        dialogueIndex++;
        updateDialogue();
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        if (Gdx.input.justTouched()
                || Gdx.input.isKeyJustPressed(Input.Keys.ENTER)
                || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            advanceDialogue();
        }

        updateTypewriter(delta);
        stage.act(delta);
        updateScreenShake(delta);
        stage.draw();

        // Change screens only after the current Stage has finished its frame.
        // Disposing it from inside a Scene2D action can crash during stage.act().
        if (transitionToForest) {
            transitionToForest = false;
            game.setScreen(new ForestRescueScreen(game, playerName));
            dispose();
            return;
        }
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

        disposeTexture(roomTexture);
        disposeTexture(cityTexture);
        disposeTexture(kitchenTexture);
        disposeTexture(truckTexture);
        disposeTexture(dialogueTexture);

        disposeTexture(brotherCasualNormal);
        disposeTexture(brotherCasualAngry);
        disposeTexture(brotherCasualPissed);
        disposeTexture(brotherSchoolNormal);
        disposeTexture(brotherSchoolSpeaks);
        disposeTexture(brotherSchoolHappy);
        disposeTexture(brotherSchoolAngry);
        disposeTexture(brotherSchoolSlightlyMad);
        disposeTexture(brotherShouts);

        disposeTexture(sisterCasualNormal);
        disposeTexture(sisterCasualAngry);
        disposeTexture(sisterSchoolNormal);
        disposeTexture(sisterSchoolSpeaking);
        disposeTexture(sisterSchoolAngry);
        disposeTexture(sisterSchoolSlightlyMad);
        disposeTexture(sisterSchoolForgotGesture);
        disposeTexture(sisterSchoolVeryAngry);

        disposeTexture(momNormal);
        disposeTexture(momSpeaking);
        disposeTexture(dadPortrait);
        disposeTexture(blackTexture);
        disposeTexture(whiteTexture);

        if (backgroundMusic != null) {
            backgroundMusic.stop();
            backgroundMusic.dispose();
            backgroundMusic = null;
        }
        if (footstepsSound != null) {
            footstepsSound.dispose();
            footstepsSound = null;
        }
        if (truckHornSound != null) {
            truckHornSound.dispose();
            truckHornSound = null;
        }
        if (truckCrashSound != null) {
            truckCrashSound.dispose();
            truckCrashSound = null;
        }

        stage = null;
        skin = null;
    }

    private void disposeTexture(Texture texture) {
        if (texture != null) texture.dispose();
    }
}
