package eu.buildsouthwest.warp.core.storage;

import eu.buildsouthwest.warp.WarpSystem;
import eu.buildsouthwest.warp.core.model.Author;
import eu.buildsouthwest.warp.core.model.GeoMetadata;
import eu.buildsouthwest.warp.core.model.Warp;
import org.bukkit.Bukkit;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Level;

public class WarpService {
    private final WarpSystem plugin;
    private final WarpRepository repo;
    private final WarpCache cache;

    private volatile boolean loaded = false;
    private final List<Runnable> refreshListeners = new CopyOnWriteArrayList<>();

    public WarpService(WarpSystem plugin, WarpRepository repo, WarpCache cache) {
        this.plugin = plugin;
        this.repo = repo;
        this.cache = cache;
    }

    public Map<UUID, Warp> getAll(){
        return cache.getAll();
    }

    public Optional<Warp> findById(UUID uuid){
        return cache.findById(uuid);
    }

    public Optional<Warp> findByName(String name){ return cache.findByName(name); }

    public CompletableFuture<Boolean> create(Warp warp, Author author, GeoMetadata geo){
        return repo.create(warp, author, geo).thenApply(ok -> {
            if(ok) cache.put(warp.uuid(),warp);
            return ok;
        });
    }

    public CompletableFuture<Boolean> delete(UUID uuid){
        return repo.delete(uuid).thenApply(ok -> {
            if (ok) cache.invalidate(uuid);
            return ok;
        });
    }

    public void startRefreshTask(){
        long time = 20L*3600; // 1 hour refresh rate
        Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::refresh, time, time);
    }

    public long refresh(){
        repo.getAllWarps().whenComplete((warps, err) -> {
            if(err != null){
                plugin.getLogger().log(Level.SEVERE, "Warp cache refresh failed, no data was replaced", err);
                return;
            }

            cache.replaceAll(warps);
            refreshListeners.forEach(Runnable::run);
            plugin.getLogger().info("Warp cache refreshed: " + cache.size() + " warps");
        });

        return cache.size();
    }

    public boolean isLoaded(){ return loaded; }

    public void onRefreshed(Runnable listener){ refreshListeners.add(listener); }
}
