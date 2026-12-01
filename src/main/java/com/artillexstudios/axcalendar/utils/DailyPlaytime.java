package com.artillexstudios.axcalendar.utils;

import com.artillexstudios.axapi.scheduler.Scheduler;
import com.artillexstudios.axcalendar.AxCalendar;
import org.bukkit.Bukkit;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

// tracks how much a player played on the current day (in the timezone of the plugin)
// by storing the PLAY_ONE_MINUTE statistic at the start of the day as a baseline
public class DailyPlaytime implements Listener {
    private static final ConcurrentHashMap<UUID, Entry> cache = new ConcurrentHashMap<>();

    public static void init() {
        Bukkit.getPluginManager().registerEvents(new DailyPlaytime(), AxCalendar.getInstance());
        for (Player player : Bukkit.getOnlinePlayers()) {
            loadAsync(player);
        }

        // reset the baseline of online players when the day changes
        Scheduler.get().runAsyncTimer(t -> {
            final String today = today();
            for (Player player : Bukkit.getOnlinePlayers()) {
                Entry entry = cache.get(player.getUniqueId());
                if (entry != null && !entry.date().equals(today)) rollover(player, today);
            }
        }, 20L, 20L * 30L);
    }

    @EventHandler
    public void onJoin(@NotNull PlayerJoinEvent event) {
        loadAsync(event.getPlayer());
    }

    @EventHandler
    public void onQuit(@NotNull PlayerQuitEvent event) {
        cache.remove(event.getPlayer().getUniqueId());
    }

    // must be called from the database thread
    public static long getMinutesToday(@NotNull Player player) {
        final String today = today();
        Entry entry = cache.get(player.getUniqueId());
        if (entry == null) entry = load(player);
        if (!entry.date().equals(today)) entry = rollover(player, today);
        return Math.max(0, getTicks(player) - entry.baseline()) / 20 / 60;
    }

    private static void loadAsync(@NotNull Player player) {
        AxCalendar.getThreadedQueue().submit(() -> {
            if (player.isOnline()) load(player);
        });
    }

    // must be called from the database thread
    private static Entry load(@NotNull Player player) {
        final String today = today();
        final long ticks = getTicks(player);
        Entry entry = AxCalendar.getDatabase().getDailyPlaytime(player.getUniqueId());
        // new day, no data yet or the statistic was reset
        if (entry == null || !entry.date().equals(today) || entry.baseline() > ticks) {
            entry = new Entry(today, ticks);
            AxCalendar.getDatabase().setDailyPlaytime(player.getUniqueId(), entry);
        }
        cache.put(player.getUniqueId(), entry);
        return entry;
    }

    private static Entry rollover(@NotNull Player player, @NotNull String today) {
        final Entry entry = new Entry(today, getTicks(player));
        cache.put(player.getUniqueId(), entry);
        AxCalendar.getThreadedQueue().submit(() -> AxCalendar.getDatabase().setDailyPlaytime(player.getUniqueId(), entry));
        return entry;
    }

    private static long getTicks(@NotNull Player player) {
        return player.getStatistic(Statistic.PLAY_ONE_MINUTE);
    }

    private static String today() {
        return CalendarUtils.getZonedDateTime().toLocalDate().toString();
    }

    public record Entry(String date, long baseline) {
    }
}
