package com.artillexstudios.axcalendar.database.impl;

import com.artillexstudios.axcalendar.database.Database;
import com.artillexstudios.axcalendar.gui.data.Day;
import com.artillexstudios.axcalendar.utils.DailyPlaytime;
import com.artillexstudios.axcalendar.utils.IpUtils;
import org.apache.commons.dbutils.QueryRunner;
import org.apache.commons.dbutils.handlers.ArrayHandler;
import org.apache.commons.dbutils.handlers.ColumnListHandler;
import org.apache.commons.dbutils.handlers.ScalarHandler;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public abstract class Base implements Database {
    private QueryRunner runner;

    private final String CREATE_TABLE = """
            CREATE TABLE IF NOT EXISTS `axcalendar_data` (
            	`uuid` VARCHAR(36) NOT NULL,
            	`day` INT NOT NULL,
            	`ipv4` INT NOT NULL,
            	PRIMARY KEY (`uuid`,`day`)
            );
    """;

    private final String CREATE_PLAYTIME_TABLE = """
            CREATE TABLE IF NOT EXISTS `axcalendar_playtime` (
            	`uuid` VARCHAR(36) NOT NULL,
            	`last_day` VARCHAR(10) NOT NULL,
            	`baseline` BIGINT NOT NULL,
            	PRIMARY KEY (`uuid`)
            );
    """;

    private final String GET_PLAYTIME = """
            SELECT `last_day`, `baseline` FROM axcalendar_playtime WHERE `uuid` = ? LIMIT 1
    """;

    private final String UPDATE_PLAYTIME = """
            UPDATE axcalendar_playtime SET `last_day` = ?, `baseline` = ? WHERE `uuid` = ?
    """;

    private final String INSERT_PLAYTIME = """
            INSERT INTO axcalendar_playtime (`uuid`, `last_day`, `baseline`) VALUES (?, ?, ?)
    """;

    private final String CLAIM = """
            INSERT INTO axcalendar_data (`uuid`, `day`, `ipv4`) VALUES (?, ?, ?)
    """;

    private final String IS_CLAIMED = """
            SELECT count(*) FROM axcalendar_data WHERE `uuid` = ? AND `day` = ? LIMIT 1
    """;

    private final String GET_CLAIMED_DAYS = """
            SELECT `day` FROM axcalendar_data WHERE `uuid` = ?
    """;

    private final String COUNT_IP = """
            SELECT count(`ipv4`) FROM axcalendar_data WHERE `day` = ? AND `ipv4` = ?
    """;

    private final String DELETE_USER = """
            DELETE FROM axcalendar_data WHERE `uuid` = ?;
    """;

    public abstract Connection getConnection();

    @Override
    public abstract String getType();

    public QueryRunner getRunner() {
        return runner;
    }

    @Override
    public void setup() {
        runner = new QueryRunner();

        try (Connection conn = getConnection()) {
            runner.execute(conn, CREATE_TABLE);
            runner.execute(conn, CREATE_PLAYTIME_TABLE);
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }

    @Override
    public void claim(@NotNull Player player, Day day) {
        try (Connection conn = getConnection()) {
            runner.execute(conn, CLAIM, player.getUniqueId().toString(), day.day(), IpUtils.ipToInt(player));
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }

    @Override
    public boolean isClaimed(@NotNull Player player, Day day) {
        ScalarHandler<Long> scalarHandler = new ScalarHandler<>();
        try (Connection conn = getConnection()) {
            return runner.query(conn, IS_CLAIMED, scalarHandler, player.getUniqueId().toString(), day.day()) != 0;
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return false;
    }

    @Override
    public Set<Integer> getClaimedDays(@NotNull UUID uuid) {
        ColumnListHandler<Number> handler = new ColumnListHandler<>(1);
        Set<Integer> days = new HashSet<>();
        try (Connection conn = getConnection()) {
            for (Number day : runner.query(conn, GET_CLAIMED_DAYS, handler, uuid.toString())) {
                days.add(day.intValue());
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return days;
    }

    @Override
    public int countIps(@NotNull Player player, Day day) {
        ScalarHandler<Long> scalarHandler = new ScalarHandler<>();
        try (Connection conn = getConnection()) {
            return Math.toIntExact(runner.query(conn, COUNT_IP, scalarHandler, day.day(), IpUtils.ipToInt(player)));
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return 0;
    }

    @Override
    public void reset(@NotNull OfflinePlayer player) {
        try (Connection conn = getConnection()) {
            runner.execute(conn, DELETE_USER, player.getUniqueId().toString());
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }

    @Override
    @Nullable
    public DailyPlaytime.Entry getDailyPlaytime(@NotNull UUID uuid) {
        try (Connection conn = getConnection()) {
            Object[] row = runner.query(conn, GET_PLAYTIME, new ArrayHandler(), uuid.toString());
            if (row == null || row.length < 2) return null;
            return new DailyPlaytime.Entry(String.valueOf(row[0]), ((Number) row[1]).longValue());
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return null;
    }

    @Override
    public void setDailyPlaytime(@NotNull UUID uuid, @NotNull DailyPlaytime.Entry entry) {
        try (Connection conn = getConnection()) {
            if (runner.update(conn, UPDATE_PLAYTIME, entry.date(), entry.baseline(), uuid.toString()) == 0) {
                runner.update(conn, INSERT_PLAYTIME, uuid.toString(), entry.date(), entry.baseline());
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }

    @Override
    public abstract void disable();
}
