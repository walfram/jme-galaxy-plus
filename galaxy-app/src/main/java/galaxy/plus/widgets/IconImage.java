package galaxy.plus.widgets;

import com.jme3.asset.AssetManager;
import com.jme3.asset.TextureKey;
import com.jme3.texture.Image;
import com.jme3.texture.Texture;
import com.jme3.texture.Texture2D;
import com.jme3.texture.image.ImageRaster;
import com.jme3.util.BufferUtils;

/**
 * One of the images in the folder "icons". The drawings fill less than half of them, so only the middle is used.
 *
 * @param name of the file, without its ending
 */
public record IconImage(String name) {

	public Texture texture(AssetManager assets) {
		Image whole = assets.loadTexture(new TextureKey("icons/%s.png".formatted(name))).getImage();
		Texture2D texture = new Texture2D(middle(whole));
		// smooth although it is shown much smaller
		texture.setMinFilter(Texture.MinFilter.Trilinear);
		return texture;
	}

	private Image middle(Image whole) {
		int width = whole.getWidth() / 2;
		int height = whole.getHeight() / 2;
		Image middle = new Image(Image.Format.RGBA8, width, height, BufferUtils.createByteBuffer(width * height * 4), whole.getColorSpace());
		ImageRaster from = ImageRaster.create(whole);
		ImageRaster to = ImageRaster.create(middle);
		for (int x = 0; x < width; x++) {
			for (int y = 0; y < height; y++) {
				to.setPixel(x, y, from.getPixel(x + width / 2, y + height / 2));
			}
		}
		return middle;
	}
}
