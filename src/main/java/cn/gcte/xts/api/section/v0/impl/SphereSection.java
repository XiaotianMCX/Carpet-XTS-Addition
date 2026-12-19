package cn.gcte.xts.api.section.v0.impl;

import cn.gcte.xts.api.section.v0.Section;
import cn.gcte.xts.compat.IdentifierCompat;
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

public class SphereSection implements Section {

    public static final ResourceKey<Level> OVERWORLD = ResourceKey.create(
            Registries.DIMENSION,
            IdentifierCompat.of("minecraft", "overworld")
    );

    public static final ColorRGBA DEFAULT_COLOR = new ColorRGBA(0xffffffff);

    public static final MapCodec<SphereSection> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
                    Codec.STRING.fieldOf("name").forGetter(SphereSection::name),
                    Codec.INT.fieldOf("priority").forGetter(SphereSection::priority),
                    Vec3.CODEC.fieldOf("center").forGetter(s -> s.center),
                    Codec.DOUBLE.fieldOf("radius").forGetter(SphereSection::radius),
                    ResourceKey.codec(Registries.DIMENSION).optionalFieldOf("dimension", OVERWORLD).forGetter(SphereSection::dimension),
                    Codec.BOOL.optionalFieldOf("renderInWorld", false).forGetter(SphereSection::renderInWorld),
                    ColorRGBA.CODEC.optionalFieldOf("renderColor", DEFAULT_COLOR).forGetter(SphereSection::renderColor)
            ).apply(inst, SphereSection::new)
    );

    private final String name;
    private final int priority;
    private final Vec3 center;
    private final double radius;
    private final ResourceKey<Level> dimension;
    private boolean renderInWorld;
    private ColorRGBA renderColor;

    public SphereSection(String name, int priority, @NotNull Vec3 center, double radius,
                         @NotNull ResourceKey<Level> dimension,
                         boolean renderInWorld, @Nullable ColorRGBA renderColor) {
        if (radius < 0.0d) throw new IllegalArgumentException("radius must be >= 0");
        this.name = name;
        this.priority = priority;
        this.center = center;
        this.radius = radius;
        this.dimension = dimension;
        this.renderInWorld = renderInWorld;
        this.renderColor = renderColor == null ? DEFAULT_COLOR : renderColor;
    }

    protected SphereSection(String name, @NotNull Vec3 center, double radius, @NotNull ResourceKey<Level> dimension) {
        this(name, 0, center, radius, dimension, false, DEFAULT_COLOR);
    }

    public Vec3 center() {
        return center;
    }

    public double radius() {
        return radius;
    }

    public AABB bounds() {
        return new AABB(
                center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius
        );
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
        if (!dimension().equals(dimension)) return false;
        double dx = x - center.x;
        double dy = y - center.y;
        double dz = z - center.z;
        return dx * dx + dy * dy + dz * dz <= radius * radius;
    }

    @Override
    public boolean hasPublicArea(Section other) {
        if (other == null || !dimension().equals(other.dimension())) return false;
        if (other instanceof SphereSection o) {
            double dx = center.x - o.center.x;
            double dy = center.y - o.center.y;
            double dz = center.z - o.center.z;
            double distSq = dx * dx + dy * dy + dz * dz;
            double r = radius + o.radius;
            return distSq <= r * r;
        }
        if (other instanceof AABBSection o) {
            AABB box = o.section();
            double cx = Math.clamp(center.x, box.minX, box.maxX);
            double cy = Math.clamp(center.y, box.minY, box.maxY);
            double cz = Math.clamp(center.z, box.minZ, box.maxZ);
            double dx = center.x - cx;
            double dy = center.y - cy;
            double dz = center.z - cz;
            return dx * dx + dy * dy + dz * dz <= radius * radius;
        }
        return false;
    }

    @Override
    public MapCodec<SphereSection> codec() {
        return CODEC;
    }
}