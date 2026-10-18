package com.artillexstudios.axcalendar.utils;

import com.artillexstudios.axapi.scheduler.Scheduler;
import com.artillexstudios.axapi.utils.ContainerUtils;
import com.artillexstudios.axapi.utils.ItemBuilder;
import com.artillexstudios.axcalendar.AxCalendar;
import com.artillexstudios.axcalendar.enums.ClaimStatus;
import com.artillexstudios.axcalendar.gui.data.Day;
import com.artillexstudios.axcalendar.gui.data.Reward;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

import static com.artillexstudios.axcalendar.AxCalendar.CONFIG;
import static com.artillexstudios.axcalendar.AxCalendar.MESSAGEUTILS;

public class ClaimUtils {

    // must be called from the database thread
    public static ClaimStatus getClaimStatus(@NotNull Player player, @NotNull Day day) {
        return getClaimStatus(AxCalendar.getDatabase().isClaimed(player, day), day.day());
    }

    public static ClaimStatus getClaimStatus(boolean claimed, int day) {
        if (claimed) return ClaimStatus.CLAIMED;
        if (!CalendarUtils.isSameMonth()) return ClaimStatus.UNCLAIMABLE;
        if (CalendarUtils.getDayOfMonth() == day) return ClaimStatus.CLAIMABLE;
        boolean lateClaiming = CONFIG.getBoolean("allow-late-claiming", true);
        if (CalendarUtils.getDayOfMonth() > day) return lateClaiming ? ClaimStatus.CLAIMABLE : ClaimStatus.EXPIRED;
        return ClaimStatus.UNCLAIMABLE;
    }

    // must be called from the database thread, returns true if the reward was claimed
    public static boolean claim(@NotNull Player player, @NotNull Day day, Map<String, String> rp) {
        switch (getClaimStatus(player, day)) {
            case CLAIMED -> {
                fail(player, "error.already-claimed", rp);
                return false;
            }
            case UNCLAIMABLE -> {
                fail(player, "error.too-early", rp);
                return false;
            }
            case EXPIRED -> {
                fail(player, "error.too-late", rp);
                return false;
            }
        }

        int maxIP = CONFIG.getInt("max-accounts-per-ip", 3);
        if (maxIP != -1 && maxIP <= AxCalendar.getDatabase().countIps(player, day)) {
            fail(player, "error.too-many-ips", rp);
            return false;
        }

        if (!RequirementUtils.canClaim(player)) {
            fail(player, "error.requirements-fail", rp);
            return false;
        }

        AxCalendar.getDatabase().claim(player, day);
        ClaimCache.markClaimed(player.getUniqueId(), day.day());
        Scheduler.get().run(scheduledTask -> {
            SoundUtils.playSound(player, CONFIG.getString("sounds.claimed"));
            for (Reward reward : day.rewards()) {
                for (String command : reward.claimCommands()) {
                    command = command.replace("%player%", player.getName());
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), AxCalendar.getPlaceholderParser().setPlaceholders(player, command));
                }
                for (Map<?, ?> map : reward.claimItems()) {
                    ItemStack it = ItemBuilder.create((Map<Object, Object>) map).get();
                    ContainerUtils.INSTANCE.addOrDrop(player.getInventory(), List.of(it), player.getLocation());
                }
                MESSAGEUTILS.sendFormatted(player, CONFIG.getString("prefix") + reward.message(), rp);
            }
        });
        return true;
    }

    private static void fail(@NotNull Player player, @NotNull String path, Map<String, String> rp) {
        MESSAGEUTILS.sendLang(player, path, rp);
        SoundUtils.playSound(player, CONFIG.getString("sounds.failed"));
    }
}
