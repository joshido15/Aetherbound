package io.github.some_example_name;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import com.badlogic.gdx.utils.viewport.FitViewport;

/** Chapter II: the brother wakes in Master Xyg's cottage. */
public class CottageAwakeningScreen extends ScreenAdapter {
    private static final float WIDTH = 1280f, HEIGHT = 720f;
    private static final float TYPEWRITER_SPEED = 42f;
    private final Game game;
    private final String playerName;
    private Stage stage;
    private Skin skin;
    private Texture dialogueTexture, brotherTexture, aylaTexture, xygTexture, blackTexture;
    private Image brotherPortrait, aylaPortrait, xygPortrait, blackOverlay;
    private Label speakerLabel, dialogueLabel, continueHint, chapterLabel;
    private int index;
    private float shown;
    private boolean transitioning;

    private final String[] speakers = {
        "Narration", "PLAYER", "Narration", "PLAYER", "Master Xyg",
        "PLAYER", "Master Xyg", "PLAYER", "Master Xyg", "PLAYER",
        "Master Xyg", "PLAYER", "Master Xyg", "PLAYER", "Master Xyg", "PLAYER",
        "Master Xyg", "PLAYER", "Master Xyg", "PLAYER", "Master Xyg", "Narration", "PLAYER"
    };
    private final String[] lines = {
        "Warm light slips through the curtains. The smell of herbs and old wood fills the quiet room.",
        "...Where am I?",
        "He slowly opens his eyes. His injuries have been treated, and he is lying in an unfamiliar bed.",
        "Ayla!",
        "Easy now. She's here. She's alive.",
        "Ayla...?",
        "She's resting beside you. Her breathing is steady, but she has not awakened.",
        "What happened to us? Where are we?",
        "You're in my cottage, deep within the forest. I found you both after the goblins fled.",
        "Who are you?",
        "Master Xyg. And I suspect you have many questions.",
        "I don't care about that. I need to know what's wrong with my sister.",
        "Her body lives, but her consciousness is beyond the waking world. This condition is called the Veilbound Slumber.",
        "There is a way to bring her back, isn't there?",
        "There may be. A rare phenomenon known as the Waking Bloom can restore those lost to the Slumber.",
        "Then tell me where it is. I'll find it.",
        "It grows somewhere beyond the safer parts of this forest. The journey is dangerous, especially for someone still wounded.",
        "I don't care how dangerous it is. I'm not leaving her here.",
        "You need time to recover. I can keep her safe with a protective ward, but it will weaken if I leave this cottage for long.",
        "So you can't come with me...",
        "Not without putting her protection at risk. When you are ready, I will teach you what you need to survive out there.",
        "He looks at Ayla again. He had failed to protect her once. He refuses to give up on her now.",
        "Then teach me. I'll bring the Waking Bloom back."
    };

    public CottageAwakeningScreen(Game game, String playerName) {
        this.game = game;
        this.playerName = playerName;
    }

    @Override public void show() {
        stage = new Stage(new FitViewport(WIDTH, HEIGHT));
        skin = new Skin(Gdx.files.internal("ui/uiskin.json"));
        dialogueTexture = load("ui/Story UI/Dialogue box.png");
        brotherTexture = load("ui/Story UI/MC in school Uniform/MC_Normal_School.png");
        aylaTexture = load("ui/Story UI/Lil sister shool uniform/Sister_Normal_School.png");
        xygTexture = load("ui/Story UI/Master Xyg/Master xyg in fight stance.png");

        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(0.12f, 0.10f, 0.09f, 1f);
        pixmap.fill();
        blackTexture = new Texture(pixmap);
        pixmap.dispose();

        Image room = new Image(blackTexture);
        room.setFillParent(true);
        room.setScaling(Scaling.stretch);
        stage.addActor(room);

        aylaPortrait = portrait(35f, 170f, 330f, 390f, aylaTexture);
        brotherPortrait = portrait(875f, 170f, 360f, 390f, brotherTexture);
        xygPortrait = portrait(825f, 130f, 390f, 470f, xygTexture);

        Image box = new Image(dialogueTexture);
        box.setSize(980f, 420f);
        box.setPosition(150f, 18f);
        stage.addActor(box);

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
        dialogueLabel.setSize(840f, 170f);
        dialogueLabel.setPosition(215f, 0f);
        stage.addActor(dialogueLabel);

        continueHint = new Label("CLICK / ENTER  to continue", skin);
        continueHint.setPosition(890f, 28f);
        stage.addActor(continueHint);

        chapterLabel = new Label("CHAPTER II\\nTHE STRANGER'S COTTAGE", skin, "subtitle");
        chapterLabel.setAlignment(Align.center);
        chapterLabel.setFontScale(2.1f);
        chapterLabel.setSize(900f, 180f);
        chapterLabel.setPosition(190f, 270f);
        chapterLabel.setVisible(false);
        stage.addActor(chapterLabel);

        blackOverlay = new Image(blackTexture);
        blackOverlay.setFillParent(true);
        blackOverlay.getColor().a = 0f;
        stage.addActor(blackOverlay);

        updateLine();
        Gdx.input.setInputProcessor(stage);
    }

    private Texture load(String path) {
        Texture t = new Texture(Gdx.files.internal(path));
        t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        return t;
    }

    private Image portrait(float x, float y, float w, float h, Texture texture) {
        Image image = new Image(new TextureRegionDrawable(new TextureRegion(texture)));
        image.setScaling(Scaling.fit);
        image.setSize(w, h);
        image.setPosition(x, y);
        image.setVisible(false);
        stage.addActor(image);
        return image;
    }

    private void updateLine() {
        String speaker = speakers[index];
        speakerLabel.setText("PLAYER".equals(speaker) ? playerName : speaker);
        shown = 0f;
        dialogueLabel.setText("");
        brotherPortrait.setVisible("PLAYER".equals(speaker));
        xygPortrait.setVisible("Master Xyg".equals(speaker));
        // Ayla remains visible as a silent presence throughout the cottage scene.
        aylaPortrait.setVisible(index >= 3);
    }

    private void advance() {
        if (transitioning) return;
        if (shown < lines[index].length()) {
            shown = lines[index].length();
            dialogueLabel.setText(lines[index]);
            return;
        }
        if (index == lines.length - 1) {
            continueHint.setText("END OF CHAPTER II");
            return;
        }
        index++;
        updateLine();
    }

    @Override public void render(float delta) {
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        if (!transitioning && (Gdx.input.justTouched()
                || Gdx.input.isKeyJustPressed(Input.Keys.ENTER)
                || Gdx.input.isKeyJustPressed(Input.Keys.SPACE))) advance();
        if (!transitioning && shown < lines[index].length()) {
            shown = Math.min(lines[index].length(), shown + TYPEWRITER_SPEED * delta);
            dialogueLabel.setText(lines[index].substring(0, (int) shown));
        }
        stage.act(delta);
        stage.draw();
    }

    @Override public void resize(int width, int height) {
        if (stage != null) stage.getViewport().update(width, height, true);
    }

    @Override public void hide() { Gdx.input.setInputProcessor(null); }

    @Override public void dispose() {
        if (stage != null) stage.dispose();
        if (skin != null) skin.dispose();
        if (dialogueTexture != null) dialogueTexture.dispose();
        if (brotherTexture != null) brotherTexture.dispose();
        if (aylaTexture != null) aylaTexture.dispose();
        if (xygTexture != null) xygTexture.dispose();
        if (blackTexture != null) blackTexture.dispose();
        stage = null;
        skin = null;
    }
}
