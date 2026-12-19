package cn.gcte.xts.api.sectionrule.v0;

import cn.gcte.xts.XTSExtensionServer;
import cn.gcte.xts.api.section.v0.Section;
import cn.gcte.xts.features.section.SectionRuleSupport;
import cn.gcte.xts.rules.XTSRules;
import com.google.common.collect.ImmutableList;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;
import xiaotianmcx.corelib.lazy.Lazy;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@SuppressWarnings("unused")
public final class SectionRulesManager {
    private static final Lazy<SectionRulesManager> INSTANCE = new Lazy<>(SectionRulesManager::new);

    private final Map<Section, RuleAccess> sectionToRules = new ConcurrentHashMap<>();
    private final Map<String, Set<Section>> ruleToSection = new ConcurrentHashMap<>();

    private SectionRulesManager() {
        registerFreeze();
        SectionRuleSupport.loadSectionRules(this::addSection);
    }

    public static SectionRulesManager getInstance() {
        return INSTANCE.get();
    }

    private Set<Section> getSectionsFromRule(String rule) {
        return ruleToSection.computeIfAbsent(rule, ignored -> ConcurrentHashMap.newKeySet());
    }

    public void addSection(Section section, RuleAccess ruleAccess) {
        sectionToRules.put(section, ruleAccess);
        ruleAccess.rules().forEach(rule -> getSectionsFromRule(rule).add(section));
        ruleAccess.registerObserver(
                this, (access, type, rule, ignore, ignored) -> {
                    switch (type) {
                        case ADDED -> getSectionsFromRule(rule).add(section);
                        case REMOVED -> getSectionsFromRule(rule).remove(section);
                        case UPDATED -> {
                            // No action needed for updates in this context
                        }
                    }
                }
        );
    }

    public RuleAccess getRuleAccess(Section section) {
        return sectionToRules.get(section);
    }

    public void removeSection(Section section) {
        RuleAccess ruleAccess = sectionToRules.remove(section);
        if (ruleAccess != null) {
            ruleAccess.unregisterObserver(this);
            ruleAccess.rules().forEach(rule -> getSectionsFromRule(rule).remove(section));
        }
        SectionRuleSupport.removeFile(section);
    }

    public @Nullable Object getValue(String rule, double x, double y, double z, ResourceKey<Level> dimension) {
        var s = getSectionsFromRule(rule).stream()
                .filter(section -> section.contains(x, y, z, dimension))
                .sorted()
                .findFirst();
        return s.map(section -> getRuleAccess(section).getRuleValue(rule)).orElse(
                XTSExtensionServer.settingsManager().getCarpetRule(rule).value()
        );
    }

    public @Nullable Object getValue(String rule, @NotNull BlockPos pos, ResourceKey<Level> dimension) {
        return getValue(rule, pos.getX(), pos.getY(), pos.getZ(), dimension);
    }

    public static boolean enabled() {
        return XTSRules.enabledSections();
    }

    public @Nullable Section getSection(String name) {
        return sectionToRules.keySet().stream()
                .filter(section -> section.name().equals(name))
                .findFirst()
                .orElse(null);
    }

    public @NotNull @Unmodifiable Set<Section> getSections() {
        return Set.copyOf(sectionToRules.keySet());
    }

    public void setRuleValue(Section section, String rule, @Nullable Object value) {
        var ruleAccess = getInstance().getRuleAccess(section);
        if (ruleAccess != null) {
            ruleAccess.setRuleValue(rule, value);
        }

        SectionRuleSupport.writeSectionRules(section, ruleAccess);
    }

    private static final List<String> registeredRules = new ArrayList<>();

    static {
        SectionRuleSupport.registerBuiltin();
    }

    public static void register(@NotNull String rule) {
        if (registeredRule(rule)) throw new RuntimeException();
        if (hasFrozen) throw new IllegalStateException();
        registeredRules.add(rule);
    }

    public static boolean registeredRule(@NotNull String rule) {
        return registeredRules.contains(rule);
    }

    public static @NotNull @Unmodifiable List<String> getRegisteredRules() {
        return ImmutableList.copyOf(registeredRules);
    }

    private static volatile boolean hasFrozen = false;

    private static void registerFreeze() {
        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            final String id = mod.getMetadata().getId();
            switch (id) {
                case "carpet-tis-addition" -> SectionRuleSupport.registerTisSectionRules();
            }
        }
        hasFrozen = true;
    }
}
