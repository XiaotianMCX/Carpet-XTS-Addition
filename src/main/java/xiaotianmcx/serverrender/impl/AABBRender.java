package xiaotianmcx.serverrender.impl;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.network.ServerPlayerConnection;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.UnmodifiableView;
import xiaotianmcx.serverrender.bases.ColoredRender;
import xiaotianmcx.serverrender.FakeEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Renders an {@link AABB} as a wireframe box made of 12 {@code block_display} edges.
 *
 * @author XiaotianMCX
 */
public class AABBRender implements ColoredRender {

    private static final BlockState EDGE_STATE = Blocks.DIAMOND_BLOCK.defaultBlockState();
    private static final float THICKNESS = 0.05f;

    private final AABB box;
    private int color;
    private final ResourceKey<Level> dimension;
    private final FakeEntity[] edges;
    private final Set<ServerPlayerConnection> viewers = new HashSet<>();
    private final Set<ServerPlayerConnection> spawned = new HashSet<>();

    private boolean rendering = false;
    private boolean hideable = false;

    /**
     * Creates a box render.
     *
     * @param box       the world-space bounds
     * @param color     the ARGB glow colour override
     * @param dimension the dimension this box belongs to
     */
    public AABBRender(AABB box, int color, ResourceKey<Level> dimension) {
        this.box = box;
        this.color = color;
        this.dimension = dimension;
        this.edges = new FakeEntity[12];
        for (int i = 0; i < 12; i++) edges[i] = new FakeEntity(Vec3.ZERO);
    }

    /**
     * Creates a box render with the default white colour.
     *
     * @param box       the world-space bounds
     * @param dimension the dimension this box belongs to
     */
    public AABBRender(AABB box, ResourceKey<Level> dimension) {
        this(box, 0xFFFFFFFF, dimension);
    }

    /**
     * @return the rendered box
     */
    public AABB box() {
        return box;
    }

    @Override
    public void renderStart() {
        if (rendering) return;
        rendering = true;
        for (ServerPlayerConnection c : viewers) doRender(c);
    }

    @Override
    public void renderStop() {
        if (!rendering) return;
        rendering = false;
        for (ServerPlayerConnection c : viewers) doRemove(c);
    }

    @Override
    public void renderTo(ServerPlayerConnection connection) {
        if (!viewers.add(connection)) return;
        if (rendering) doRender(connection);
    }

    @Override
    public void removeRender(ServerPlayerConnection connection) {
        if (!viewers.remove(connection)) return;
        spawned.remove(connection);
        doRemove(connection);
    }

    @Override
    public void removeRender(ServerPlayerConnection connection, boolean notify) {
        removeRender(connection);
    }

    @Override
    public @UnmodifiableView Set<ServerPlayerConnection> connections() {
        return Collections.unmodifiableSet(viewers);
    }

    @Override
    public boolean isShowingTo(ServerPlayerConnection connection) {
        return viewers.contains(connection);
    }

    @Override
    public void hideable() {
        this.hideable = true;
    }

    @Override
    public void hideable(boolean hideable) {
        this.hideable = hideable;
    }

    @Override
    public boolean isHideable() {
        return hideable;
    }

    @Override
    public boolean isRendering() {
        return rendering;
    }

    @Override
    public boolean isVisible(ServerPlayerConnection connection, Vec3 pos, ResourceKey<Level> dimension) {
        if (this.dimension == null || dimension == null) return false;
        if (!this.dimension.equals(dimension)) return false;
        return box.contains(pos);
    }

    @Override
    public int id() {
        return edges[0].id();
    }

    @Override
    public ResourceKey<Level> dimension() {
        return dimension;
    }

    @Override
    public void update() {
        for (ServerPlayerConnection c : viewers) {
            if (spawned.contains(c)) {
                doRefresh(c);
            } else {
                doRender(c);
            }
        }
    }

    private void doRender(ServerPlayerConnection conn) {
        int i = 0;
        for (Edge e : buildEdges()) {
            FakeEntity fake = edges[i++];
            Vec3 t = translationFor(e);
            fake.spawnBlockDisplay(conn, EDGE_STATE, t, scale(len(e), e.axis), color);
        }
        spawned.add(conn);
    }

    private void doRefresh(ServerPlayerConnection conn) {
        int i = 0;
        for (Edge e : buildEdges()) {
            FakeEntity fake = edges[i++];
            Vec3 t = translationFor(e);
            fake.refreshBlockDisplay(conn, EDGE_STATE, t, scale(len(e), e.axis), color);
        }
    }

    /**
     * block_display scales from the model's min corner (0,0,0).
     * translation must place that corner, then the cube grows toward +axis.
     */
    private static Vec3 translationFor(Edge e) {
        return switch (e.axis) {
            case X -> new Vec3(e.from.x, e.from.y - THICKNESS / 2.0, e.from.z - THICKNESS / 2.0);
            case Y -> new Vec3(e.from.x - THICKNESS / 2.0, e.from.y, e.from.z - THICKNESS / 2.0);
            case Z -> new Vec3(e.from.x - THICKNESS / 2.0, e.from.y - THICKNESS / 2.0, e.from.z);
        };
    }

    private void doRemove(ServerPlayerConnection conn) {
        int[] ids = new int[edges.length];
        for (int i = 0; i < edges.length; i++) ids[i] = edges[i].id();
        FakeEntity.despawnAll(conn, ids);
        spawned.remove(conn);
    }

    private static Vec3 scale(Edge e) {
        return scale(e.from.distanceTo(e.to), e.axis);
    }

    private static Vec3 scale(double len, Axis axis) {
        return switch (axis) {
            case X -> new Vec3(len, THICKNESS, THICKNESS);
            case Y -> new Vec3(THICKNESS, len, THICKNESS);
            case Z -> new Vec3(THICKNESS, THICKNESS, len);
        };
    }

    private static double len(Edge e) {
        return e.from.distanceTo(e.to);
    }

    @Override
    public ColorRGBA getColor() {
        return new ColorRGBA(color);
    }

    @Override
    public void setColor(ColorRGBA color) {
        this.color = color.rgba();
    }

    private enum Axis { X, Y, Z }

    private record Edge(Vec3 from, Vec3 to, Axis axis) {}

    private @NotNull List<Edge> buildEdges() {
        double x0 = box.minX, y0 = box.minY, z0 = box.minZ;
        double x1 = box.maxX, y1 = box.maxY, z1 = box.maxZ;
        List<Edge> e = new ArrayList<>(12);

        // bottom (y0)
        e.add(new Edge(v(x0, y0, z0), v(x1, y0, z0), Axis.X));
        e.add(new Edge(v(x0, y0, z1), v(x1, y0, z1), Axis.X));
        e.add(new Edge(v(x0, y0, z0), v(x0, y0, z1), Axis.Z));
        e.add(new Edge(v(x1, y0, z0), v(x1, y0, z1), Axis.Z));

        // top (y1)
        e.add(new Edge(v(x0, y1, z0), v(x1, y1, z0), Axis.X));
        e.add(new Edge(v(x0, y1, z1), v(x1, y1, z1), Axis.X));
        e.add(new Edge(v(x0, y1, z0), v(x0, y1, z1), Axis.Z));
        e.add(new Edge(v(x1, y1, z0), v(x1, y1, z1), Axis.Z));

        // vertical (Y)
        e.add(new Edge(v(x0, y0, z0), v(x0, y1, z0), Axis.Y));
        e.add(new Edge(v(x1, y0, z0), v(x1, y1, z0), Axis.Y));
        e.add(new Edge(v(x0, y0, z1), v(x0, y1, z1), Axis.Y));
        e.add(new Edge(v(x1, y0, z1), v(x1, y1, z1), Axis.Y));

        return e;
    }

    private static Vec3 v(double x, double y, double z) {
        return new Vec3(x, y, z);
    }
}