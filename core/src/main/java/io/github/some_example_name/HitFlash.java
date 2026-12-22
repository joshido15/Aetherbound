package io.github.some_example_name;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;

/** Creates a white sprite sheet while preserving the source alpha channel. */
public final class HitFlash {
    private HitFlash() {
    }

    public static Texture createWhiteAlphaTexture(String path) {
        Pixmap source = new Pixmap(Gdx.files.internal(path));
        Pixmap white = new Pixmap(source.getWidth(), source.getHeight(),
                Pixmap.Format.RGBA8888);

        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                int alpha = source.getPixel(x, y) & 0x000000ff;
                white.drawPixel(x, y, 0xffffff00 | alpha);
            }
        }

        Texture texture = new Texture(white);
        texture.setFilter(Texture.TextureFilter.Nearest,
                Texture.TextureFilter.Nearest);
        source.dispose();
        white.dispose();
        return texture;
    }
}
