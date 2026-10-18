package com.artillexstudios.axcalendar.hooks;

import com.artillexstudios.axapi.utils.StringUtils;
import com.artillexstudios.axcalendar.AxCalendar;
import com.artillexstudios.axcalendar.enums.ClaimStatus;
import com.artillexstudios.axcalendar.gui.data.MenuManager;
import com.artillexstudios.axcalendar.utils.CalendarUtils;
import com.artillexstudios.axcalendar.utils.ClaimCache;
import com.artillexstudios.axcalendar.utils.ClaimUtils;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import static com.artillexstudios.axcalendar.AxCalendar.LANG;

public class AxCalendarExpansion extends PlaceholderExpansion {

    @Override
    public @NotNull String getIdentifier() {
        return "axcalendar";
    }

    @Override
    public @NotNull String getAuthor() {
        return "ArtillexStudios";
    }

    @Override
    public @NotNull String getVersion() {
        return AxCalendar.getInstance().getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) return null;

        // %axcalendar_status% - today, %axcalendar_status_<day>% - specific day
        if (params.equals("status") || params.startsWith("status_")) {
            int day;
            if (params.equals("status")) {
                day = CalendarUtils.getDayOfMonth();
            } else {
                try {
                    day = Integer.parseInt(params.substring("status_".length()));
                } catch (NumberFormatException ex) {
                    return null;
                }
            }

            if (!MenuManager.getDays().containsKey(day)) {
                return StringUtils.formatToString(LANG.getString("placeholders.status.invalid", ""));
            }

            boolean claimed = ClaimCache.getClaimedDays(player.getUniqueId()).contains(day);
            ClaimStatus status = ClaimUtils.getClaimStatus(claimed, day);
            String path = switch (status) {
                case CLAIMED -> "placeholders.status.claimed";
                case CLAIMABLE -> "placeholders.status.claimable";
                case UNCLAIMABLE -> "placeholders.status.locked";
                case EXPIRED -> "placeholders.status.missed";
            };
            return StringUtils.formatToString(LANG.getString(path, status.name()));
        }

        return null;
    }
}
