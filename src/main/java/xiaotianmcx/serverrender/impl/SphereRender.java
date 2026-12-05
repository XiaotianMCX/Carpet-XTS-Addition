package xiaotianmcx.serverrender.impl;

import net.minecraft.server.network.ServerPlayerConnection;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import xiaotianmcx.serverrender.ColoredRender;
import xiaotianmcx.serverrender.FakeEntity;
import xiaotianmcx.serverrender.ServerRender;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Renders a sphere as {@value #RINGS} latitude rings of {@value #SEGMENTS} segments each,
 * using one {@code block_display} per segment.
 *
 * @author XiaotianMCX
 */
public class SphereRender implements ColoredRender {

    private static final BlockState EDGE_STATE = Blocks.LIGHT.defaultBlockState();
    private static final float THICKNESS = 0.02f;
    private static final int RINGS = 3;
    private static final int SEGMENTS = 24;

    private final Vec3 center;
    private final double radius;
    private int color;
    private final ResourceKey<Level> dimension;
    private final AABB bounds;
    private final FakeEntity[] edges;
    private final Set<ServerPlayerConnection> viewers = new HashSet<>();

    private boolean rendering = false;
    private boolean hideable = false;
    private ServerPlayerConnection connection = null;

    /**
     * Creates a sphere render.
     *
     * @param center    the sphere centre in world space
     * @param radius    the sphere radius
     * @param color     the ARGB glow colour override
     * @param dimension the dimension this sphere belongs to
     */
    public SphereRender(Vec3 center, double radius, int color, ResourceKey<Level> dimension) {
        this.center = center;
        this.radius = radius;
        this.color = color;
        this.dimension = dimension;
        this.bounds = new AABB(
                center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius
        );
        this.edges = new FakeEntity[RINGS * SEGMENTS];
        for (int i = 0; i < edges.length; i++) edges[i] = new FakeEntity(Vec3.ZERO);
    }

    /**
     * Creates a sphere render with the default white colour.
     *
     * @param center    the sphere centre in world space
     * @param radius    the sphere radius
     * @param dimension the dimension this sphere belongs to
     */
    public SphereRender(Vec3 center, double radius, ResourceKey<Level> dimension) {
        this(center, radius, 0xFFFFFFFF, dimension);
    }

    /**
     * @return the sphere centre
     */
    public Vec3 center() {
        return center;
    }

    /**
     * @return the sphere radius
     */
    public double radius() {
        return radius;
    }

    /**
     * @return the sphere bounds, useful for containment checks and rendering culling
     */
    public AABB bounds() {
        return bounds;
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
        doRemove(connection);
    }

    @Override
    public void removeRender(ServerPlayerConnection connection, boolean notify) {
        removeRender(connection);
    }

    @Override
    public ServerPlayerConnection connections() {
        return connection;
    }

    @Override
    public Set<ServerPlayerConnection> viewers() {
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
        if (!this.dimension.equals(dimension)) return false;
        return pos.distanceToSqr(center) <= radius * radius;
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
            doRemove(c);
            doRender(c);
        }
    }

    private void doRender(ServerPlayerConnection conn) {
        int i = 0;
        for (Segment s : buildSegments()) {
            FakeEntity fake = edges[i++];
            Vec3 t = s.from.subtract(fake.pos());
            fake.spawn(conn, EDGE_STATE, t, scale(s.from, s.to), color);
        }
    }

    private void doRemove(ServerPlayerConnection conn) {
        int[] ids = new int[edges.length];
        for (int i = 0; i < edges.length; i++) ids[i] = edges[i].id();
        FakeEntity.despawnAll(conn, ids);
    }

    private static Vec3 scale(Vec3 from, Vec3 to) {
        double len = from.distanceTo(to);
        double dx = Math.abs(to.x - from.x);
        double dy = Math.abs(to.y - from.y);
        double dz = Math.abs(to.z - from.z);
        if (dx >= dy && dx >= dz) return new Vec3(len, THICKNESS, THICKNESS);
        if (dy >= dx && dy >= dz) return new Vec3(THICKNESS, len, THICKNESS);
        return new Vec3(THICKNESS, THICKNESS, len);
    }

    @Override
    public ColorRGBA getColor() {
        return new ColorRGBA(color);
    }

    @Override
    public void setColor(@NotNull ColorRGBA color) {
        this.color = color.rgba();
    }

    private record Segment(Vec3 from, Vec3 to) {}

    private List<Segment> buildSegments() {
        List<Segment> out = new ArrayList<>(edges.length);
        for (int ring = 0; ring < RINGS; ring++) {
            double phi = Math.PI * (ring + 1) / (RINGS + 1);
            double ry = radius * Math.cos(phi);
            double rr = radius * Math.sin(phi);
            for (int i = 0; i < SEGMENTS; i++) {
                double a1 = 2.0 * Math.PI * i / SEGMENTS;
                double a2 = 2.0 * Math.PI * (i + 1) / SEGMENTS;
                out.add(new Segment(
                        new Vec3(center.x + rr * Math.cos(a1), center.y + ry, center.z + rr * Math.sin(a1)),
                        new Vec3(center.x + rr * Math.cos(a2), center.y + ry, center.z + rr * Math.sin(a2))
                ));
            }
        }
        return out;
    }
}
