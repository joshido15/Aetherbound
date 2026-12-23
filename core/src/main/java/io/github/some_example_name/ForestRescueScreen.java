package io.github.some_example_name;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import com.badlogic.gdx.utils.viewport.FitViewport;

/** The forest encounter immediately following the modern-world accident. */
public class ForestRescueScreen extends ScreenAdapter {

    private static final float WIDTH = 1280f;
    private static final float HEIGHT = 720f;
    private static final float TYPEWRITER_SPEED = 42f;

    private final Game game;
    private final String playerName;

    private Stage stage;
    private Skin skin;
    private Texture forestTexture, dialogueTexture;
    private Texture brotherNormalTexture, brotherAlertTexture, brotherConfusedTexture;
    private Texture brotherSurprisedTexture, brotherWorriedTexture, brotherDefensiveTexture;
    private Texture brotherExhaustedTexture, brotherRelievedTexture, brotherFightingTexture, brotherInjuredTexture;
    private Texture goblinTexture, xygTexture, blackTexture;

    private Image brotherPortrait, goblinPortrait, anonymousPortrait, blackOverlay;
    private Label speakerLabel, dialogueLabel, continueHint, endingLabel;
    private TextButton backToTitleButton;

    private int dialogueIndex;
    private float displayedCharacters;
    private boolean introFadeComplete;
    private boolean endingStarted;
    private float shakeTimer, shakeDuration, shakeIntensity;
    private float cameraBaseX, cameraBaseY;

    private final String[] speakers = {
        "", "Narration", "PLAYER", "Narration", "PLAYER", "PLAYER", "Narration",
        "PLAYER", "PLAYER", "PLAYER", "Narration", "PLAYER", "PLAYER", "PLAYER",
        "Narration", "PLAYER", "Narration", "PLAYER", "Narration", "PLAYER",
        "PLAYER", "PLAYER", "PLAYER", "Narration", "PLAYER", "PLAYER", "Narration",
        "PLAYER", "Narration", "PLAYER", "Narration", "PLAYER", "Narration",
        "PLAYER", "Narration", "PLAYER", "Narration", "Narration", "PLAYER",
        "Narration", "Narration", "PLAYER", "Narration", "Narration", "PLAYER",
        "Narration", "Narration", "Narration", "Narration", "Narration", "Narration",
        "PLAYER", "Narration", "Narration"
    };

    private final String[] dialogue = {
        "",
        "The first thing he notices is the cold.",
        "...Ugh...",
        "The brother slowly opens his eyes. He finds himself lying on unfamiliar grass beneath a canopy of enormous trees. He slowly sits up and looks around.",
        "Where... am I?",
        "This isn't...",
        "Suddenly, he notices someone lying a short distance away.",
        "...Huh?",
        "Wait...",
        "Ayla?!",
        "He rushes toward her.",
        "Hey! Ayla! Wake up!",
        "Come on, this isn't funny!",
        "Ayla...?",
        "He checks whether she is breathing. She is alive.",
        "...You're breathing.",
        "He exhales in relief.",
        "Thank goodness...",
        "His expression slowly changes as fragments of his memory return.",
        "The road...",
        "That truck...",
        "...The accident.",
        "What the hell happened to us?",
        "Suddenly, rustling comes from nearby bushes.",
        "...Huh?",
        "Who's there?",
        "A small, strange humanoid creature emerges from the bushes.",
        "What... is that thing?",
        "Another creature appears. Then another.",
        "Wait... are those—",
        "The creatures begin approaching.",
        "Stay back!",
        "He looks around desperately and notices a fallen branch.",
        "Great... just great.",
        "He picks it up and positions himself between the creatures and Ayla.",
        "I don't know what you things are, but you're not getting near her!",
        "The goblins surround him. He swings the branch wildly, trying to keep them away from Ayla.",
        "One of the goblins suddenly lunges and strikes him with a crude stone spear.",
        "Agh—!",
        "His leg gives way. He stumbles and falls, unable to stand properly.",
        "Another goblin turns away from him and approaches Ayla, who is still unconscious.",
        "No...! Stay away from her!",
        "He tries to move toward her, but his injured leg refuses to support him.",
        "He tries to stand. He can't. The goblin raises a heavy wooden club over Ayla.",
        "Somebody! Anybody! Please! Somebody help us!",
        "A sudden rustle comes from the bushes.",
        "Before the goblins can react, a mysterious human figure emerges from the forest.",
        "The stranger moves with remarkable speed and skill, swiftly defeating the goblins one after another.",
        "The remaining creatures scatter into the forest.",
        "Relief washes over him. Ayla is safe.",
        "But his vision begins to blur. His injury and exhaustion finally catch up with him.",
        "W-Wait...!",
        "The stranger approaches, but the brother can no longer make out the figure's face.",
        "The last thing he sees is the stranger reaching toward him. Then, everything goes black."
    };

    public ForestRescueScreen(Game game, String playerName) {
        this.game = game;
        this.playerName = playerName;
    }

    @Override
    public void show() {
        stage = new Stage(new FitViewport(WIDTH, HEIGHT));
        skin = new Skin(Gdx.files.internal("ui/uiskin.json"));
        loadAssets();

        Image background = new Image(forestTexture);
        background.setFillParent(true);
        background.setScaling(Scaling.stretch);
        stage.addActor(background);

        brotherPortrait = createImage(875f, 170f, 360f, 390f);
        goblinPortrait = createImage(470f, 180f, 280f, 380f);
        anonymousPortrait = createImage(65f, 130f, 390f, 470f);

        Image dialogueBox = new Image(dialogueTexture);
        dialogueBox.setSize(980f, 420f);
        dialogueBox.setPosition(150f, 18f);
        stage.addActor(dialogueBox);

        speakerLabel = new Label("", skin, "subtitle");
        speakerLabel.setFontScale(1.8f);
        speakerLabel.setAlignment(Align.left);
        speakerLabel.setSize(223.2f, 38.1f);
        speakerLabel.setPosition(241.5f, 210.3f);
        stage.addActor(speakerLabel);

        Table dialogueContent = new Table();
        dialogueContent.setSize(850f, 170f);
        dialogueContent.setPosition(215f, 0f);
        dialogueContent.top().left();
        dialogueLabel = new Label("", skin, "subtitle");
        dialogueLabel.setWrap(true);
        dialogueLabel.setFontScale(1.8f);
        dialogueLabel.setAlignment(Align.topLeft);
        dialogueContent.add(dialogueLabel).width(840f).left().top().expandY().fillY();
        stage.addActor(dialogueContent);

        continueHint = new Label("CLICK / ENTER  to continue", skin);
        continueHint.setPosition(890f, 28f);
        stage.addActor(continueHint);

        Pixmap blackPixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        blackPixmap.setColor(0f, 0f, 0f, 1f);
        blackPixmap.fill();
        blackTexture = new Texture(blackPixmap);
        blackPixmap.dispose();

        blackOverlay = new Image(blackTexture);
        blackOverlay.setFillParent(true);
        blackOverlay.getColor().a = 1f;
        stage.addActor(blackOverlay);

        endingLabel = new Label("CHAPTER II\\nTHE STRANGER'S COTTAGE", skin, "subtitle");
        endingLabel.setAlignment(Align.center);
        endingLabel.setFontScale(2.1f);
        endingLabel.setSize(900f, 180f);
        endingLabel.setPosition((WIDTH - 900f) / 2f, (HEIGHT - 180f) / 2f);
        endingLabel.setVisible(false);
        stage.addActor(endingLabel);

        backToTitleButton = new TextButton("BACK TO TITLE", skin);
        backToTitleButton.setSize(260f, 62f);
        backToTitleButton.setPosition((WIDTH - 260f) / 2f, 145f);
        backToTitleButton.setVisible(false);
        backToTitleButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                game.setScreen(new TitleScreen(game));
            }
        });
        stage.addActor(backToTitleButton);

        cameraBaseX = stage.getCamera().position.x;
        cameraBaseY = stage.getCamera().position.y;

        updateDialogue();
        blackOverlay.addAction(Actions.sequence(
                Actions.fadeOut(2.2f),
                Actions.run(() -> {
                    introFadeComplete = true;
                    dialogueIndex = 1;
                    updateDialogue();
                })
        ));
        Gdx.input.setInputProcessor(stage);
    }

    private void loadAssets() {
        forestTexture = loadTexture("ui/Story UI/Forest.jpeg");
        dialogueTexture = loadTexture("ui/Story UI/Dialogue box.png");
        brotherNormalTexture = loadTexture("ui/Story UI/MC in school Uniform/MC_Normal_School.png");
        brotherAlertTexture = loadTexture("ui/Story UI/MC in school Uniform/Alert.png");
        brotherConfusedTexture = loadTexture("ui/Story UI/MC in school Uniform/Confused 1.png");
        brotherSurprisedTexture = loadTexture("ui/Story UI/MC in school Uniform/Surprised.png");
        brotherWorriedTexture = loadTexture("ui/Story UI/MC in school Uniform/Worried.png");
        brotherDefensiveTexture = loadTexture("ui/Story UI/MC in school Uniform/defensive.png");
        brotherExhaustedTexture = loadTexture("ui/Story UI/MC in school Uniform/exausted.png");
        brotherRelievedTexture = loadTexture("ui/Story UI/MC in school Uniform/relieved.png");
        brotherFightingTexture = loadTexture("ui/Story UI/MC in school Uniform/fighting stance pose.png");
        brotherInjuredTexture = loadTexture("ui/Story UI/MC in school Uniform/injured.png");
        goblinTexture = loadTexture("ui/Story UI/Enemy/Goblin.png");
        xygTexture = loadTexture("ui/Story UI/Master Xyg/Master xyg in fight stance.png");
    }

    private Texture loadTexture(String path) {
        Texture texture = new Texture(Gdx.files.internal(path));
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        return texture;
    }

    private Image createImage(float x, float y, float width, float height) {
        Image image = new Image(brotherNormalTexture);
        image.setScaling(Scaling.fit);
        image.setSize(width, height);
        image.setPosition(x, y);
        image.setVisible(false);
        stage.addActor(image);
        return image;
    }

    private void setImage(Image image, Texture texture) {
        image.setDrawable(new TextureRegionDrawable(new TextureRegion(texture)));
        image.setVisible(true);
        image.getColor().a = 1f;
    }

    private void updateDialogue() {
        String speaker = speakers[dialogueIndex];
        speakerLabel.setText("PLAYER".equals(speaker) ? playerName : speaker);
        displayedCharacters = 0f;
        dialogueLabel.setText("");

        brotherPortrait.setVisible(false);
        goblinPortrait.setVisible(false);
        anonymousPortrait.setVisible(false);

        if ("PLAYER".equals(speaker)) {
            Texture expression = dialogueIndex >= 38 ? brotherInjuredTexture : brotherNormalTexture;
            switch (dialogueIndex) {
                case 2: expression = brotherExhaustedTexture; break;
                case 4: case 5: case 7: case 8: case 19: case 20: case 21: case 24:
                    expression = brotherConfusedTexture; break;
                case 9: case 11: case 12: case 13: case 49: expression = brotherWorriedTexture; break;
                case 15: case 17: expression = brotherRelievedTexture; break;
                case 27: case 29: expression = brotherSurprisedTexture; break;
                case 25: expression = brotherAlertTexture; break;
                case 31: case 33: expression = brotherDefensiveTexture; break;
                case 35: case 36: expression = brotherFightingTexture; break;
                default:
                    // Keep the injured expression for every player line after the goblin strike.
                    if (dialogueIndex < 38) expression = brotherNormalTexture;
                    break;
            }
            setImage(brotherPortrait, expression);
        }

        if (dialogueIndex >= 26 && dialogueIndex <= 48) setImage(goblinPortrait, goblinTexture);
        if (dialogueIndex >= 46 && dialogueIndex <= 52) {
            setImage(anonymousPortrait, xygTexture);
            // Preserve the source image's transparent outline, but render every
            // visible pixel pure black so the rescuer remains unrecognizable.
            anonymousPortrait.setColor(0f, 0f, 0f, 1f);
            if (dialogueIndex == 46) {
                anonymousPortrait.getColor().a = 0f;
                anonymousPortrait.addAction(Actions.fadeIn(0.7f));
            }
        }

        if (dialogueIndex == 23 || dialogueIndex == 26) triggerScreenShake(0.35f, 2.0f);
        if (dialogueIndex == 28 || dialogueIndex == 30 || dialogueIndex == 35) triggerScreenShake(0.25f, 2.5f);
        if (dialogueIndex == 38) triggerScreenShake(0.65f, 6.0f);
        if (dialogueIndex == 40 || dialogueIndex == 43) triggerScreenShake(0.35f, 3.0f);
        if (dialogueIndex == 44) triggerScreenShake(0.5f, 2.5f);
        if (dialogueIndex == 47) triggerScreenShake(0.8f, 5.0f);
        if (dialogueIndex == 48) {
            triggerScreenShake(0.8f, 5.0f);
            goblinPortrait.clearActions();
            goblinPortrait.addAction(Actions.sequence(
                    Actions.fadeOut(0.45f),
                    Actions.run(() -> goblinPortrait.setVisible(false))
            ));
        }
        if (dialogueIndex == dialogue.length - 1) continueHint.setText("CLICK / ENTER  to reveal");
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
            stage.getCamera().position.set(cameraBaseX + MathUtils.random(-strength, strength),
                    cameraBaseY + MathUtils.random(-strength, strength), 0f);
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
        continueHint.setText("");
        // Fade to the chapter card and leave it displayed. Do not replace the
        // screen or dispose the game when this chapter finishes.
        blackOverlay.addAction(Actions.sequence(
                Actions.delay(1.0f),
                Actions.fadeIn(1.5f),
                Actions.run(() -> {
                    endingLabel.setVisible(true);
                    backToTitleButton.setVisible(true);
                })
        ));
    }

    private void revealFullDialogue() {
        displayedCharacters = dialogue[dialogueIndex].length();
        dialogueLabel.setText(dialogue[dialogueIndex]);
        if (dialogueIndex == dialogue.length - 1) beginEnding();
    }

    private void updateTypewriter(float delta) {
        if (!introFadeComplete || displayedCharacters >= dialogue[dialogueIndex].length()) return;
        displayedCharacters += TYPEWRITER_SPEED * delta;
        int visibleCount = Math.min(dialogue[dialogueIndex].length(), (int) displayedCharacters);
        dialogueLabel.setText(dialogue[dialogueIndex].substring(0, visibleCount));
        if (visibleCount >= dialogue[dialogueIndex].length() && dialogueIndex == dialogue.length - 1) beginEnding();
    }

    private void advanceDialogue() {
        if (!introFadeComplete || endingStarted) return;
        if (displayedCharacters < dialogue[dialogueIndex].length()) {
            revealFullDialogue();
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
        if (!endingStarted && (Gdx.input.justTouched()
                || Gdx.input.isKeyJustPressed(Input.Keys.ENTER)
                || Gdx.input.isKeyJustPressed(Input.Keys.SPACE))) advanceDialogue();
        updateTypewriter(delta);
        stage.act(delta);
        updateScreenShake(delta);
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
        disposeTexture(forestTexture); disposeTexture(dialogueTexture);
        disposeTexture(brotherNormalTexture); disposeTexture(brotherAlertTexture);
        disposeTexture(brotherConfusedTexture); disposeTexture(brotherSurprisedTexture);
        disposeTexture(brotherWorriedTexture); disposeTexture(brotherDefensiveTexture);
        disposeTexture(brotherExhaustedTexture); disposeTexture(brotherRelievedTexture);
        disposeTexture(brotherFightingTexture); disposeTexture(brotherInjuredTexture); disposeTexture(goblinTexture);
        disposeTexture(xygTexture); disposeTexture(blackTexture);
        stage = null;
        skin = null;
    }

    private void disposeTexture(Texture texture) {
        if (texture != null) texture.dispose();
    }
}
