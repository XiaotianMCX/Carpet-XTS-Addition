package xiaotianmcx.serverrender;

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
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * A single server-side-only display entity.
 *
 * <p>Each instance owns a fake entity id. Spawning just sends
 * {@link ClientboundAddEntityPacket} + {@link ClientboundSetEntityDataPacket} to a viewer;
 * despawning sends {@link ClientboundRemoveEntitiesPacket}. No entity is ever created on the server.</p>
 *
 * <p>Ids are allocated from {@code 1_900_000_000} downwards. This range is far above the range
 * real server entity ids reach in practice, and stays positive so client mods that reject negative
 * ids still work.</p>
 *
 * @author XiaotianMCX
 */
public final class FakeEntity {

    private static final int ID_BASE = 1_900_000_000;
    private static final AtomicInteger ID_GEN = new AtomicInteger(ID_BASE);
    private static final UUID NIL_UUID = new UUID(0L, 0L);

    private final int id;
    private final Vec3 pos;

    public FakeEntity(Vec3 pos) {
        this.id = nextId();
        this.pos = pos;
    }

    private static int nextId() {
        int id = ID_GEN.decrementAndGet();
        if (id < 100_000_000) {
            ID_GEN.set(ID_BASE);
            id = ID_GEN.decrementAndGet();
        }
        return id;
    }

    public int id() {
        return id;
    }

    public Vec3 pos() {
        return pos;
    }

    /**
     * Sends spawn + metadata packets to the given viewer.
     *
     * @param conn        the viewer connection
     * @param state       the block state to display
     * @param translation translation relative to the anchor position
     * @param scale       the display scale
     * @param glowColor   the glow colour override, or {@code -1} for none
     */
    public void spawn(ServerPlayerConnection conn, BlockState state, Vec3 translation, Vec3 scale, int glowColor) {
        conn.send(new ClientboundAddEntityPacket(
                id, NIL_UUID, pos.x, pos.y, pos.z, 0f, 0f,
                //#if MC<260200
                EntityType.BLOCK_DISPLAY
                //#else
                //$$ net.minecraft.world.entity.EntityTypes.BLOCK_DISPLAY
                //#endif
                , 0, Vec3.ZERO, 0.0d
        ));

        List<SynchedEntityData.DataValue<?>> values = new ArrayList<>();
        values.add(data(DATA_POS_ROT_INTERVAL, 0));
        values.add(data(DATA_TRANSFORM_START_DELTA, 0));
        values.add(data(DATA_TRANSFORM_DURATION, 0));
        values.add(data(DATA_TRANSLATION, translation.toVector3f()));
        values.add(data(DATA_SCALE, scale.toVector3f()));
        values.add(data(DATA_BILLBOARD, (byte) /*Display.BillboardConstraints.FIXED.getId()*/ 0));
        values.add(data(DATA_BRIGHTNESS, Display.NO_BRIGHTNESS_OVERRIDE));
        values.add(data(DATA_VIEW_RANGE, 1.0f));
        values.add(data(DATA_SHADOW_RADIUS, 0.0f));
        values.add(data(DATA_SHADOW_STRENGTH, 0.0f));
        values.add(data(DATA_GLOW_COLOR, glowColor));
        values.add(data(DATA_BLOCK_STATE, state));
        values.add(data(DATA_NO_GRAVITY, true));

        conn.send(new ClientboundSetEntityDataPacket(id, values));
    }

    public void spawn(ServerPlayerConnection conn, BlockState state, Vec3 translation, Vec3 scale) {
        spawn(conn, state, translation, scale, -1);
    }

    public void despawn(ServerPlayerConnection conn) {
        conn.send(new ClientboundRemoveEntitiesPacket(id));
    }

    public static void despawnAll(ServerPlayerConnection conn, int... ids) {
        if (ids.length == 0) return;
        conn.send(new ClientboundRemoveEntitiesPacket(ids));
    }

    private static <T> SynchedEntityData.DataValue<T> data(EntityDataAccessor<T> accessor, T value) {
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

    private static Object field(Class<?> owner, String name) {
        try {
            java.lang.reflect.Field f = owner.getDeclaredField(name);
            f.setAccessible(true);
            return f.get(null);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }
}