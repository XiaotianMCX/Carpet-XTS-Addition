package cn.gcte.xts.features.section;

import carpet.api.settings.CarpetRule;
import carpet.api.settings.SettingsManager;
import carpet.utils.Translations;
import cn.gcte.xts.CarpetXTSAddition;
import cn.gcte.xts.XTSExtensionServer;
import cn.gcte.xts.api.sectionrule.v0.SectionRulesManager;
import cn.gcte.xts.api.section.v0.Section;
import cn.gcte.xts.api.section.v0.impl.AABBSection;
import cn.gcte.xts.api.section.v0.impl.SphereSection;
import cn.gcte.xts.compat.Permission;
import cn.gcte.xts.rules.XTSRules;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ColorArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public final class SectionCommand {

    private static final String PREFIX = "commands.section.";

    /**
     * Section-level rules. Every entry needs a Mixin hook, so the list is kept
     * as a plain string array. /section only edits these rules, never Carpet rules.
     */
    private static final String[] SECTION_RULES = {
            "observerNoDetection"
    };

    private static final SimpleCommandExceptionType EXISTS = new SimpleCommandExceptionType(
            Component.literal("Section already exists"));
    private static final SimpleCommandExceptionType NOT_FOUND = new SimpleCommandExceptionType(
            Component.literal("Section not found"));
    private static final SimpleCommandExceptionType RULE_NOT_FOUND = new SimpleCommandExceptionType(
            Component.literal("Rule not found"));
    private static final SimpleCommandExceptionType OVERLAP = new SimpleCommandExceptionType(
            Component.literal("Section overlaps an existing section"));
    private static final SimpleCommandExceptionType PLAYER_ONLY = new SimpleCommandExceptionType(
            Component.literal("This command can only be used by a player"));

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_NAMES = (ctx, builder) ->
            SharedSuggestionProvider.suggest(names(ctx.getSource()), builder);

    /** /section rule &lt;name&gt; &lt;tab&gt; -&gt; only SECTION_RULES */
    private static final SuggestionProvider<CommandSourceStack> SUGGEST_RULES = (ctx, builder) ->
            SharedSuggestionProvider.suggest(Arrays.asList(SECTION_RULES), builder);

    /** /section rule &lt;name&gt; &lt;rule&gt; &lt;tab&gt; -&gt; value suggestions from Carpet, same as /carpet */
    private static final SuggestionProvider<CommandSourceStack> SUGGEST_RULE_VALUES = (ctx, builder) -> {
        SettingsManager sm = XTSExtensionServer.settingsManager();
        CarpetRule<?> rule = sm == null ? null : sm.getCarpetRule(StringArgumentType.getString(ctx, "rule"));
        if (rule == null) return SharedSuggestionProvider.suggest(new ArrayList<>(), builder);
        return SharedSuggestionProvider.suggest(rule.suggestions(), builder);
    };

    private SectionCommand() {
    }

    private static boolean commandRequirements(CommandSourceStack s) {
        return Permission.hasPermission(s, CarpetXTSAddition.TempSharedConstants.defaultCommandPermissionLevel);
    }

    public static void registerCommand(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                literal("section")
                        .requires(s -> XTSRules.enabledSections())
                        .then(literal("create").requires(SectionCommand::commandRequirements)
                                .then(literal("aabb")
                                        .then(argument("name", StringArgumentType.word())
                                                .then(argument("from", Vec3Argument.vec3(false))
                                                        .then(argument("to", Vec3Argument.vec3(false))
                                                                .executes(c -> createAabb(c.getSource(),
                                                                        StringArgumentType.getString(c, "name"),
                                                                        Vec3Argument.getVec3(c, "from"),
                                                                        Vec3Argument.getVec3(c, "to"),
                                                                        null))
                                                                .then(argument("color", colorArg())
                                                                        .executes(c -> createAabb(c.getSource(),
                                                                                StringArgumentType.getString(c, "name"),
                                                                                Vec3Argument.getVec3(c, "from"),
                                                                                Vec3Argument.getVec3(c, "to"),
                                                                                getColor(c, "color"))))))))
                                .then(literal("sphere").requires(SectionCommand::commandRequirements)
                                        .then(argument("name", StringArgumentType.word())
                                                .then(argument("center", Vec3Argument.vec3(false))
                                                        .then(argument("radius", DoubleArgumentType.doubleArg(0.1, 100000))
                                                                .executes(c -> createSphere(c.getSource(),
                                                                        StringArgumentType.getString(c, "name"),
                                                                        Vec3Argument.getVec3(c, "center"),
                                                                        DoubleArgumentType.getDouble(c, "radius"),
                                                                        null))
                                                                .then(argument("color", colorArg())
                                                                        .executes(c -> createSphere(c.getSource(),
                                                                                StringArgumentType.getString(c, "name"),
                                                                                Vec3Argument.getVec3(c, "center"),
                                                                                DoubleArgumentType.getDouble(c, "radius"),
                                                                                getColor(c, "color")))))))))

                        .then(literal("remove").requires(SectionCommand::commandRequirements)
                                .then(argument("name", StringArgumentType.word())
                                        .suggests(SUGGEST_NAMES)
                                        .executes(c -> remove(c.getSource(),
                                                StringArgumentType.getString(c, "name")))))

                        .then(literal("render").requires(SectionCommand::commandRequirements)
                                .executes(c -> renderInfo(c.getSource()))
                                .then(argument("name", StringArgumentType.word())
                                        .suggests(SUGGEST_NAMES)
                                        .then(literal("off")
                                                .executes(SectionCommand::renderOff))
                                        .then(literal("on")
                                                .executes(SectionCommand::renderOn))
                                        .then(literal("color")
                                                .then(argument("color", colorArg())
                                                        .executes(c -> renderColor(c, getColor(c, "color"))))))
                                )

                        .then(literal("rule").requires(SectionCommand::commandRequirements)
                                .then(argument("name", StringArgumentType.word())
                                        .suggests(SUGGEST_NAMES)
                                        .then(argument("rule", StringArgumentType.word())
                                                .suggests(SUGGEST_RULES)
                                                .executes(c -> ruleInfo(c.getSource(),
                                                        StringArgumentType.getString(c, "name"),
                                                        StringArgumentType.getString(c, "rule")))
                                                .then(argument("value", StringArgumentType.greedyString())
                                                        .suggests(SUGGEST_RULE_VALUES)
                                                        .executes(c -> setRule(c.getSource(),
                                                                StringArgumentType.getString(c, "name"),
                                                                StringArgumentType.getString(c, "rule"),
                                                                StringArgumentType.getString(c, "value")))))))

                        .then(literal("list")
                                .executes(c -> list(c.getSource())))

                        .then(literal("info")
                                .then(argument("name", StringArgumentType.word())
                                        .suggests(SUGGEST_NAMES)
                                        .executes(c -> info(c.getSource(),
                                                StringArgumentType.getString(c, "name")))))
                        .then(literal("refresh")
                                .then(literal("all").requires(SectionCommand::commandRequirements)
                                        .executes(ctx -> {
                                            SectionRenderManager.getInstance().reload();
                                            return 1;
                                        })
                                ).executes(ctx -> {
                                    final var player = requirePlayer(ctx.getSource());
                                    SectionRenderManager.getInstance().onPlayerQuit(player);
                                    SectionRenderManager.getInstance().onPlayerJoin(player);
                                    return 1;
                                })
                        )
        );
    }


    /**
     * Resolves the key against Carpet's server-side language map and returns a literal
     * component. Encoding a literal never triggers "needs to be parsed as component".
     */
    private static Component msg(String key, String fallback, Object... args) {
        String pattern = null;
        try {
            pattern = Translations.tr(key);
        } catch (Throwable ignored) {
        }
        if (pattern == null || pattern.isEmpty() || pattern.equals(key)) pattern = fallback;
        try {
            return Component.literal(String.format(pattern, args));
        } catch (Exception e) {
            return Component.literal(fallback);
        }
    }


    private static Section section(CommandSourceStack src, String name) {
        return SectionSavedData.get(src.getLevel().getServer().overworld()).get(name);
    }

    private static boolean isSectionRule(String rule) {
        for (String s : SECTION_RULES) {
            if (s.equals(rule)) return true;
        }
        return false;
    }


    private static int createAabb(CommandSourceStack src, String name, Vec3 a, Vec3 b, Integer color)
            throws CommandSyntaxException {
        SectionSavedData data = SectionSavedData.get(src.getLevel().getServer().overworld());
        if (data.sections().containsKey(name)) throw EXISTS.create();

        AABB box = new AABB(
                Math.min(a.x, b.x), Math.min(a.y, b.y), Math.min(a.z, b.z),
                Math.max(a.x, b.x), Math.max(a.y, b.y), Math.max(a.z, b.z));
        Section s = new AABBSection(name, 10, box, src.getLevel().dimension(), false,
                new ColorRGBA(color != null ? color : 0x40FFFFFF));
        checkOverlap(data, s);
        data.put(s);
        SectionRenderManager.getInstance().reload();
        src.sendSuccess(() -> msg(PREFIX + "create.aabb", "Created AABB section '%s'", name), true);
        return 1;
    }

    private static int createSphere(CommandSourceStack src, String name, Vec3 center, double r, Integer color)
            throws CommandSyntaxException {
        SectionSavedData data = SectionSavedData.get(src.getLevel().getServer().overworld());
        if (data.sections().containsKey(name)) throw EXISTS.create();

        Section s = new SphereSection(name, 10, center, r, src.getLevel().dimension(), false,
                new ColorRGBA(color != null ? color : 0x40FFFFFF));
        checkOverlap(data, s);
        data.put(s);
        SectionRenderManager.getInstance().reload();
        src.sendSuccess(() -> msg(PREFIX + "create.sphere", "Created sphere section '%s'", name), true);
        return 1;
    }

    private static void checkOverlap(SectionSavedData data, Section s) throws CommandSyntaxException {
        for (Section other : data.sections().values()) {
            if (s.hasPublicArea(other)) throw OVERLAP.create();
        }
    }

    private static int remove(CommandSourceStack src, String name) throws CommandSyntaxException {
        SectionSavedData data = SectionSavedData.get(src.getLevel().getServer().overworld());
        Section s = data.sections().get(name);
        if (s == null) throw NOT_FOUND.create();
        data.remove(name);
        SectionRenderManager.getInstance().forget(name);
        SectionRulesManager.getInstance().removeSection(s);
        src.sendSuccess(() -> msg(PREFIX + "remove", "Removed section '%s'", name), true);
        return 1;
    }

    private static int renderOff(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        final var src = ctx.getSource();
        ServerPlayer p = requirePlayer(src);
        final var name = StringArgumentType.getString(ctx, "name");
        final var section = SectionRulesManager.getInstance().getSection(name);
        if (section == null) throw NOT_FOUND.create();
        section.setRenderInWorld(false);
        SectionSavedData.markDirty();
        SectionRenderManager.getInstance().hideAll(p);
        src.sendSuccess(() -> msg(PREFIX + "render.off", "Section rendering hidden"), false);
        return 1;
    }

    private static int renderOn(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        final var src = ctx.getSource();
        ServerPlayer p = requirePlayer(src);
        SectionRenderManager.getInstance().showAll(p);
        final var name = StringArgumentType.getString(ctx, "name");
        final var section = SectionRulesManager.getInstance().getSection(name);
        if (section == null) throw NOT_FOUND.create();
        section.setRenderInWorld(true);
        SectionSavedData.markDirty();
        src.sendSuccess(() -> msg(PREFIX + "render.on", "Section rendering shown"), false);
        return 1;
    }

    private static int renderColor(CommandContext<CommandSourceStack> ctx, Integer color) throws CommandSyntaxException {
        final var src = ctx.getSource();
        ServerPlayer p = requirePlayer(src);
        final var name = StringArgumentType.getString(ctx, "name");
        final var section = SectionRulesManager.getInstance().getSection(name);
        if (section == null) throw NOT_FOUND.create();
        section.setRenderColor(new ColorRGBA(color));
        SectionSavedData.markDirty();
        SectionRenderManager.getInstance().showAll(p, color);
        src.sendSuccess(() -> msg(PREFIX + "render.color", "Section rendering colour updated"), false);
        return 1;
    }

    private static int renderInfo(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = requirePlayer(src);
        int count = SectionRenderManager.getInstance().activeCount(p);
        src.sendSuccess(() -> msg(PREFIX + "render.info", "Active section renders: %s", count), false);
        return count;
    }

    private static int ruleInfo(CommandSourceStack src, String name, String rule) throws CommandSyntaxException {
        Section s = section(src, name);
        if (s == null) throw NOT_FOUND.create();
        if (!isSectionRule(rule)) throw RULE_NOT_FOUND.create();
        var access = SectionRulesManager.getInstance().getRuleAccess(s);
        Object value = access == null ? null : access.getRuleValue(rule);
        src.sendSuccess(() -> msg(PREFIX + "rule.info", "%s.%s = %s", name, rule, String.valueOf(value)), false);
        return 1;
    }

    private static int setRule(CommandSourceStack src, String name, String rule, String value)
            throws CommandSyntaxException {
        Section s = section(src, name);
        if (s == null) throw NOT_FOUND.create();
        if (!isSectionRule(rule)) throw RULE_NOT_FOUND.create();
        SectionRulesManager.getInstance().setRuleValue(s, rule, parse(value));
        SectionRenderManager.getInstance().update(name);
        src.sendSuccess(() -> msg(PREFIX + "rule.set", "Set %s.%s = %s", name, rule, value), true);
        return 1;
    }

    private static int list(CommandSourceStack src) {
        SectionSavedData data = SectionSavedData.get(src.getLevel().getServer().overworld());
        Map<String, Section> map = data.sections();
        if (map.isEmpty()) {
            src.sendSuccess(() -> msg(PREFIX + "list.empty", "No sections defined"), false);
            return 0;
        }
        src.sendSuccess(() -> msg(PREFIX + "list.header", "Sections (%s):", map.size()), false);
        for (Section s : map.values()) {
            src.sendSuccess(() -> msg(PREFIX + "list.entry", " - %s @ %s", s.name(), shape(s)), false);
        }
        return map.size();
    }

    private static int info(@NotNull CommandSourceStack src, String name) throws CommandSyntaxException {
        Section s = section(src, name);
        if (s == null) throw NOT_FOUND.create();

        src.sendSuccess(() -> msg(PREFIX + "info.header", "Section: %s", s.name()), false);
        src.sendSuccess(() -> msg(PREFIX + "info.shape", "  shape: %s", shape(s)), false);
        src.sendSuccess(() -> msg(PREFIX + "info.dimension", "  dimension: %s", s.dimension().location()), false);
        src.sendSuccess(() -> msg(PREFIX + "info.color", "  color: %s",
                String.format("#%08X", s.renderColor().rgba())), false);
        var access = SectionRulesManager.getInstance().getRuleAccess(s);
        src.sendSuccess(() -> msg(PREFIX + "info.rules_header", "  rules:"), false);
        for (String rule : SECTION_RULES) {
            Object value = access == null ? null : access.getRuleValue(rule);
            src.sendSuccess(() -> msg(PREFIX + "info.rule_entry", "    %s = %s", rule, String.valueOf(value)), false);
        }
        return 1;
    }

    private static ServerPlayer requirePlayer(CommandSourceStack src) throws CommandSyntaxException {
        if (!(src.getEntity() instanceof ServerPlayer p)) throw PLAYER_ONLY.create();
        return p;
    }

    private static String shape(Section s) {
        if (s instanceof AABBSection aabb) {
            AABB b = aabb.section();
            return String.format("aabb [%.1f %.1f %.1f -> %.1f %.1f %.1f]",
                    b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ);
        }
        if (s instanceof SphereSection sp) {
            return String.format("sphere [%.1f %.1f %.1f r=%.1f]",
                    sp.center().x, sp.center().y, sp.center().z, sp.radius());
        }
        return "unknown";
    }

    private static Object parse(@NotNull String v) {
        if (v.equalsIgnoreCase("true")) return true;
        if (v.equalsIgnoreCase("false")) return false;
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException ignored) {
        }
        try {
            return Double.parseDouble(v);
        } catch (NumberFormatException ignored) {
        }
        return v;
    }

    private static List<String> names(CommandSourceStack src) {
        SectionSavedData data = SectionSavedData.get(src.getLevel().getServer().overworld());
        return new ArrayList<>(data.sections().keySet());
    }

    // ---- Brigadier colour helpers (preprocessor cross-version) ----

    //#if MC<260200
    private static ColorArgument colorArg() {
        return ColorArgument.color();
    }
    //#elseif MC<260400
    //$$ private static HexColorArgument colorArg() {
    //$$    return net.minecraft.commands.arguments.HexColorArgument.hexColor();
    //$$ }
    //#else
    //$$ private static com.mojang.brigadier.arguments.ArgumentType<Integer> colorArg() {
    //$$    return net.minecraft.commands.arguments.HexColorArgument.hexColor();
    //$$ }
    //#endif


    private static Integer getColor(CommandContext<CommandSourceStack> c, String key) {
        //#if MC<260200
        return ColorArgument.getColor(c, key).getColor();
        //#else
        //$$ return net.minecraft.commands.arguments.HexColorArgument.getHexColor(c, key);
        //#endif
    }
}