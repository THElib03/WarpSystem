package eu.buildsouthwest.warp.core;

import com.flowpowered.math.vector.Vector3d;
import de.bluecolored.bluemap.api.BlueMapAPI;
import de.bluecolored.bluemap.api.BlueMapMap;
import de.bluecolored.bluemap.api.gson.MarkerGson;
import de.bluecolored.bluemap.api.markers.MarkerSet;
import de.bluecolored.bluemap.api.markers.POIMarker;
import eu.buildsouthwest.warp.WarpSystem;
import eu.buildsouthwest.warp.core.model.Warp;
import eu.buildsouthwest.warp.core.storage.WarpService;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.World;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Optional;
import java.util.logging.Level;

public class BlueMapService {
    public enum Result {OK, NO_API, NO_WORLD, NOT_LOADED, FILEERROR}
    private static final String SET_ID = "SWEU Warps";

    private final WarpSystem plugin;
    private final WarpService cache;

    public BlueMapService(WarpSystem plugin){
        this.plugin = plugin;
        this.cache = plugin.getCacheService();
    }

    public void register(){
        BlueMapAPI.onEnable(api -> {
            if(cache.isLoaded()) update(api);
        });
    }

    private Result update(BlueMapAPI api){
        World world = Bukkit.getWorld(NamespacedKey.minecraft("overworld"));
        if(world == null){
            plugin.getLogger().warning("Overworld is not loaded, skipping BlueMap markers.");
            return Result.NO_WORLD;
        }
        MarkerSet set = MarkerSet.builder().label("SWEU Warps").build();

        for(Warp warp : cache.getAll().values()){
            if(!warp.world().equals(world.getName())) continue;

            String[] names = warp.displayName().split("_", 2);
            String place = names.length > 1 ? names[1] + ", " + names[0] : "Unknown Location";

            POIMarker poi = POIMarker.builder()
                    .label(warp.displayName())
                    .detail(place)
                    .listed(true)
                    .position(new Vector3d(warp.x(), warp.y(), warp.z()))
                    .minDistance(10)
                    .maxDistance(1000000)
                    .build();

            set.getMarkers().put(warp.uuid().toString(), poi);
        }

        api.getWorld(world).ifPresent(mapWorld -> {
            for(BlueMapMap map : mapWorld.getMaps()){
                map.getMarkerSets().put(SET_ID, set);
            }
        });

        File out = new File(plugin.getDataFolder(), "warp_markers.json");
        try(FileWriter fw = new FileWriter(out)){
            MarkerGson.INSTANCE.toJson(set, fw);
        } catch (IOException ioe){
            plugin.getLogger().log(Level.WARNING, "Could not write marker file", ioe);
            return Result.FILEERROR;
        }

        return Result.OK;
    }

    public Result updateNow() {
        Optional<BlueMapAPI> api = BlueMapAPI.getInstance();
        if(api.isEmpty()) return Result.NO_API;

        return update(api.get());
    }
}
