package cn.gcte.xts.api.section.v0.impl;

import cn.gcte.xts.api.section.v0.Section;
import cn.gcte.xts.compat.IdentifierCompat;
import cn.gcte.xts.features.section.SectionSavedData;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ColorRGBA;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@SuppressWarnings("unused")
public class AABBSection implements Section {

    public static final ResourceKey<Level> OVERWORLD = ResourceKey.create(
            Registries.DIMENSION,
            IdentifierCompat.of("minecraft", "overworld")
    );

    public static final ColorRGBA DEFAULT_COLOR = new ColorRGBA(0xffffffff);

    public static final MapCodec<AABBSection> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Codec.STRING.fieldOf("name").forGetter(AABBSection::name),
            Codec.INT.fieldOf("priority").forGetter(AABBSection::priority),
            Vec3.CODEC.fieldOf("min").forGetter(s -> new Vec3(s.section.minX, s.section.minY, s.section.minZ)),
            Vec3.CODEC.fieldOf("max").forGetter(s -> new Vec3(s.section.maxX, s.section.maxY, s.section.maxZ)),
            ResourceKey.codec(Registries.DIMENSION).optionalFieldOf("dimension", OVERWORLD).forGetter(AABBSection::dimension),
            Codec.BOOL.optionalFieldOf("renderInWorld", false).forGetter(AABBSection::renderInWorld),
            ColorRGBA.CODEC.optionalFieldOf("renderColor", DEFAULT_COLOR).forGetter(AABBSection::renderColor)
    ).apply(inst, (name, priority, min, max, dim, renderInWorld, renderColor) ->
            new AABBSection(name, priority, new AABB(min, max), dim, renderInWorld, renderColor)
    ));

    private final String name;
    private final int priority;
    private final AABB section;
    private final ResourceKey<Level> dimension;
    private boolean renderInWorld;
    private ColorRGBA renderColor;

    public AABBSection(String name, int priority, @NotNull AABB section,
                       @NotNull ResourceKey<Level> dimension,
                       boolean renderInWorld, @Nullable ColorRGBA renderColor) {
        this.name = name;
        this.priority = priority;
        this.section = section;
        this.dimension = dimension;
        this.renderInWorld = renderInWorld;
        this.renderColor = renderColor == null ? DEFAULT_COLOR : renderColor;
    }

    protected AABBSection(String name, @NotNull AABB section, @NotNull ResourceKey<Level> dimension) {
        this(name, 0, section, dimension, false, DEFAULT_COLOR);
    }

    public AABB section() {
        return section;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public int priority() {
        return priority;
    }

    @Override
    public @NotNull ResourceKey<Level> dimension() {
        return dimension;
    }

    @Override
    public boolean renderInWorld() {
        return renderInWorld;
    }

    @Override
    public ColorRGBA renderColor() {
        return renderColor;
    }

    @Override
    public void setRenderInWorld(boolean renderInWorld) {
        this.renderInWorld = renderInWorld;
    }

    @Override
    public void setRenderColor(ColorRGBA renderColor) {
        this.renderColor = renderColor;
    }

    @Override
    public boolean contains(double x, double y, double z, ResourceKey<Level> dimension) {
        return dimension().equals(dimension) && section.contains(x, y, z);
    }

    @Override
    public boolean hasPublicArea(Section other) {
        if (other == null || !dimension().equals(other.dimension())) return false;
        if (other instanceof AABBSection o) {
            return section.intersects(o.section());
        }
        if (other instanceof SphereSection o) {
            Vec3 c = o.center();
            double nx = Mth.clamp(c.x, section.minX, section.maxX);
            double ny = Mth.clamp(c.y, section.minY, section.maxY);
            double nz = Mth.clamp(c.z, section.minZ, section.maxZ);
            double dx = c.x - nx;
            double dy = c.y - ny;
            double dz = c.z - nz;
            return dx * dx + dy * dy + dz * dz <= o.radius() * o.radius();
        }
        return false;
    }

    @Override
    public MapCodec<AABBSection> codec() {
        return CODEC;
    }
}