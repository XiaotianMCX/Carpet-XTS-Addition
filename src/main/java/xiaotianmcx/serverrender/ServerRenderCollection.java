package xiaotianmcx.serverrender;

import xiaotianmcx.serverrender.impl.ServerRenderCollectionImpl;

import java.util.Collection;

/**
 * A {@link ServerRender} that is also a {@link Collection} of {@link ServerRender}s.
 *
 * <p>Adding / removing children automatically forwards the current render state and viewer set,
 * so a group behaves exactly like a single render from the caller's point of view.</p>
 *
 * @author XiaotianMCX
 */
public interface ServerRenderCollection extends Collection<ServerRender>, ServerRender {

    /**
     * Creates an empty, thread-safe render group.
     *
     * @return a new empty collection
     */
    static ServerRenderCollection create() {
        return new ServerRenderCollectionImpl();
    }
}
