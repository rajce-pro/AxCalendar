package com.artillexstudios.axcalendar.database;

import com.artillexstudios.axcalendar.gui.data.Day;
import com.artillexstudios.axcalendar.utils.DailyPlaytime;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Set;
import java.util.UUID;

public interface Database {

    String getType();

    void setup();

    void claim(@NotNull Player player, Day day);

    boolean isClaimed(@NotNull Player player, Day day);

    Set<Integer> getClaimedDays(@NotNull UUID uuid);

    int countIps(@NotNull Player player, Day day);

    void reset(@NotNull OfflinePlayer player);

    @Nullable
    DailyPlaytime.Entry getDailyPlaytime(@NotNull UUID uuid);

    void setDailyPlaytime(@NotNull UUID uuid, @NotNull DailyPlaytime.Entry entry);

    void disable();
}
