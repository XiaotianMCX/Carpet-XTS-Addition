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
import xiaotianmcx.serverrender.bases.ColoredRender;
import xiaotianmcx.serverrender.FakeEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Renders a sphere as latitude and longitude wireframe lines.
 *
 * <p>Each segment is displayed using one {@code block_display} fake entity.</p>
 *
 * <p>The sphere is server-side-only. No real entities are spawned, ticked,
 * or persisted on the server.</p>
 *
 * @author XiaotianMCX
 */

public class SphereRender implements ColoredRender {

    private static final float THICKNESS = 0.02f;

    private static final int DEFAULT_RINGS = 3;
    private static final int DEFAULT_SEGMENTS = 24;
    private static final int DEFAULT_MERIDIANS = 12;
    private static final int DEFAULT_MERIDIAN_SEGMENTS = 16;

    private final Vec3 center;
    private final double radius;
    private final ResourceKey<Level> dimension;
    private final AABB bounds;

    private final int rings;
    private final int segments;
    private final int meridians;
    private final int meridianSegments;

    private final List<Segment> segmentsCache;
    private final FakeEntity[] edges;

    private final Set<ServerPlayerConnection> viewers = ConcurrentHashMap.newKeySet();

    private int color;
    private BlockState edgeState;
    private boolean rendering = false;
    private boolean hideable = false;

    /**
     * Creates a sphere render.
     *
     * @param center    the sphere centre in world space
     * @param radius    the sphere radius
     * @param color     the ARGB glow colour override
     * @param dimension the dimension this sphere belongs to
     */
    public SphereRender(Vec3 center, double radius, int color, ResourceKey<Level> dimension) {
        this(
                center,
                radius,
                color,
                dimension,
                DEFAULT_RINGS,
                DEFAULT_SEGMENTS,
                DEFAULT_MERIDIANS,
                DEFAULT_MERIDIAN_SEGMENTS
        );
    }

    /**
     * Creates a sphere render with custom wireframe resolution.
     *
     * @param center           the sphere centre in world space
     * @param radius           the sphere radius
     * @param color            the ARGB glow colour override
     * @param dimension        the dimension this sphere belongs to
     * @param rings            the number of latitude rings
     * @param segments         the number of segments per latitude ring
     * @param meridians        the number of longitude lines
     * @param meridianSegments the number of segments per longitude line
     */
    public SphereRender(
            Vec3 center,
            double radius,
            int color,
            ResourceKey<Level> dimension,
            int rings,
            int segments,
            int meridians,
            int meridianSegments
    ) {
        if (radius <= 0.0) {
            throw new IllegalArgumentException("radius must be > 0");
        }
        if (rings < 0) {
            throw new IllegalArgumentException("rings must be >= 0");
        }
        if (segments < 3) {
            throw new IllegalArgumentException("segments must be >= 3");
        }
        if (meridians < 0) {
            throw new IllegalArgumentException("meridians must be >= 0");
        }
        if (meridianSegments < 2) {
            throw new IllegalArgumentException("meridianSegments must be >= 2");
        }

        this.center = center;
        this.radius = radius;
        this.color = color;
        this.dimension = dimension;
        this.edgeState = ColoredRender.ColorToBlock.nearestBlock(color);

        this.rings = rings;
        this.segments = segments;
        this.meridians = meridians;
        this.meridianSegments = meridianSegments;

        this.bounds = new AABB(
                center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius
        );

        this.segmentsCache = buildSegments();

        this.edges = new FakeEntity[segmentsCache.size()];
        for (int i = 0; i < edges.length; i++) {
            edges[i] = new FakeEntity(segmentsCache.get(i).from);
        }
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

    /**
     * @return the latitude ring count
     */
    public int rings() {
        return rings;
    }

    /**
     * @return the segment count per latitude ring
     */
    public int segments() {
        return segments;
    }

    /**
     * @return the longitude line count
     */
    public int meridians() {
        return meridians;
    }

    /**
     * @return the segment count per longitude line
     */
    public int meridianSegments() {
        return meridianSegments;
    }

    /**
     * @return the total fake entity count used by this sphere
     */
    public int edgeCount() {
        return edges.length;
    }

    @Override
    public void renderStart() {
        if (rendering) return;

        rendering = true;
        for (ServerPlayerConnection c : viewerSnapshot()) {
            doRender(c);
        }
    }

    @Override
    public void renderStop() {
        if (!rendering) return;

        rendering = false;
        for (ServerPlayerConnection c : viewerSnapshot()) {
            doRemove(c);
        }
    }

    @Override
    public void renderTo(ServerPlayerConnection connection) {
        if (connection == null) return;
        if (!viewers.add(connection)) return;

        if (rendering) {
            doRender(connection);
        }
    }

    @Override
    public void removeRender(ServerPlayerConnection connection) {
        removeRender(connection, false);
    }

    @Override
    public void removeRender(ServerPlayerConnection connection, boolean notify) {
        if (connection == null) return;
        if (!viewers.remove(connection)) return;

        doRemove(connection);

        if (notify) {
            onViewerRemoved(connection);
        }
    }

    /**
     * Called after a viewer is removed with notification enabled.
     *
     * @param connection the removed viewer connection
     */
    protected void onViewerRemoved(ServerPlayerConnection connection) {
        // Hook for subclasses or external handlers.
    }

    @Override
    public Set<ServerPlayerConnection> connections() {
        return Collections.unmodifiableSet(viewers);
    }

    @Override
    public boolean isShowingTo(ServerPlayerConnection connection) {
        return connection != null && viewers.contains(connection);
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
        if (dimension == null || pos == null) return false;
        if (this.dimension != null && !this.dimension.equals(dimension)) return false;
        return pos.distanceToSqr(center) <= radius * radius;
    }

    @Override
    public int id() {
        return edges.length == 0 ? -1 : edges[0].id();
    }

    @Override
    public ResourceKey<Level> dimension() {
        return dimension;
    }

    @Override
    public void update() {
        if (segmentsCache.size() != edges.length) {
            throw new IllegalStateException("Segment count changed after initialization");
        }

        for (ServerPlayerConnection c : viewerSnapshot()) {
            if (!rendering) continue;
            doRefresh(c);
        }
    }

    private void doRender(ServerPlayerConnection conn) {
        int i = 0;
        for (Segment segment : segmentsCache) {
            FakeEntity fake = edges[i++];
            Vec3 translation = Vec3.ZERO;
            Vec3 scale = scale(segment.from, segment.to);

            fake.spawnBlockDisplay(conn, edgeState, translation, scale, color);
        }
    }

    private void doRefresh(ServerPlayerConnection conn) {
        int i = 0;
        for (Segment segment : segmentsCache) {
            FakeEntity fake = edges[i++];
            Vec3 translation = Vec3.ZERO;
            Vec3 scale = scale(segment.from, segment.to);

            fake.refreshBlockDisplay(conn, edgeState, translation, scale, color);
        }
    }

    private void doRemove(ServerPlayerConnection conn) {
        int[] ids = new int[edges.length];
        for (int i = 0; i < edges.length; i++) {
            ids[i] = edges[i].id();
        }
        FakeEntity.despawnAll(conn, ids);
    }

    private List<ServerPlayerConnection> viewerSnapshot() {
        return new ArrayList<>(viewers);
    }

    private static Vec3 scale(Vec3 from, Vec3 to) {
        double len = from.distanceTo(to);

        if (len <= 1.0E-6) {
            return new Vec3(THICKNESS, THICKNESS, THICKNESS);
        }

        double dx = Math.abs(to.x - from.x);
        double dy = Math.abs(to.y - from.y);
        double dz = Math.abs(to.z - from.z);

        if (dx >= dy && dx >= dz) {
            return new Vec3(len, THICKNESS, THICKNESS);
        }
        if (dy >= dx && dy >= dz) {
            return new Vec3(THICKNESS, len, THICKNESS);
        }
        return new Vec3(THICKNESS, THICKNESS, len);
    }

    @Override
    public ColorRGBA getColor() {
        return new ColorRGBA(color);
    }

    @Override
    public void setColor(@NotNull ColorRGBA color) {
        this.color = color.rgba();
        this.edgeState = ColoredRender.ColorToBlock.nearestBlock(this.color);
        if (rendering) {
            update();
        }
    }

    private List<Segment> buildSegments() {
        List<Segment> out = new ArrayList<>();

        buildLatitudeSegments(out);
        buildMeridianSegments(out);

        return List.copyOf(out);
    }

    private void buildLatitudeSegments(List<Segment> out) {
        for (int ring = 0; ring < rings; ring++) {
            double phi = Math.PI * (ring + 1) / (rings + 1);

            double ry = radius * Math.cos(phi);
            double rr = radius * Math.sin(phi);

            for (int i = 0; i < segments; i++) {
                double a1 = 2.0 * Math.PI * i / segments;
                double a2 = 2.0 * Math.PI * (i + 1) / segments;

                out.add(new Segment(
                        new Vec3(
                                center.x + rr * Math.cos(a1),
                                center.y + ry,
                                center.z + rr * Math.sin(a1)
                        ),
                        new Vec3(
                                center.x + rr * Math.cos(a2),
                                center.y + ry,
                                center.z + rr * Math.sin(a2)
                        )
                ));
            }
        }
    }

    private void buildMeridianSegments(List<Segment> out) {
        for (int m = 0; m < meridians; m++) {
            double theta = 2.0 * Math.PI * m / meridians;

            for (int i = 0; i < meridianSegments; i++) {
                double p1 = Math.PI * i / meridianSegments;
                double p2 = Math.PI * (i + 1) / meridianSegments;

                out.add(new Segment(
                        spherePoint(theta, p1),
                        spherePoint(theta, p2)
                ));
            }
        }
    }

    private Vec3 spherePoint(double theta, double phi) {
        return new Vec3(
                center.x + radius * Math.sin(phi) * Math.cos(theta),
                center.y + radius * Math.cos(phi),
                center.z + radius * Math.sin(phi) * Math.sin(theta)
        );
    }

    private record Segment(Vec3 from, Vec3 to) {
    }
}