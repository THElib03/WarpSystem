package eu.buildsouthwest.warp.core.command;

import eu.buildsouthwest.warp.WarpSystem;
import eu.buildsouthwest.warp.core.storage.WarpService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public class RefreshWarpCommand implements CommandExecutor {
    private final Component START = Component.text("Starting Warp reload...", NamedTextColor.YELLOW);
    private final Component END = Component.text("Completed! Warps reloaded: ");

    private final WarpService cache;

    public RefreshWarpCommand(WarpSystem plugin) {
        this.cache = plugin.getCacheService();
    }

    @Override
    public boolean onCommand(CommandSender cs, Command cm, String label, String[] args) {
        cs.sendMessage(START);
        long size = cache.refresh();
        cs.sendMessage(END.append(Component.text(size, NamedTextColor.GOLD)));

        return true;
    }
}
