package eu.buildsouthwest.warp.core.command;

import eu.buildsouthwest.warp.WarpSystem;
import eu.buildsouthwest.warp.core.database.DBWarpRepository;
import eu.buildsouthwest.warp.core.model.Warp;
import eu.buildsouthwest.warp.core.storage.WarpService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public class SetWarpCommand implements CommandExecutor, TabCompleter {
    private final WarpSystem plugin;
    private WarpService cache;
    private DBWarpRepository repo;
    private static final List<String> TOPICS = List.of("description", "type", "icon");

    private final Component ERROR = Component.text("Failed to reach warp edition, please contact staff about this message.", NamedTextColor.RED);
    private final Component NONPLAYER = Component.text("This command can only be run by a player.", NamedTextColor.RED);
    private final Component EMPTY = Component.text("No arguments were provided.", NamedTextColor.RED);
    private final Component NOARG = Component.text(" was not recognized as a valid argument.", NamedTextColor.RED);
    private final Component NOTENO = Component.text("Not enough arguments were provided", NamedTextColor.RED);
    private final Component NOWARP = Component.text("No warp was found by the given name", NamedTextColor.RED);
    private final Component SUCCESS = Component.text("Warp edited successfully", NamedTextColor.RED);
    private final Component FAILURE = Component.text("Could not edit the selected warp", NamedTextColor.RED);

    public SetWarpCommand(WarpSystem plugin) {
        this.plugin = plugin;
        this.repo = new DBWarpRepository(plugin.getDatabaseService());
        this.cache = plugin.getCacheService();
    }

    public boolean onCommand(CommandSender cs, Command cm, String label, String[] args) {
        if (!(cs instanceof Player pl)) {
            cs.sendMessage(NONPLAYER);
            return true;
        }

        if(args.length == 0) {
            pl.sendMessage(EMPTY);
            return true;
        }

        plugin.getLogger().info(args[0]);
        if(args.length >= 2) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
                try {
                    switch (args[1].toLowerCase()) {
                        case "type" -> setType(args, pl);
                        case "description" -> setDescription(args, pl);
                        case "icon" -> setIcon(args, pl);
                        default -> pl.sendMessage(Component.text(args[1]).append(NOARG));
                    }
                } catch (Exception e) {
                    pl.sendMessage(ERROR);
                    throw new RuntimeException(e);
                }
            });
            return true;
        }

        pl.sendMessage(NOTENO);
        return false;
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

        if (args.length == 2) {
            String partial = args[1].toLowerCase();
            return TOPICS.stream()
                    .filter(topic -> topic.startsWith(partial))
                    .collect(Collectors.toList());
        }

        if(args.length == 3 && args[1].equalsIgnoreCase("icon")) {
            return Arrays.stream(Material.values())
                    .filter(mat -> !mat.isLegacy()).filter(Material::isItem)
                    .map(m -> m.name().toLowerCase(Locale.ENGLISH))
                    .sorted()
                    .filter(mat -> mat.startsWith(args[1].toLowerCase()))
                    .limit(64).toList();
        }

        return Collections.emptyList();
    }

    private void setType(String[] args, Player pl) {
        Optional<Warp> warp = cache.findByName(args[0]);
        if(args.length == 3 && warp.isPresent()) {
            validateResponse(repo.updateType(warp.get().uuid(), args[2]), pl);
            return;
        } else if (args.length == 2 && warp.isPresent()) {
            validateResponse(repo.updateType(warp.get().uuid(), ""), pl);
            return;
        }

        pl.sendMessage(NOWARP);
    }

    private void setIcon(String[] args, Player pl) {
        Optional<Warp> warp = cache.findByName(args[0]);
        if(args.length == 3 && warp.isPresent()) {
            validateResponse(repo.updateIcon(warp.get().uuid(), args[2]), pl);
            return;
        } else if (args.length == 2 && warp.isPresent()) {
            validateResponse(repo.updateIcon(warp.get().uuid(), ""), pl);
            return;
        }

        pl.sendMessage(NOWARP);
    }

    private void setDescription(String[] args, Player pl) {
        Optional<Warp> warp = cache.findByName(args[0]);
        if(args.length == 3 && warp.isPresent()) {
            validateResponse(repo.updateDesc(warp.get().uuid(), args[2]), pl);
            return;
        } else if (args.length == 2 && warp.isPresent()) {
            validateResponse(repo.updateDesc(warp.get().uuid(), ""), pl);
            return;
        }

        pl.sendMessage(NOWARP);
    }

    private void validateResponse(CompletableFuture<Boolean> future, Player pl){
        future.thenAccept( update -> Bukkit.getScheduler().runTask(plugin, () -> {
            pl.sendMessage(update ? SUCCESS : FAILURE);
        }))
        .exceptionally( ex -> {
            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
            plugin.getLogger().severe("Edit failed: " + cause.getMessage());

            Bukkit.getScheduler().runTask(plugin, () -> {
                pl.sendMessage(ERROR);
            });

            return null;
        });
    }
}
