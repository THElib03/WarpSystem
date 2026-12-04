package eu.buildsouthwest.warp.core.command;

import eu.buildsouthwest.warp.WarpSystem;
import eu.buildsouthwest.warp.core.database.DBWarpRepository;
import eu.buildsouthwest.warp.core.model.Warp;
import eu.buildsouthwest.warp.core.storage.WarpService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class DelWarpCommand implements CommandExecutor, TabCompleter {
    private final WarpSystem plugin;
    private WarpService cache;
    private DBWarpRepository repo;

    private final Component NONPLAYER = Component.text("This command can only be run by a player.", NamedTextColor.RED);
    private final Component EMPTY = Component.text("No arguments were provided.", NamedTextColor.RED);
    private final Component NOWARP1 = Component.text("Warp ", NamedTextColor.RED);
    private final Component NOWARP2 = Component.text(" not found.", NamedTextColor.RED);
    private final Component ERROR = Component.text("Failed to reach APIs for warp creation, please contact staff about this message.", NamedTextColor.RED);
    private final Component SUCCESS = Component.text("Warp edited successfully", NamedTextColor.RED);
    private final Component FAILURE = Component.text("Could not edit the selected warp", NamedTextColor.RED);

    public DelWarpCommand(WarpSystem plug){
        this.plugin = plug;
        this.cache = plug.getCacheService();
        this.repo = new DBWarpRepository(plug.getDatabaseService());
    }

    @Override
    public boolean onCommand(CommandSender cs, Command cm, String label, String[] args) {
        if (!(cs instanceof Player pl)) {
            cs.sendMessage(NONPLAYER);
            return true;
        }

        if (args.length == 1) {
            Optional<Warp> warpOpt = cache.getAll().values().stream()
                    .filter(warp -> warp.displayName().toLowerCase(Locale.ENGLISH).equals(args[0].toLowerCase(Locale.ENGLISH)))
                    .findFirst();

            if (warpOpt.isEmpty()) {
                cs.sendMessage(NOWARP1
                        .append(Component.text(args[0], NamedTextColor.RED))
                        .append(NOWARP2));
                return true;
            }

            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
                try {
                    repo.delete(warpOpt.get().uuid())
                            .thenAccept(update -> Bukkit.getScheduler().runTask(plugin, () -> {
                                pl.sendMessage(update ? SUCCESS : FAILURE);
                            }))
                            .exceptionally( ex -> {
                                Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                                plugin.getLogger().severe("Delete failed: " + cause.getMessage());

                                Bukkit.getScheduler().runTask(plugin, () -> {
                                    pl.sendMessage(ERROR);
                                });
                                return null;
                            });
                } catch (Exception e) {
                    pl.sendMessage(ERROR);
                    throw new RuntimeException(e);
                }
            });

            pl.sendMessage(EMPTY);
            return true;
        }

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1) {
            String partial = args[0].toLowerCase(Locale.ENGLISH);
            return cache.getAll().values().stream()
                    .map(Warp::displayName)
                    .filter(name -> name.toLowerCase(Locale.ENGLISH).startsWith(partial))
                    .sorted().toList();
        }

        return Collections.emptyList();
    }
}
