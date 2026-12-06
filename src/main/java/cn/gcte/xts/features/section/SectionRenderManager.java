package cn.gcte.xts.features.section;

import carpet.CarpetServer;
import cn.gcte.xts.api.rulesection.v0.SectionRulesManager;
import cn.gcte.xts.api.section.v0.Section;
import cn.gcte.xts.api.section.v0.impl.AABBSection;
import cn.gcte.xts.api.section.v0.impl.SphereSection;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import xiaotianmcx.serverrender.ColoredRender;
import xiaotianmcx.serverrender.ServerRender;
import xiaotianmcx.serverrender.impl.AABBRender;
import xiaotianmcx.serverrender.impl.SphereRender;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Binds {@link SectionSavedData} entries to {@link ServerRender} instances and keeps them in sync.
 *
 * <p>Lifecycle:</p>
 * <ul>
 *   <li>{@link #reload()} rebuilds every render from the current {@link SectionSavedData} content
 *       and re-pushes to all online players. Call it after sections are added / removed / edited,
 *       and once after the server finished loading.</li>
 *   <li>{@link #onPlayerJoin(ServerPlayer)} pushes the current dimension's renders to a player.</li>
 *   <li>{@link #onPlayerChangeDimension(ServerPlayer)} clears the old dimension visuals and pushes
 *       the new one.</li>
 *   <li>{@link #onPlayerQuit(ServerPlayer)} drops the player from every render.</li>
 * </ul>
 *
 * <p>Nothing is persisted here. Visibility toggles are stored in {@link #hidden} so they survive
 * dimension changes within the same session.</p>
 *
 * @author XiaotianMCX
 */
public final class SectionRenderManager {

    private static final SectionRenderManager INSTANCE = new SectionRenderManager();

    private final Map<String, ServerRender> renders = new HashMap<>();
    private final Set<String> hidden = ConcurrentHashMap.newKeySet();

    private SectionRenderManager() {}

    /**
     * @return the singleton instance
     */
    public static SectionRenderManager getInstance() {
        return INSTANCE;
    }

    /**
     * Rebuilds all renders from {@link SectionSavedData} and pushes them to every online player
     * that is in the matching dimension. Old renders are stopped and removed first.
     */
    public synchronized void reload() {
        for (ServerRender r : renders.values()) r.renderStop();
        renders.clear();

        MinecraftServer server = CarpetServer.minecraft_server;
        if (server == null) return;

        SectionSavedData data = SectionSavedData.get(server.overworld());

        for (Section section : data.sections().values()) {
            ServerRender render = createRender(section);
            if (render == null) continue;

            render.hideable(true);
            if (hidden.contains(section.name())) continue;

            render.renderStart();
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (p.level().dimension().equals(section.dimension())) {
                    render.renderTo(p.connection);
                }
            }
            renders.put(section.name(), render);
        }
    }

    /**
     * Pushes all renders matching the player's current dimension.
     *
     * @param player the player who joined
     */
    public void onPlayerJoin(ServerPlayer player) {
        ResourceKey<Level> dim = player.level().dimension();
        for (Map.Entry<String, ServerRender> e : renders.entrySet()) {
            if (hidden.contains(e.getKey())) continue;
            if (isSameDimension(e.getValue(), dim)) e.getValue().renderTo(player.connection);
        }
    }

    /**
     * Called when a player changes dimension. Drops every render first, then pushes the ones
     * belonging to the new dimension.
     *
     * @param player the player who changed dimension
     */
    public void onPlayerChangeDimension(ServerPlayer player) {
        for (ServerRender r : renders.values()) r.removeRender(player.connection);
        onPlayerJoin(player);
    }

    /**
     * Drops the player from every render.
     *
     * @param player the player who quit
     */
    public void onPlayerQuit(ServerPlayer player) {
        for (ServerRender r : renders.values()) r.removeRender(player.connection);
    }

    /**
     * Hides a named section render for everyone and remembers the choice for this session.
     *
     * @param name the section name
     * @return true if the section existed and is now hidden
     */
    public synchronized boolean hide(String name) {
        hidden.add(name);
        ServerRender r = renders.remove(name);
        if (r == null) return false;
        r.renderStop();
        return true;
    }

    /**
     * Shows a previously hidden section render and pushes it to players in its dimension.
     *
     * @param name the section name
     * @return true if the section exists in {@link SectionSavedData} and is now shown
     */
    public synchronized boolean show(String name) {
        hidden.remove(name);
        if (renders.containsKey(name)) return true;

        MinecraftServer server = CarpetServer.minecraft_server;
        if (server == null) return false;

        Section section = SectionRulesManager.getInstance().getSection(name);
        if (section == null) return false;

        ServerRender render = createRender(section);
        if (render == null) return false;

        render.hideable(true);
        render.renderStart();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.level().dimension().equals(section.dimension())) render.renderTo(p.connection);
        }
        renders.put(name, render);
        return true;
    }

    /**
     * @param name the section name
     * @return true if the section render is currently hidden
     */
    public boolean isHidden(String name) {
        return hidden.contains(name);
    }

    /**
     * Forces a re-send of a single section render to all its viewers.
     *
     * @param name the section name
     */
    public void update(String name) {
        ServerRender r = renders.get(name);
        if (r != null) r.update();
    }

    private static ServerRender createRender(Section section) {
        if (section instanceof AABBSection aabb) {
            return createBox(aabb.section(), aabb.renderColor().rgba(), section.dimension());
        }
        if (section instanceof SphereSection sphere) {
            return new SphereRender(sphere.center(), sphere.radius(), sphere.renderColor().rgba(), section.dimension());
        }
        return null;
    }

    @Contract("_, _, _ -> new")
    private static @NotNull ServerRender createBox(AABB box, int color, ResourceKey<Level> dim) {
        try {
            return new AABBRender(box, color, dim);
        } catch (Throwable t) {
            return new AABBRender(box, dim);
        }
    }

    private static boolean isSameDimension(@NotNull ServerRender render, ResourceKey<Level> dim) {
        ResourceKey<Level> rDim = render.dimension();
        return rDim == null || rDim.equals(dim);
    }

    public void showAll(ServerPlayer p, Integer colorRGBA) {
        for (Map.Entry<String, ServerRender> e : renders.entrySet()) {
            if (hidden.contains(e.getKey())) continue;
            if (! e.getValue().isRendering()) e.getValue().renderStart();
            if (isSameDimension(e.getValue(), p.level().dimension())) {
                if (colorRGBA != null && e instanceof ColoredRender coloredRender) {
                    coloredRender.setColor(new ColorRGBA(colorRGBA));
                }
                e.getValue().renderTo(p.connection);
            }
        }
    }

    public void showAll(ServerPlayer p) {
        showAll(p, null);
    }

    public int activeCount(ServerPlayer p) {
        int count = 0;
        for (Map.Entry<String, ServerRender> e : renders.entrySet()) {
            if (hidden.contains(e.getKey())) continue;
            if (isSameDimension(e.getValue(), p.level().dimension())) {
                count++;
            }
        }
        return count;
    }

    public void hideAll(ServerPlayer p) {
        for (Map.Entry<String, ServerRender> e : renders.entrySet()) {
            if (hidden.contains(e.getKey())) continue;
            if (isSameDimension(e.getValue(), p.level().dimension())) {
                e.getValue().removeRender(p.connection);
            }
        }
    }

    public void forget(String name) {
        hidden.remove(name);
        ServerRender r = renders.remove(name);
        if (r != null) r.renderStop();
    }
}
