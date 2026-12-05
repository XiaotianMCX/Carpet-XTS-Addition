package cn.gcte.xts.features.section;

import cn.gcte.xts.api.section.v0.Section;
import cn.gcte.xts.api.section.v0.impl.AABBSection;
import cn.gcte.xts.api.section.v0.impl.SphereSection;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

import java.util.Map;

public final class SectionTypes {

    private SectionTypes() {}

    public static final MapCodec<Section> AABB_MAP_CODEC = AABBSection.CODEC.xmap(
            s -> s,
            s -> (AABBSection) s
    );

    public static final MapCodec<Section> SPHERE_MAP_CODEC = SphereSection.CODEC.xmap(
            s -> s,
            s -> (SphereSection) s
    );

    public static final Codec<Section> CODEC = Codec.STRING.dispatch(
            "type",
            SectionTypes::typeOf,
            SectionTypes::codecOf
    );

    private static String typeOf(Section s) {
        if (s instanceof AABBSection) return "aabb";
        if (s instanceof SphereSection) return "sphere";
        throw new IllegalArgumentException("Unknown section type: " + s.getClass().getName());
    }

    private static MapCodec<Section> codecOf(String type) {
        return switch (type) {
            case "aabb" -> AABB_MAP_CODEC;
            case "sphere" -> SPHERE_MAP_CODEC;
            default -> throw new IllegalArgumentException("Unknown section type id: " + type);
        };
    }

    public static final Codec<Map<String, Section>> MAP_CODEC =
            Codec.unboundedMap(Codec.STRING, CODEC);
}