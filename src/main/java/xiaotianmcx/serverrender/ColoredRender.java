package xiaotianmcx.serverrender;

import net.minecraft.util.ColorRGBA;

public interface ColoredRender extends ServerRender {
    ColorRGBA getColor();

    void setColor(ColorRGBA color);
}
