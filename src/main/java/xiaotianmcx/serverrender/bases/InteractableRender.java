package xiaotianmcx.serverrender.bases;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;
import xiaotianmcx.serverrender.interact.InteractRay;

public interface InteractableRender extends TickableRender {
    @Override
    default void tick(@NotNull MinecraftServer server) {
        server.getPlayerList().getPlayers().forEach(player -> {
            if (this.isVisible(player)) {
                final var ray = InteractRay.fromPlayer(player);
                if (this.isHitBy(ray)) {
                    this.onHover(server, player);
                    if (player.getLastClientInput().left()) {
                        this.onLeftDown(server, player);
                    } else if (player.getLastClientInput().right()) {
                        this.onRightDown(server, player);
                    }
                } else {
                    this.onUnhover(server, player);
                }
            }
        });
    }

    boolean isHitBy(InteractRay ray);

    void onLeftDown(@NotNull MinecraftServer server, @NotNull ServerPlayer player);

    void onRightDown(@NotNull MinecraftServer server, @NotNull ServerPlayer player);

    void onHover(@NotNull MinecraftServer server, @NotNull ServerPlayer player);

    void onUnhover(@NotNull MinecraftServer server, @NotNull ServerPlayer player);

}
