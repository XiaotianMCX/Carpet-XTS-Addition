package cn.gcte.xts.features.section;

import cn.gcte.xts.CarpetXTSAddition;
import cn.gcte.xts.api.rulesection.v0.SectionRulesManager;
import cn.gcte.xts.api.section.v0.Section;
import cn.gcte.xts.api.section.v0.impl.AABBSection;
import cn.gcte.xts.api.section.v0.impl.SphereSection;
import cn.gcte.xts.compat.Permission;
import cn.gcte.xts.rules.XTSRules;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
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
import java.util.List;
import java.util.Map;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public final class SectionCommand {

    private static final String PREFIX = "commands.section.";

    private static final SimpleCommandExceptionType EXISTS = new SimpleCommandExceptionType(
            Component.translatableWithFallback(PREFIX + "error.exists", "Section already exists"));
    private static final SimpleCommandExceptionType NOT_FOUND = new SimpleCommandExceptionType(
            Component.translatableWithFallback(PREFIX + "error.not_found", "Section not found"));
    private static final SimpleCommandExceptionType PLAYER_ONLY = new SimpleCommandExceptionType(
            Component.translatableWithFallback(PREFIX + "error.player_only", "This command can only be used by a player"));

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_NAMES = (ctx, builder) ->
            SharedSuggestionProvider.suggest(names(ctx.getSource()), builder);

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_RULES = (ctx, builder) ->
            SharedSuggestionProvider.suggest(ruleNames(), builder);

    private SectionCommand() {
    }

    public static void registerCommand(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                literal("section")
                        .requires(s -> XTSRules.enabledSections()
                                && Permission.hasPermission(s, CarpetXTSAddition.TempSharedConstants.defaultCommandPermissionLevel))
                        .then(literal("create")
                                .then(literal("aabb")
                                        .then(argument("name", StringArgumentType.word())
                                                .then(argument("from", Vec3Argument.vec3(false))
                                                        .then(argument("to", Vec3Argument.vec3(false))
                                                                .executes(c -> createAabb(c.getSource(),
                                                                        StringArgumentType.getString(c, "name"),
                                                                        Vec3Argument.getVec3(c, "from"),
                                                                        Vec3Argument.getVec3(c, "to"),
                                                                        null))
                                                                .then(argument("color",
                                                                        //#if MC<260200
                                                                        ColorArgument.color()
                                                                        //#else
                                                                        //$$ HexColorArgument.hexColor()
                                                                        //#endif
                                                                )
                                                                        .executes(c -> createAabb(c.getSource(),
                                                                                StringArgumentType.getString(c, "name"),
                                                                                Vec3Argument.getVec3(c, "from"),
                                                                                Vec3Argument.getVec3(c, "to"),
                                                                                //#if MC<260200
                                                                                ColorArgument.getColor(c, "color").getColor()
                                                                                //#else
                                                                                //$$ HexColorArgument.getHexColor(c, "color")
                                                                                //#endif
                                                                        )))))))

                                .then(literal("sphere")
                                        .then(argument("name", StringArgumentType.word())
                                                .then(argument("center", Vec3Argument.vec3(false))
                                                        .then(argument("radius", DoubleArgumentType.doubleArg(0.1, 100000))
                                                                .executes(c -> createSphere(c.getSource(),
                                                                        StringArgumentType.getString(c, "name"),
                                                                        Vec3Argument.getVec3(c, "center"),
                                                                        DoubleArgumentType.getDouble(c, "radius"),
                                                                        null))
                                                                .then(argument("color",
                                                                        //#if MC<260200
                                                                        ColorArgument.color()
                                                                        //#else
                                                                        //$$ HexColorArgument.hexColor()
                                                                        //#endif
                                                                )
                                                                        .executes(c -> createSphere(c.getSource(),
                                                                                StringArgumentType.getString(c, "name"),
                                                                                Vec3Argument.getVec3(c, "center"),
                                                                                DoubleArgumentType.getDouble(c, "radius"),
                                                                                //#if MC<260200
                                                                                ColorArgument.getColor(c, "color").getColor()
                                                                                //#else
                                                                                //$$ HexColorArgument.getHexColor(c, "color")
                                                                                //#endif
                                                                        ))))))))

                        .then(literal("remove")
                                .then(argument("name", StringArgumentType.word())
                                        .suggests(SUGGEST_NAMES)
                                        .executes(c -> remove(c.getSource(),
                                                StringArgumentType.getString(c, "name")))))

                        .then(literal("render")
                                .executes(c -> renderInfo(c.getSource()))
                                .then(literal("off")
                                        .executes(c -> renderOff(c.getSource())))
                                .then(literal("reset")
                                        .executes(c -> renderReset(c.getSource())))
                                .then(argument("color",
                                        //#if MC<260200
                                        ColorArgument.color()
                                        //#else
                                        //$$ HexColorArgument.hexColor()
                                        //#endif
                                )
                                        .executes(c -> renderColor(c.getSource(),
                                                //#if MC<260200
                                                ColorArgument.getColor(c, "color").getColor()
                                                //#else
                                                //$$ HexColorArgument.getHexColor(c, "color")
                                                //#endif
                                        ))))

                        .then(literal("rule")
                                .then(argument("name", StringArgumentType.word())
                                        .suggests(SUGGEST_NAMES)
                                        .then(argument("rule", StringArgumentType.word())
                                                .suggests(SUGGEST_RULES)
                                                .then(argument("value", StringArgumentType.word())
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
        );
    }

    // ---- handlers ----

    private static int createAabb(CommandSourceStack src, String name, Vec3 a, Vec3 b, Integer color)
            throws CommandSyntaxException {
        SectionSavedData data = SectionSavedData.get(src.getLevel().getServer().overworld());
        if (data.sections().containsKey(name)) throw EXISTS.create();

        AABB box = new AABB(
                Math.min(a.x, b.x), Math.min(a.y, b.y), Math.min(a.z, b.z),
                Math.max(a.x, b.x), Math.max(a.y, b.y), Math.max(a.z, b.z)
        );
        int c = color != null ? color : 0x40FFFFFF;
        data.put(new AABBSection(name, 10, box, src.getLevel().dimension(), false, new ColorRGBA(c)));
        SectionRenderManager.getInstance().reload();
        src.sendSuccess(() -> Component.translatableWithFallback(
                PREFIX + "create.aabb", "Created AABB section '" + name + "'", name), true);
        return 1;
    }

    private static int createSphere(CommandSourceStack src, String name, Vec3 center, double r, Integer color)
            throws CommandSyntaxException {
        SectionSavedData data = SectionSavedData.get(src.getLevel().getServer().overworld());
        if (data.sections().containsKey(name)) throw EXISTS.create();

        int c = color != null ? color : 0x40FFFFFF;
        data.put(new SphereSection(name, 10, center, r, src.getLevel().dimension(), false, new ColorRGBA(c)));
        SectionRenderManager.getInstance().reload();
        src.sendSuccess(() -> Component.translatableWithFallback(
                PREFIX + "create.sphere", "Created sphere section '" + name + "'", name), true);
        return 1;
    }

    private static int remove(CommandSourceStack src, String name) throws CommandSyntaxException {
        SectionSavedData data = SectionSavedData.get(src.getLevel().getServer().overworld());
        if (!data.sections().containsKey(name)) throw NOT_FOUND.create();
        data.remove(name);
        SectionRenderManager.getInstance().reload();
        SectionRenderManager.getInstance().forget(name);
        src.sendSuccess(() -> Component.translatableWithFallback(
                PREFIX + "remove", "Removed section '" + name + "'", name), true);
        return 1;
    }

    private static int renderOff(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = requirePlayer(src);
        SectionRenderManager.getInstance().hideAll(p);
        src.sendSuccess(() -> Component.translatableWithFallback(
                PREFIX + "render.off", "Section rendering hidden"), false);
        return 1;
    }

    private static int renderColor(CommandSourceStack src, Integer color) throws CommandSyntaxException {
        ServerPlayer p = requirePlayer(src);
        SectionRenderManager.getInstance().showAll(p, color);
        src.sendSuccess(() -> Component.translatableWithFallback(
                PREFIX + "render.color", "Section rendering colour updated"), false);
        return 1;
    }

    private static int renderReset(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = requirePlayer(src);
        SectionRenderManager.getInstance().showAll(p);
        src.sendSuccess(() -> Component.translatableWithFallback(
                PREFIX + "render.reset", "Section rendering reset"), false);
        return 1;
    }

    private static int renderInfo(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = requirePlayer(src);
        int count = SectionRenderManager.getInstance().activeCount(p);
        src.sendSuccess(() -> Component.translatableWithFallback(
                PREFIX + "render.info", "Active section renders: %s", count), false);
        return count;
    }

    private static int setRule(CommandSourceStack src, String name, String rule, String value)
            throws CommandSyntaxException {
        SectionSavedData data = SectionSavedData.get(src.getLevel().getServer().overworld());
        Section s = data.sections().get(name);
        if (s == null) throw NOT_FOUND.create();

        SectionRulesManager.getInstance().getRuleAccess(s).setRuleValue(rule, parse(value));
        data.setDirty();
        src.sendSuccess(() -> Component.translatableWithFallback(
                PREFIX + "rule.set", "Set %s.%s = %s", name, rule, value), true);
        return 1;
    }

    private static int list(CommandSourceStack src) {
        SectionSavedData data = SectionSavedData.get(src.getLevel().getServer().overworld());
        Map<String, Section> map = data.sections();
        if (map.isEmpty()) {
            src.sendSuccess(() -> Component.translatableWithFallback(
                    PREFIX + "list.empty", "No sections defined"), false);
            return 0;
        }
        src.sendSuccess(() -> Component.translatableWithFallback(
                PREFIX + "list.header", "Sections (%s):", map.size()), false);
        for (Section s : map.values()) {
            src.sendSuccess(() -> Component.translatableWithFallback(
                    PREFIX + "list.entry", " - %s @ %s", s.name(), shape(s)), false);
        }
        return map.size();
    }

    private static int info(@NotNull CommandSourceStack src, String name) throws CommandSyntaxException {
        SectionSavedData data = SectionSavedData.get(src.getLevel().getServer().overworld());
        Section s = data.sections().get(name);
        if (s == null) throw NOT_FOUND.create();

        src.sendSuccess(() -> Component.translatableWithFallback(
                PREFIX + "info.header", "Section: %s", s.name()), false);
        src.sendSuccess(() -> Component.translatableWithFallback(
                PREFIX + "info.shape", "  shape: %s", shape(s)), false);
        src.sendSuccess(() -> Component.translatableWithFallback(
                PREFIX + "info.dimension", "  dimension: %s", s.dimension().location()), false);
        src.sendSuccess(() -> Component.translatableWithFallback(
                PREFIX + "info.color", "  color: %s", s.renderColor()), false);
        final var rules = SectionRulesManager.getInstance().getRuleAccess(s);
        if (rules.rules().isEmpty()) {
            src.sendSuccess(() -> Component.translatableWithFallback(
                    PREFIX + "info.rules_empty", "  rules: (none)"), false);
        } else {
            src.sendSuccess(() -> Component.translatableWithFallback(
                    PREFIX + "info.rules_header", "  rules:"), false);
            rules.rules().forEach(k ->
                    src.sendSuccess(() -> Component.translatableWithFallback(
                            PREFIX + "info.rule_entry", "    %s = %s", k, rules.getRuleValue(k)), false));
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

    private static List<String> ruleNames() {
        List<String> out = new ArrayList<>();
        out.add("observerNoDetection");
        return out;
    }
}