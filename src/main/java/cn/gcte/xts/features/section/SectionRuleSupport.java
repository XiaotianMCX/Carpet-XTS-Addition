package cn.gcte.xts.features.section;

import carpet.CarpetServer;
import cn.gcte.xts.XTSExtensionServer;
import cn.gcte.xts.api.sectionrule.v0.RuleAccess;
import cn.gcte.xts.api.sectionrule.v0.SectionRulesManager;
import cn.gcte.xts.api.sectionrule.v0.impl.SynchronizedRules;
import cn.gcte.xts.api.section.v0.Section;
import net.minecraft.world.level.storage.LevelResource;
import org.jetbrains.annotations.NotNull;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.function.BiConsumer;

import static cn.gcte.xts.CarpetXTSAddition.LOGGER;

public final class SectionRuleSupport {

    private static final String SECTIONS_DIR = "sections";

    private SectionRuleSupport() {
    }

    public static void loadSectionRules(BiConsumer<Section, RuleAccess> addSections) {
        if (CarpetServer.minecraft_server == null) return;

        Map<String, Section> sections = SectionSavedData.get(
                CarpetServer.minecraft_server.overworld()
        ).sections();

        if (sections.isEmpty()) return;

        // <world>/sections/<name>.conf
        Path sectionsDir = CarpetServer.minecraft_server
                .getWorldPath(LevelResource.ROOT)
                .resolve(SECTIONS_DIR);

        for (Section section : sections.values()) {
            RuleAccess rules = new SynchronizedRules();
            Path file = sectionsDir.resolve(section.name() + ".conf");

            if (Files.exists(file)) {
                parseFile(file, rules);
            } else {
                try {
                    Files.createDirectories(sectionsDir);
                    Files.createFile(file);
                } catch (IOException e) {
                    LOGGER.warn("[Section] Failed to create section rules file: {}", file, e);
                }
            }

            addSections.accept(section, rules);
        }

        LOGGER.info("[Section] Loaded {} section(s) with rule overrides", sections.size());
    }

    public static void writeSectionRules(Section section, RuleAccess rules) {
        if (CarpetServer.minecraft_server == null) return;

        Path sectionsDir = CarpetServer.minecraft_server
                .getWorldPath(LevelResource.ROOT)
                .resolve(SECTIONS_DIR);

        Path file = sectionsDir.resolve(section.name() + ".conf");

        try {
            Files.createDirectories(sectionsDir);
            try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                for (final var rule : rules.rules()) {
                    final Object value = rules.getRuleValue(rule);
                    writer.write(rule + "=" + value);
                    writer.newLine();
                }
            }
        } catch (IOException e) {
            LOGGER.warn("[Section] Failed to write section rules: {}", file, e);
        }
    }

    public static void removeFile(Section section) {
        if (CarpetServer.minecraft_server == null) return;

        Path sectionsDir = CarpetServer.minecraft_server
                .getWorldPath(LevelResource.ROOT)
                .resolve(SECTIONS_DIR);

        Path file = sectionsDir.resolve(section.name() + ".conf");

        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            LOGGER.warn("[Section] Failed to delete section rules file: {}", file, e);
        }
    }

    private static void parseFile(Path file, RuleAccess rules) {
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                int idx = line.indexOf('=');
                if (idx <= 0) continue;

                String key = line.substring(0, idx).trim();
                String val = line.substring(idx + 1).trim();
                if (key.isEmpty()) continue;

                rules.setRuleValue(key, parseValue(val));
            }
        } catch (IOException e) {
            LOGGER.warn("[Section] Failed to read section rules: {}", file, e);
        }
    }

    private static Object parseValue(@NotNull String raw) {
        if (raw.equalsIgnoreCase("true")) return Boolean.TRUE;
        if (raw.equalsIgnoreCase("false")) return Boolean.FALSE;

        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ignored) {
        }

        try {
            return Double.parseDouble(raw);
        } catch (NumberFormatException ignored) {
        }

        return raw;
    }

    public static void registerObserver() {
        XTSExtensionServer.settingsManager().registerRuleObserver(
                (source, changedRule, userInput) -> {
                    if (changedRule.name().equals("enableSections") && !(boolean) changedRule.value()) {
                        SectionRenderManager.getInstance().stopAll();
                    } else {
                        SectionRenderManager.getInstance().reload();
                    }
                }
        );
    }

    private static final String[] XTS = {
            "creativeFlight"
    };


    private static final String[] TIS = {
            "observerNoDetection"
    };

    public static void registerBuiltin() {
        registerAll(XTS);
    }

    public static void registerTisSectionRules() {
        registerAll(TIS);
    }

    private static void registerAll(final String @NotNull [] strings) {
        for (final var s : strings) SectionRulesManager.register(s);
    }
}