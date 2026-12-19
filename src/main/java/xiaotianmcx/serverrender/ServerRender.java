package xiaotianmcx.serverrender;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerPlayerConnection;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;

/**
 * A server-side-only visualisation handle.
 *
 * <p>Implementations draw their shape by sending {@code block_display} packets to {@link ServerPlayerConnection}s.
 * Nothing is spawned on the server, ticked, or written to disk. The server only keeps a set of connections
 * and pushes packets on demand.</p>
 *
 * <p>Lifecycle:</p>
 * <pre>{@code
 * ServerRender r = new AABBRender(box, 0x40FF00FF, level.dimension());
 * r.renderTo(player.connection);   // registerCommand a viewer
 * r.renderStart();                 // start sending (or r.renderStop() to pause)
 * r.removeRender(player.connection);// unregister the viewer, packets are removed
 * }</pre>
 * <p>AI generated document
 * @author XiaotianMCX
 */
@SuppressWarnings("unused")
public interface ServerRender {

    /**
     * Marks this render as active. While active, every currently registered viewer sees the shape.
     * Calling this twice is a no-op.
     */
    void renderStart();

    /**
     * Marks this render as inactive and removes the shape from every registered viewer.
     * Viewers themselves are kept, so a later {@link #renderStart()} restores them.
     */
    void renderStop();

    /**
     * Registers a viewer and, if {@link #isRendering()} is true, immediately sends the shape to it.
     *
     * @param connection the viewer connection
     */
    void renderTo(ServerPlayerConnection connection);

    /**
     * Unregisters a viewer and removes the shape from its client.
     *
     * @param connection the viewer connection
     */
    void removeRender(ServerPlayerConnection connection);

    /**
     * Unregisters a viewer, optionally notifying the caller that removal happened.
     * Default implementation delegates to {@link #removeRender(ServerPlayerConnection)}.
     *
     * @param connection the viewer connection
     * @param notify     whether the caller wants a removal notification hook
     */
    void removeRender(ServerPlayerConnection connection, boolean notify);

    /**
     * Registers multiple connections at once.
     *
     * @param connections the viewer connections
     */
    default void renderTo(Collection<ServerPlayerConnection> connections) {
        for (ServerPlayerConnection c : connections) this.renderTo(c);
    }

    /**
     * Unregisters multiple connections at once.
     *
     * @param connections the viewer connections
     */
    default void removeRender(Collection<ServerPlayerConnection> connections) {
        for (ServerPlayerConnection c : connections) this.removeRender(c);
    }

    /**
     * Returns an unmodifiable view of all registered connections.
     *
     * @return the viewer set
     */
    Collection<ServerPlayerConnection> connections();

    /**
     * Whether the given connection is currently registered as a viewer.
     *
     * @param connection the connection to test
     * @return true if registered
     */
    boolean isShowingTo(ServerPlayerConnection connection);

    /**
     * Marks this render as hideable, i.e. the player is allowed to toggle it off.
     * The lib only stores the flag, persistence is up to the caller.
     */
    void hideable();

    /**
     * Sets the hideable flag explicitly.
     *
     * @param hideable true if the player may hide this render
     */
    void hideable(boolean hideable);

    /**
     * @return true if this render may be hidden by the player
     */
    boolean isHideable();

    /**
     * @return true if this render is currently active
     */
    boolean isRendering();

    /**
     * Containment / visibility test used for per-player filtering and dimension checks.
     *
     * @param connection the viewer connection (unused by default, may filter by permission)
     * @param pos        the position to test
     * @param dimension  the dimension to test
     * @return true if the position is considered inside this render and in the right dimension
     */
    boolean isVisible(ServerPlayerConnection connection, Vec3 pos, ResourceKey<Level> dimension);

    /**
     * @return a stable id used for logging / deduplication, usually the id of the first fake entity
     */
    int id();

    /**
     * @return the dimension this render belongs to, or {@code null} if it is dimension-agnostic
     */
    default ResourceKey<Level> dimension() {
        return null;
    }

    /**
     * Re-sends the shape to all connections. Useful after the underlying geometry changed.
     */
    void update();

    @SuppressWarnings("all")
    default boolean isVisible(@NotNull ServerPlayer player) {
        return isVisible(player.connection, player.position(), player.level().dimension());
    }
}
