package com.artillexstudios.axcalendar.commands.subcommands;

import com.artillexstudios.axcalendar.AxCalendar;
import com.artillexstudios.axcalendar.gui.data.Day;
import com.artillexstudios.axcalendar.gui.data.MenuManager;
import com.artillexstudios.axcalendar.utils.CalendarUtils;
import com.artillexstudios.axcalendar.utils.ClaimUtils;
import com.artillexstudios.axcalendar.utils.TimeUtils;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

import static com.artillexstudios.axcalendar.AxCalendar.MESSAGEUTILS;

public enum Claim {
    INSTANCE;

    public void execute(@NotNull Player player, @Nullable Integer dayNum) {
        int num = dayNum == null ? CalendarUtils.getDayOfMonth() : dayNum;
        Day day = MenuManager.getDays().get(num);
        if (day == null) {
            MESSAGEUTILS.sendLang(player, "error.invalid-day", Map.of("%day%", "" + num));
            return;
        }

        final HashMap<String, String> rp = new HashMap<>();
        rp.put("%day%", "" + day.day());
        rp.put("%time%", TimeUtils.fancyTime(CalendarUtils.getMilisUntilDay(num)));

        AxCalendar.getThreadedQueue().submit(() -> ClaimUtils.claim(player, day, rp));
    }
}
