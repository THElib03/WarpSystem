package eu.buildsouthwest.warp.core.command;

import com.flowpowered.math.vector.Vector3d;
import de.bluecolored.bluemap.api.BlueMapAPI;
import de.bluecolored.bluemap.api.BlueMapMap;
import de.bluecolored.bluemap.api.gson.MarkerGson;
import de.bluecolored.bluemap.api.markers.MarkerSet;
import de.bluecolored.bluemap.api.markers.POIMarker;
import eu.buildsouthwest.warp.WarpSystem;
import eu.buildsouthwest.warp.core.BlueMapService;
import eu.buildsouthwest.warp.core.model.Warp;
import eu.buildsouthwest.warp.core.storage.WarpService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

import java.io.FileWriter;
import java.io.IOException;
import java.util.Optional;

public class WarpMarkersCommand implements CommandExecutor {
    private final WarpSystem plugin;
    private final BlueMapService bluemap;

    private final Component START = Component.text("Saving Warps into BlueMap...", NamedTextColor.YELLOW);
    private final Component NOAPI = Component.text("BlueMap API is not responding, please try again later.", NamedTextColor.RED);
    private final Component NOWORLD = Component.text("No suitable world for saving the markers was found.", NamedTextColor.RED);
    private final Component NOT_LOADED = Component.text("Warps are still loading, try again soon.", NamedTextColor.YELLOW);
    private final Component UPDATED = Component.text("Markers were correctly updated.", NamedTextColor.YELLOW);
    private final Component FILEERROR = Component.text("An error occurred while saving to the JSON file.", NamedTextColor.RED);

    public WarpMarkersCommand(WarpSystem plugin, BlueMapService bluemap){
        this.plugin = plugin;
        this.bluemap = bluemap;
    }

    @Override
    public boolean onCommand(CommandSender cs, Command cm, String label, String[] args){
        if(bluemap == null){
            cs.sendMessage(NOAPI);
        }

        plugin.getLogger().info("Start");
        cs.sendMessage(START);
        switch (bluemap.updateNow()) {
            case OK -> cs.sendMessage(UPDATED);
            case NO_API -> cs.sendMessage(NOAPI);
            case NOT_LOADED -> cs.sendMessage(NOT_LOADED);
            case NO_WORLD -> cs.sendMessage(NOWORLD);
            case FILEERROR -> cs.sendMessage(FILEERROR);
        }
        plugin.getLogger().info("bluemap processed");

        return true;
    }
}
