package cn.gcte.xts.api.section.v0;

import cn.gcte.xts.api.section.v0.impl.SphereSection;
import com.mojang.serialization.MapCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public interface Section extends Comparable<Section> {
    String name();

    ResourceKey<Level> dimension();

    int priority();

    boolean renderInWorld();

    ColorRGBA renderColor();

    void setRenderInWorld(boolean renderInWorld);

    void setRenderColor(ColorRGBA renderColor);

    boolean contains(double x, double y, double z, ResourceKey<Level> dimension);

    boolean hasPublicArea(Section other);

    MapCodec<? extends Section> codec();

    default int compareTo(@NotNull Section other) {
        return Integer.compare(this.priority(), other.priority());
    }
}
