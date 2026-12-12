package xiaotianmcx.serverrender;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerPlayerConnection;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * A single server-side-only display entity.
 *
 * @author XiaotianMCX
 */
@SuppressWarnings("unused")
public final class FakeEntity {

    private static final int ID_BASE = 1_900_000_000;
    private static final AtomicInteger ID_GEN = new AtomicInteger(ID_BASE);

    private static final float VIEW_RANGE = 3.0E7F;
    private static final double FORCE_LOAD_DISTANCE = 3.0;
    private static final int INTERPOLATION = 1;

    private final int id;
    private final Vec3 pos;
    private final Map<ServerPlayerConnection, Vec3> anchors = new ConcurrentHashMap<>();

    public FakeEntity(Vec3 pos) {
        this.id = nextId();
        this.pos = pos;
    }

    private static int nextId() {
        while (true) {
            final int cur = ID_GEN.get();
            final int next = cur - 1;
            if (next < 100_000_000) {
                if (ID_GEN.compareAndSet(cur, ID_BASE)) return ID_GEN.decrementAndGet();
                continue;
            }
            if (ID_GEN.compareAndSet(cur, next)) return next;
        }
    }

    public int id() { return id; }
    public Vec3 pos() { return pos; }

    public void spawnBlockDisplay(ServerPlayerConnection conn, BlockState state, Vec3 translation, Vec3 scale, int glowColor) {
        spawnBlockDisplay(conn, state, 0, 0, INTERPOLATION, translation, scale,
                (byte) 0, Display.NO_BRIGHTNESS_OVERRIDE, VIEW_RANGE, 0.0f, 0.0f, glowColor, true);
    }

    void spawnBlockDisplay(
            @NotNull ServerPlayerConnection conn, BlockState state,
            int posRotInterval, int transformStartDelta, int transformDuration,
            @NotNull Vec3 translation, @NotNull Vec3 scale,
            byte billboard, int brightness, float viewRange,
            float shadowRadius, float shadowStrength, int glowColor, boolean noGravity
    ) {
        final Vec3 anchor;
        if (RenderConstants.FORCE_LOAD) {
            ServerPlayer p = conn.getPlayer();
            anchor = p.getEyePosition().add(p.getLookAngle().scale(FORCE_LOAD_DISTANCE));
        } else {
            anchor = pos;
        }
        anchors.put(conn, anchor);

        conn.send(new ClientboundAddEntityPacket(
                id, UUID.randomUUID(), anchor.x, anchor.y, anchor.z, 0f, 0f,
                //#if MC<260200
                EntityType.BLOCK_DISPLAY
                //#else
                //$$ net.minecraft.world.entity.EntityTypes.BLOCK_DISPLAY
                //#endif
                ,
                INTERPOLATION, Vec3.ZERO, 0.0d));

        conn.send(new ClientboundSetEntityDataPacket(id, buildBlockMetadata(
                state, translation, scale, posRotInterval, transformStartDelta,
                transformDuration, billboard, brightness, viewRange,
                shadowRadius, shadowStrength, glowColor, noGravity)));

        if (RenderConstants.FORCE_LOAD) {
            ServerPlayer p = conn.getPlayer();
            final Vec3 realRelative = pos.subtract(anchor).add(translation);
            p.server.execute(() -> {
                if (anchors.get(conn) != anchor) return; // despawned / respawned meanwhile
                conn.send(new ClientboundSetEntityDataPacket(id, buildBlockMetadata(
                        state, realRelative, scale, 0, 0, INTERPOLATION, (byte) 0,
                        Display.NO_BRIGHTNESS_OVERRIDE, viewRange, 0.0f, 0.0f, glowColor, true)));
            });
        }
    }

    public void refreshBlockDisplay(ServerPlayerConnection conn, BlockState state, Vec3 translation, Vec3 scale, int glowColor) {
        refreshBlockDisplay(conn, state, 0, 0, INTERPOLATION, translation, scale,
                (byte) 0, Display.NO_BRIGHTNESS_OVERRIDE, VIEW_RANGE, 0.0f, 0.0f, glowColor, true);
    }

    @SuppressWarnings("all")
    void refreshBlockDisplay(
            @NotNull ServerPlayerConnection conn, BlockState state,
            int posRotInterval, int transformStartDelta, int transformDuration,
            @NotNull Vec3 translation, @NotNull Vec3 scale,
            byte billboard, int brightness, float viewRange,
            float shadowRadius, float shadowStrength, int glowColor, boolean noGravity
    ) {
        Vec3 t = translation;
        Vec3 anchor = anchors.get(conn);
        if (anchor != null && anchor != pos) t = pos.subtract(anchor).add(translation);
        conn.send(new ClientboundSetEntityDataPacket(id, buildBlockMetadata(
                state, t, scale, posRotInterval, transformStartDelta, transformDuration,
                billboard, brightness, viewRange, shadowRadius, shadowStrength, glowColor, noGravity)));
    }

    private static List<SynchedEntityData.DataValue<?>> buildBlockMetadata(
            BlockState state, Vec3 translation, Vec3 scale,
            int posRotInterval, int transformStartDelta, int transformDuration,
            byte billboard, int brightness, float viewRange,
            float shadowRadius, float shadowStrength, int glowColor, boolean noGravity
    ) {
        List<SynchedEntityData.DataValue<?>> values = new ArrayList<>();
        values.add(data(DATA_POS_ROT_INTERVAL, posRotInterval));
        values.add(data(DATA_TRANSFORM_START_DELTA, transformStartDelta));
        values.add(data(DATA_TRANSFORM_DURATION, transformDuration));
        values.add(data(DATA_TRANSLATION, translation.toVector3f()));
        values.add(data(DATA_SCALE, scale.toVector3f()));
        values.add(data(DATA_BILLBOARD, billboard));
        values.add(data(DATA_BRIGHTNESS, brightness));
        values.add(data(DATA_VIEW_RANGE, viewRange));
        values.add(data(DATA_SHADOW_RADIUS, shadowRadius));
        values.add(data(DATA_SHADOW_STRENGTH, shadowStrength));
        values.add(data(DATA_GLOW_COLOR, glowColor));
        values.add(data(DATA_BLOCK_STATE, state));
        values.add(data(DATA_NO_GRAVITY, noGravity));
        return values;
    }



    public void spawnTextDisplay(ServerPlayerConnection conn, Component text, Vec3 translation, Vec3 scale, int background) {
        spawnTextDisplay(conn, text, 0, 0, INTERPOLATION, translation, scale,
                (byte) 0, Display.NO_BRIGHTNESS_OVERRIDE, VIEW_RANGE, 0.0f, 0.0f,
                background, 200, (byte) -1, (byte) 0, true);
    }

    void spawnTextDisplay(
            @NotNull ServerPlayerConnection conn, @NotNull Component text,
            int posRotInterval, int transformStartDelta, int transformDuration,
            @NotNull Vec3 translation, @NotNull Vec3 scale,
            byte billboard, int brightness, float viewRange,
            float shadowRadius, float shadowStrength, int background,
            int lineWidth, byte textOpacity, byte styleFlags, boolean noGravity
    ) {
        final Vec3 anchor;
        if (RenderConstants.FORCE_LOAD) {
            ServerPlayer p = conn.getPlayer();
            anchor = p.getEyePosition().add(p.getLookAngle().scale(FORCE_LOAD_DISTANCE));
        } else {
            anchor = pos;
        }
        anchors.put(conn, anchor);

        conn.send(new ClientboundAddEntityPacket(
                id, UUID.randomUUID(), anchor.x, anchor.y, anchor.z, 0f, 0f,
                //#if MC<260200
                EntityType.TEXT_DISPLAY
                //#else
                //$$ net.minecraft.world.entity.EntityTypes.TEXT_DISPLAY
                //#endif
                ,
                INTERPOLATION, Vec3.ZERO, 0.0d));

        conn.send(new ClientboundSetEntityDataPacket(id, buildTextMetadata(
                text, translation, scale, posRotInterval, transformStartDelta, transformDuration,
                billboard, brightness, viewRange, shadowRadius, shadowStrength,
                background, lineWidth, textOpacity, styleFlags, noGravity)));

        if (RenderConstants.FORCE_LOAD) {
            ServerPlayer p = conn.getPlayer();
            final Vec3 realRelative = pos.subtract(anchor).add(translation);
            p.server.execute(() -> {
                if (anchors.get(conn) != anchor) return;
                conn.send(new ClientboundSetEntityDataPacket(id, buildTextMetadata(
                        text, realRelative, scale, 0, 0, INTERPOLATION, (byte) 0,
                        Display.NO_BRIGHTNESS_OVERRIDE, viewRange, 0.0f, 0.0f,
                        background, lineWidth, textOpacity, styleFlags, true)));
            });
        }
    }

    public void refreshTextDisplay(ServerPlayerConnection conn, Component text, Vec3 translation, Vec3 scale, int background) {
        refreshTextDisplay(conn, text, 0, 0, INTERPOLATION, translation, scale,
                (byte) 0, Display.NO_BRIGHTNESS_OVERRIDE, VIEW_RANGE, 0.0f, 0.0f,
                background, 200, (byte) -1, (byte) 0, true);
    }

    @SuppressWarnings("all")
    void refreshTextDisplay(
            @NotNull ServerPlayerConnection conn, @NotNull Component text,
            int posRotInterval, int transformStartDelta, int transformDuration,
            @NotNull Vec3 translation, @NotNull Vec3 scale,
            byte billboard, int brightness, float viewRange,
            float shadowRadius, float shadowStrength, int background,
            int lineWidth, byte textOpacity, byte styleFlags, boolean noGravity
    ) {
        Vec3 t = translation;
        Vec3 anchor = anchors.get(conn);
        if (anchor != null && anchor != pos) t = pos.subtract(anchor).add(translation);
        conn.send(new ClientboundSetEntityDataPacket(id, buildTextMetadata(
                text, t, scale, posRotInterval, transformStartDelta, transformDuration,
                billboard, brightness, viewRange, shadowRadius, shadowStrength,
                background, lineWidth, textOpacity, styleFlags, noGravity)));
    }

    private static List<SynchedEntityData.DataValue<?>> buildTextMetadata(
            @NotNull Component text, Vec3 translation, Vec3 scale,
            int posRotInterval, int transformStartDelta, int transformDuration,
            byte billboard, int brightness, float viewRange,
            float shadowRadius, float shadowStrength, int background,
            int lineWidth, byte textOpacity, byte styleFlags, boolean noGravity
    ) {
        List<SynchedEntityData.DataValue<?>> values = new ArrayList<>();
        values.add(data(DATA_POS_ROT_INTERVAL, posRotInterval));
        values.add(data(DATA_TRANSFORM_START_DELTA, transformStartDelta));
        values.add(data(DATA_TRANSFORM_DURATION, transformDuration));
        values.add(data(DATA_TRANSLATION, translation.toVector3f()));
        values.add(data(DATA_SCALE, scale.toVector3f()));
        values.add(data(DATA_BILLBOARD, billboard));
        values.add(data(DATA_BRIGHTNESS, brightness));
        values.add(data(DATA_VIEW_RANGE, viewRange));
        values.add(data(DATA_SHADOW_RADIUS, shadowRadius));
        values.add(data(DATA_SHADOW_STRENGTH, shadowStrength));
        values.add(data(DATA_NO_GRAVITY, noGravity));
        values.add(data(DATA_TEXT, text));
        values.add(data(DATA_BACKGROUND, background));
        values.add(data(DATA_LINE_WIDTH, lineWidth));
        values.add(data(DATA_TEXT_OPACITY, textOpacity));
        values.add(data(DATA_STYLE_FLAGS, styleFlags));
        return values;
    }

    public void spawnBlockDisplay(ServerPlayerConnection conn, BlockState state, Vec3 translation, Vec3 scale) {
        spawnBlockDisplay(conn, state, translation, scale, -1);
    }

    public void spawnTextDisplay(ServerPlayerConnection conn, Component text, Vec3 translation, Vec3 scale) {
        spawnTextDisplay(conn, text, translation, scale, -1);
    }

    public void despawn(@NotNull ServerPlayerConnection conn) {
        anchors.remove(conn);
        conn.send(new ClientboundRemoveEntitiesPacket(id));
    }

    public static void despawnAll(ServerPlayerConnection conn, int @NotNull ... ids) {
        if (ids.length == 0) return;
        conn.send(new ClientboundRemoveEntitiesPacket(ids));
    }

    @Contract("_, _ -> new")
    private static <T> SynchedEntityData.@NotNull DataValue<T> data(@NotNull EntityDataAccessor<T> accessor, T value) {
        return new SynchedEntityData.DataValue<>(accessor.id(), accessor.serializer(), value);
    }

    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Integer> DATA_POS_ROT_INTERVAL =
            (EntityDataAccessor<Integer>) field(Display.class, "DATA_POS_ROT_INTERPOLATION_DURATION_ID");
    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Integer> DATA_TRANSFORM_START_DELTA =
            (EntityDataAccessor<Integer>) field(Display.class, "DATA_TRANSFORMATION_INTERPOLATION_START_DELTA_TICKS_ID");
    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Integer> DATA_TRANSFORM_DURATION =
            (EntityDataAccessor<Integer>) field(Display.class, "DATA_TRANSFORMATION_INTERPOLATION_DURATION_ID");
    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Vector3f> DATA_TRANSLATION =
            (EntityDataAccessor<Vector3f>) field(Display.class, "DATA_TRANSLATION_ID");
    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Vector3f> DATA_SCALE =
            (EntityDataAccessor<Vector3f>) field(Display.class, "DATA_SCALE_ID");
    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Byte> DATA_BILLBOARD =
            (EntityDataAccessor<Byte>) field(Display.class, "DATA_BILLBOARD_RENDER_CONSTRAINTS_ID");
    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Integer> DATA_BRIGHTNESS =
            (EntityDataAccessor<Integer>) field(Display.class, "DATA_BRIGHTNESS_OVERRIDE_ID");
    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Float> DATA_VIEW_RANGE =
            (EntityDataAccessor<Float>) field(Display.class, "DATA_VIEW_RANGE_ID");
    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Float> DATA_SHADOW_RADIUS =
            (EntityDataAccessor<Float>) field(Display.class, "DATA_SHADOW_RADIUS_ID");
    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Float> DATA_SHADOW_STRENGTH =
            (EntityDataAccessor<Float>) field(Display.class, "DATA_SHADOW_STRENGTH_ID");
    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Integer> DATA_GLOW_COLOR =
            (EntityDataAccessor<Integer>) field(Display.class, "DATA_GLOW_COLOR_OVERRIDE_ID");
    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<BlockState> DATA_BLOCK_STATE =
            (EntityDataAccessor<BlockState>) field(Display.BlockDisplay.class, "DATA_BLOCK_STATE_ID");
    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Boolean> DATA_NO_GRAVITY =
            (EntityDataAccessor<Boolean>) field(Entity.class, "DATA_NO_GRAVITY");
    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Component> DATA_TEXT =
            (EntityDataAccessor<Component>) field(Display.TextDisplay.class, "DATA_TEXT_ID");
    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Integer> DATA_BACKGROUND =
            (EntityDataAccessor<Integer>) field(Display.TextDisplay.class, "DATA_BACKGROUND_COLOR_ID");
    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Integer> DATA_LINE_WIDTH =
            (EntityDataAccessor<Integer>) field(Display.TextDisplay.class, "DATA_LINE_WIDTH_ID");
    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Byte> DATA_TEXT_OPACITY =
            (EntityDataAccessor<Byte>) field(Display.TextDisplay.class, "DATA_TEXT_OPACITY_ID");
    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<Byte> DATA_STYLE_FLAGS =
            (EntityDataAccessor<Byte>) field(Display.TextDisplay.class, "DATA_STYLE_FLAGS_ID");

    private static Object field(Class<?> owner, String name) {
        try {
            java.lang.reflect.Field f = owner.getDeclaredField(name);
            f.setAccessible(true);
            return f.get(null);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }
    
    // builders

    public final class BlockDisplayBuilder {
        private final ServerPlayerConnection conn;
        private final BlockState state;
        private int posRotInterval = 0, transformStartDelta = 0, transformDuration = INTERPOLATION;
        private Vec3 translation = Vec3.ZERO;
        private Vec3 scale = new Vec3(1.0, 1.0, 1.0);
        private byte billboard = 0;
        private int brightness = Display.NO_BRIGHTNESS_OVERRIDE;
        private float viewRange = VIEW_RANGE;
        private float shadowRadius = 0.0f, shadowStrength = 0.0f;
        private int glowColor = -1;
        private boolean noGravity = true;

        private BlockDisplayBuilder(ServerPlayerConnection conn, BlockState state) {
            this.conn = conn; this.state = state;
        }

        public BlockDisplayBuilder posRotInterval(int v) { this.posRotInterval = v; return this; }
        public BlockDisplayBuilder transformStartDelta(int v) { this.transformStartDelta = v; return this; }
        public BlockDisplayBuilder transformDuration(int v) { this.transformDuration = v; return this; }
        public BlockDisplayBuilder translation(Vec3 v) { this.translation = v; return this; }
        public BlockDisplayBuilder scale(Vec3 v) { this.scale = v; return this; }
        public BlockDisplayBuilder billboard(byte v) { this.billboard = v; return this; }
        public BlockDisplayBuilder brightness(int v) { this.brightness = v; return this; }
        public BlockDisplayBuilder viewRange(float v) { this.viewRange = v; return this; }
        public BlockDisplayBuilder shadowRadius(float v) { this.shadowRadius = v; return this; }
        public BlockDisplayBuilder shadowStrength(float v) { this.shadowStrength = v; return this; }
        public BlockDisplayBuilder glowColor(int v) { this.glowColor = v; return this; }
        public BlockDisplayBuilder noGravity(boolean v) { this.noGravity = v; return this; }

        public void spawn() {
            FakeEntity.this.spawnBlockDisplay(conn, state, posRotInterval, transformStartDelta,
                    transformDuration, translation, scale, billboard, brightness, viewRange,
                    shadowRadius, shadowStrength, glowColor, noGravity);
        }
        public FakeEntity finish() { spawn(); return FakeEntity.this; }
    }

    public final class TextDisplayBuilder {
        private final ServerPlayerConnection conn;
        private final Component text;
        private int posRotInterval = 0, transformStartDelta = 0, transformDuration = INTERPOLATION;
        private Vec3 translation = Vec3.ZERO;
        private Vec3 scale = new Vec3(1.0, 1.0, 1.0);
        private byte billboard = 0;
        private int brightness = Display.NO_BRIGHTNESS_OVERRIDE;
        private float viewRange = VIEW_RANGE;
        private float shadowRadius = 0.0f, shadowStrength = 0.0f;
        private int background = -1;
        private int lineWidth = 200;
        private byte textOpacity = (byte) -1;
        private byte styleFlags = 0;
        private boolean noGravity = true;

        private TextDisplayBuilder(ServerPlayerConnection conn, Component text) {
            this.conn = conn; this.text = text;
        }

        public TextDisplayBuilder posRotInterval(int v) { this.posRotInterval = v; return this; }
        public TextDisplayBuilder transformStartDelta(int v) { this.transformStartDelta = v; return this; }
        public TextDisplayBuilder transformDuration(int v) { this.transformDuration = v; return this; }
        public TextDisplayBuilder translation(Vec3 v) { this.translation = v; return this; }
        public TextDisplayBuilder scale(Vec3 v) { this.scale = v; return this; }
        public TextDisplayBuilder billboard(byte v) { this.billboard = v; return this; }
        public TextDisplayBuilder brightness(int v) { this.brightness = v; return this; }
        public TextDisplayBuilder viewRange(float v) { this.viewRange = v; return this; }
        public TextDisplayBuilder shadowRadius(float v) { this.shadowRadius = v; return this; }
        public TextDisplayBuilder shadowStrength(float v) { this.shadowStrength = v; return this; }
        public TextDisplayBuilder background(int v) { this.background = v; return this; }
        public TextDisplayBuilder lineWidth(int v) { this.lineWidth = v; return this; }
        public TextDisplayBuilder textOpacity(byte v) { this.textOpacity = v; return this; }
        public TextDisplayBuilder styleFlags(byte v) { this.styleFlags = v; return this; }
        public TextDisplayBuilder noGravity(boolean v) { this.noGravity = v; return this; }

        public void spawn() {
            FakeEntity.this.spawnTextDisplay(conn, text, posRotInterval, transformStartDelta,
                    transformDuration, translation, scale, billboard, brightness, viewRange,
                    shadowRadius, shadowStrength, background, lineWidth, textOpacity,
                    styleFlags, noGravity);
        }
        public FakeEntity finish() { spawn(); return FakeEntity.this; }
    }
}