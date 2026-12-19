package xiaotianmcx.serverrender.bases;

import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.NotNull;
import xiaotianmcx.serverrender.ServerRender;

public interface TickableRender extends ServerRender {
    void tick(@NotNull MinecraftServer server);
}
