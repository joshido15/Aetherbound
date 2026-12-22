package io.github.some_example_name;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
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
    private Texture dialogueTexture;
    private Texture brotherTexture;
    private Texture sisterTexture;

    private int dialogueIndex;

    private final String[] speakers = {
        "Narration", "Ayla", " " , "Ayla", " " 
    };

    private final String[] dialogue = {
        "Another ordinary morning...",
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
        dialogueTexture = loadTexture("ui/Story UI/Dialogue_box.png");
        brotherTexture = loadTexture("ui/Story UI/MC_Normal.png");
        sisterTexture = loadTexture("ui/Story UI/Sister_Angry.png");

        Image background = new Image(roomTexture);
        background.setFillParent(true);
        stage.addActor(background);

        Image brother = new Image(brotherTexture);
        brother.setScaling(Scaling.fit);
        brother.setSize(360f, 390f);
        brother.setPosition(80f, 230f);
        stage.addActor(brother);

        Image sister = new Image(sisterTexture);
        sister.setScaling(Scaling.fit);
        sister.setSize(330f, 370f);
        sister.setPosition(875f, 245f);
        stage.addActor(sister);

        Image dialogueBox = new Image(dialogueTexture);
        dialogueBox.setSize(1160f, 298f);
        dialogueBox.setPosition(60f, 18f);
        stage.addActor(dialogueBox);

        Table dialogueContent = new Table();
        dialogueContent.setSize(1050f, 205f);
        dialogueContent.setPosition(115f, 60f);
        dialogueContent.top().left();

        Label speakerLabel = new Label("", skin, "subtitle");
        speakerLabel.setName("speaker");
        Label dialogueLabel = new Label("", skin);
        dialogueLabel.setName("dialogue");
        dialogueLabel.setWrap(true);
        dialogueLabel.setAlignment(Align.topLeft);

        dialogueContent.add(speakerLabel).left().padBottom(12f).row();
        dialogueContent.add(dialogueLabel).width(1030f).left().top().expandY().fillY();
        stage.addActor(dialogueContent);

        Label hint = new Label("CLICK / ENTER  to continue", skin);
        hint.setPosition(875f, 28f);
        stage.addActor(hint);

        updateDialogue();
        Gdx.input.setInputProcessor(stage);
    }

    private Texture loadTexture(String path) {
        Texture texture = new Texture(Gdx.files.internal(path));
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        return texture;
    }

    private void updateDialogue() {
        Table content = stage.getRoot().findActor("dialogueContent");
        // The labels are found by their stable actor names.
        Label speaker = stage.getRoot().findActor("speaker");
        Label line = stage.getRoot().findActor("dialogue");
        if (speaker != null && line != null) {
            String currentSpeaker = speakers[dialogueIndex];
            speaker.setText(currentSpeaker.trim().isEmpty() ? playerName : currentSpeaker);
            String currentLine = dialogue[dialogueIndex];
            if (dialogueIndex == 2 || dialogueIndex == 4) {
                currentLine = currentLine.replace("I'm", "I'm");
            }
            line.setText(currentLine);
        }
    }

    private void advanceDialogue() {
        dialogueIndex++;
        if (dialogueIndex >= dialogue.length) {
            // Scene 1 ends here for now. The future kitchen scene will be
            // inserted before the school departure and accident scenes.
            game.setScreen(new FirstScreen());
            dispose();
            return;
        }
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
        if (dialogueTexture != null) dialogueTexture.dispose();
        if (brotherTexture != null) brotherTexture.dispose();
        if (sisterTexture != null) sisterTexture.dispose();
        stage = null;
        skin = null;
    }
}
