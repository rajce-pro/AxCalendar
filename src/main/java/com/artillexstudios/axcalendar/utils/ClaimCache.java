package com.artillexstudios.axcalendar.utils;

import com.artillexstudios.axcalendar.AxCalendar;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

// caches the claimed days of players, so placeholders don't have to query the database on the main thread
public class ClaimCache {
    private static final long REFRESH_MILLIS = 5_000;
    private static final ConcurrentHashMap<UUID, Entry> cache = new ConcurrentHashMap<>();
    private static final Set<UUID> refreshing = ConcurrentHashMap.newKeySet();

    @NotNull
    public static Set<Integer> getClaimedDays(@NotNull UUID uuid) {
        Entry entry = cache.get(uuid);
        if (entry == null) {
            // first request, load it synchronously so we don't return wrong data
            entry = load(uuid);
        } else if (System.currentTimeMillis() - entry.time() > REFRESH_MILLIS && refreshing.add(uuid)) {
            AxCalendar.getThreadedQueue().submit(() -> {
                try {
                    load(uuid);
                } finally {
                    refreshing.remove(uuid);
                }
            });
        }
        return entry.days();
    }

    public static void markClaimed(@NotNull UUID uuid, int day) {
        Entry entry = cache.get(uuid);
        if (entry == null) return;
        entry.days().add(day);
    }

    public static void invalidate(@NotNull UUID uuid) {
        cache.remove(uuid);
    }

    private static Entry load(@NotNull UUID uuid) {
        Set<Integer> days = ConcurrentHashMap.newKeySet();
        days.addAll(AxCalendar.getDatabase().getClaimedDays(uuid));
        Entry entry = new Entry(days, System.currentTimeMillis());
        cache.put(uuid, entry);
        return entry;
    }

    private record Entry(Set<Integer> days, long time) {
    }
}
