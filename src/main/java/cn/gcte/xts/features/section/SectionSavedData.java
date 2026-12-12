package cn.gcte.xts.features.section;

import carpet.CarpetServer;
import cn.gcte.xts.api.section.v0.Section;
import com.mojang.serialization.Codec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

import static cn.gcte.xts.api.section.v0.impl.AABBSection.OVERWORLD;

public class SectionSavedData extends SavedData {

    public static final Codec<SectionSavedData> CODEC = SectionTypes.MAP_CODEC.xmap(
            SectionSavedData::new,
            SectionSavedData::sections
    );

    public static final SavedDataType<SectionSavedData> TYPE = new SavedDataType<>(
            //#if MC<260100
            "xts_sections",
            //#else
            //$$ net.minecraft.resources.Identifier.fromNamespaceAndPath(cn.gcte.xts.CarpetXTSAddition.MOD_ID, "xts_sections"),
            //#endif
            SectionSavedData::new,
            CODEC,
            DataFixTypes.PLAYER
    );

    private static final Map<String, Section> sections = new HashMap<>();

    public SectionSavedData() {}

    public SectionSavedData(Map<String, Section> sections0) {
        sections.putAll(sections0);
    }

    public Map<String, Section> sections() {
        return sections;
    }

    public Section get(String name) {
        return sections.get(name);
    }

    public void put(Section section) {
        sections.put(section.name(), section);
        setDirty();
    }

    public void remove(String name) {
        if (sections.remove(name) != null) setDirty();
    }

    public static @NotNull SectionSavedData get(@NotNull ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    @Override
    public void setDirty() {
        super.setDirty();
        SectionRenderManager.getInstance().reload();
    }

    public static void markDirty() {
        if (CarpetServer.minecraft_server == null) return;
        final var level = CarpetServer.minecraft_server.getLevel(OVERWORLD);
        if (level != null) {
            get(level).setDirty();
        }
    }
}