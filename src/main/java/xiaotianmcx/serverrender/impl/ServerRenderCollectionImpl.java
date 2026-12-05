package xiaotianmcx.serverrender.impl;

import net.minecraft.server.network.ServerPlayerConnection;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import xiaotianmcx.serverrender.ServerRender;
import xiaotianmcx.serverrender.ServerRenderCollection;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Default {@link ServerRenderCollection} implementation backed by a thread-safe set.
 *
 * <p>Child renders automatically inherit the group's render state and viewer set.</p>
 *
 * @author XiaotianMCX
 */
public class ServerRenderCollectionImpl implements ServerRenderCollection {

    private final Set<ServerRender> renders = ConcurrentHashMap.newKeySet();
    private final Set<ServerPlayerConnection> viewers = ConcurrentHashMap.newKeySet();
    private boolean rendering = false;
    private boolean hideable = false;
    private ServerPlayerConnection connection = null;

    @Override
    public void renderStart() {
        if (rendering) return;
        rendering = true;
        for (ServerRender r : renders) r.renderStart();
        for (ServerPlayerConnection c : viewers) {
            for (ServerRender r : renders) r.renderTo(c);
        }
    }

    @Override
    public void renderStop() {
        if (!rendering) return;
        rendering = false;
        for (ServerRender r : renders) r.renderStop();
    }

    @Override
    public void renderTo(ServerPlayerConnection connection) {
        if (!viewers.add(connection)) return;
        for (ServerRender r : renders) r.renderTo(connection);
    }

    @Override
    public void removeRender(ServerPlayerConnection connection) {
        if (!viewers.remove(connection)) return;
        for (ServerRender r : renders) r.removeRender(connection);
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
        hideable(true);
    }

    @Override
    public void hideable(boolean hideable) {
        this.hideable = hideable;
        for (ServerRender r : renders) r.hideable(hideable);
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
        for (ServerRender r : renders) {
            if (r.isVisible(connection, pos, dimension)) return true;
        }
        return false;
    }

    @Override
    public int id() {
        return renders.isEmpty() ? -1 : renders.iterator().next().id();
    }

    @Override
    public void update() {
        for (ServerRender r : renders) r.update();
    }

    @Override
    public int size() {
        return renders.size();
    }

    @Override
    public boolean isEmpty() {
        return renders.isEmpty();
    }

    @Override
    public boolean contains(Object o) {
        return renders.contains(o);
    }

    @Override
    public Iterator<ServerRender> iterator() {
        return renders.iterator();
    }

    @Override
    public Object[] toArray() {
        return renders.toArray();
    }

    @Override
    public <T> T[] toArray(T[] a) {
        return renders.toArray(a);
    }

    @Override
    public boolean add(ServerRender r) {
        if (!renders.add(r)) return false;
        if (rendering) r.renderStart();
        for (ServerPlayerConnection c : viewers) r.renderTo(c);
        return true;
    }

    @Override
    public boolean remove(Object o) {
        if (!(o instanceof ServerRender r) || !renders.remove(r)) return false;
        for (ServerPlayerConnection c : viewers) r.removeRender(c);
        r.renderStop();
        return true;
    }

    @Override
    public boolean containsAll(Collection<?> c) {
        return renders.containsAll(c);
    }

    @Override
    public boolean addAll(Collection<? extends ServerRender> c) {
        boolean changed = false;
        for (ServerRender r : c) changed |= add(r);
        return changed;
    }

    @Override
    public boolean removeAll(Collection<?> c) {
        boolean changed = false;
        for (Object o : c) changed |= remove(o);
        return changed;
    }

    @Override
    public boolean retainAll(Collection<?> c) {
        boolean changed = false;
        for (ServerRender r : new ArrayList<>(renders)) {
            if (!c.contains(r)) changed |= remove(r);
        }
        return changed;
    }

    @Override
    public void clear() {
        for (ServerRender r : renders) {
            for (ServerPlayerConnection c : viewers) r.removeRender(c);
            r.renderStop();
        }
        renders.clear();
    }
}
