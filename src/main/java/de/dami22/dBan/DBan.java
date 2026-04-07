package de.dami22.dBan;

import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerLoginEvent;
import java.util.Set;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.command.Command;
import java.util.List;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import org.bukkit.command.CommandSender;
import java.util.regex.Matcher;
import net.md_5.bungee.api.ChatColor;
import java.util.regex.Pattern;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.IOException;
import org.bukkit.plugin.Plugin;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import java.io.File;
import org.bukkit.command.CommandExecutor;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

public class DBan extends JavaPlugin implements Listener, CommandExecutor
{
    private File punishmentsFile;
    private FileConfiguration punishmentsConfig;
    
    public void onEnable() {
        this.saveDefaultConfig();
        this.createPunishmentsConfig();
        Bukkit.getPluginManager().registerEvents((Listener)this, (Plugin)this);
        this.getCommand("kick").setExecutor((CommandExecutor)this);
        this.getCommand("ban").setExecutor((CommandExecutor)this);
        this.getCommand("unban").setExecutor((CommandExecutor)this);
        this.getCommand("mute").setExecutor((CommandExecutor)this);
        this.getCommand("unmute").setExecutor((CommandExecutor)this);
        this.getCommand("banlist").setExecutor((CommandExecutor)this);
        this.getCommand("mutelist").setExecutor((CommandExecutor)this);
        this.getCommand("dbanreload").setExecutor((CommandExecutor)this);
        this.getCommand("warn").setExecutor((CommandExecutor)this);
        this.getCommand("warnings").setExecutor((CommandExecutor)this);
        this.getCommand("clearwarns").setExecutor((CommandExecutor)this);
        this.getCommand("history").setExecutor((CommandExecutor)this);
        this.getCommand("ipban").setExecutor((CommandExecutor)this);
        this.getCommand("ipunban").setExecutor((CommandExecutor)this);
        final String[] array;
        final String[] logo = array = new String[] { "&b  _____          _______ _______ _    _ _____ _____ ____   _____", "&b |  __ \\        / ____|__   __| |  | |  __ \\_   _/ __ \\ / ____|", "&b | |  | |______| (___    | |  | |  | | |  | || || |  | | (___", "&b | |  | |______|\\___ \\   | |  | |  | | |  | || || |  | |\\___ \\", "&b | |__| |      ____) |  | |  | |__| | |__| |_| || |__| |____) |", "&b |_____/      |_____/   |_|   \\____/|_____/_____\\____/|_____/", "&7             v" + this.getDescription().getVersion() + " by d-Studios" };
        for (final String line : array) {
            Bukkit.getConsoleSender().sendMessage(this.color(line));
        }
        this.getLogger().info("DBan System erfolgreich geladen!");
    }
    
    private void createPunishmentsConfig() {
        this.punishmentsFile = new File(this.getDataFolder(), "punishments.yml");
        if (!this.punishmentsFile.exists()) {
            this.punishmentsFile.getParentFile().mkdirs();
            try {
                this.punishmentsFile.createNewFile();
            }
            catch (final IOException e) {
                e.printStackTrace();
            }
        }
        this.punishmentsConfig = (FileConfiguration)YamlConfiguration.loadConfiguration(this.punishmentsFile);
    }
    
    private void savePunishments() {
        try {
            this.punishmentsConfig.save(this.punishmentsFile);
        }
        catch (final IOException e) {
            e.printStackTrace();
        }
    }
    
    private String color(String text) {
        if (text == null) {
            return "";
        }
        final Pattern pattern = Pattern.compile("&#[a-fA-F0-9]{6}");
        for (Matcher matcher = pattern.matcher(text); matcher.find(); matcher = pattern.matcher(text)) {
            final String hexCode = text.substring(matcher.start(), matcher.end());
            final String replaceSharp = hexCode.replace("&#", "#");
            try {
                text = text.replace(hexCode, ChatColor.of(replaceSharp).toString());
            }
            catch (final Exception e) {
                text = text.replace(hexCode, "");
            }
        }
        return ChatColor.translateAlternateColorCodes('&', text);
    }
    
    private String getMsg(final String key) {
        return this.color(this.getConfig().getString("messages." + key, "&cMessage not found: " + key));
    }
    
    private String getPrefix() {
        return this.color(this.getConfig().getString("messages.prefix"));
    }
    
    private long parseDuration(String arg) {
        if (arg == null) {
            return -1L;
        }
        arg = arg.toLowerCase();
        long multiplier = 0L;
        if (arg.endsWith("s")) {
            multiplier = 1000L;
        }
        else if (arg.endsWith("m")) {
            multiplier = 60000L;
        }
        else if (arg.endsWith("h")) {
            multiplier = 3600000L;
        }
        else {
            if (!arg.endsWith("d")) {
                return -1L;
            }
            multiplier = 86400000L;
        }
        try {
            return Long.parseLong(arg.substring(0, arg.length() - 1)) * multiplier;
        }
        catch (final NumberFormatException e) {
            return -1L;
        }
    }
    
    private String formatRemainingTime(final long millis) {
        final long seconds = millis / 1000L;
        final long minutes = seconds / 60L;
        final long hours = minutes / 60L;
        final long days = hours / 24L;
        if (days > 0L) {
            return days + "d " + hours % 24L;
        }
        if (hours > 0L) {
            return hours + "h " + minutes % 60L;
        }
        if (minutes > 0L) {
            return minutes + "m " + seconds % 60L;
        }
        return "" + seconds;
    }
    
    private long getMaxDuration(final CommandSender sender, final String type) {
        if (sender.hasPermission("dban.maxduration." + type + ".permanent")) {
            return -1L;
        }
        if (this.getConfig().isList("rank-limits." + type)) {
            long maxAllowed = 0L;
            for (final Object entry : this.getConfig().getList("rank-limits." + type)) {
                if (entry instanceof LinkedHashMap) {
                    final LinkedHashMap<?, ?> map = (LinkedHashMap<?, ?>)entry;
                    final String perm = (String)map.get("permission");
                    final Object daysObj = map.get("days");
                    if (perm == null || daysObj == null || !sender.hasPermission(perm)) {
                        continue;
                    }
                    final long days = ((Number)daysObj).longValue();
                    final long ms = days * 24L * 60L * 60L * 1000L;
                    if (ms <= maxAllowed) {
                        continue;
                    }
                    maxAllowed = ms;
                }
            }
            if (maxAllowed > 0L) {
                return maxAllowed;
            }
        }
        final long[] array;
        final long[] standardLimits = array = new long[] { 365L, 90L, 30L, 14L, 7L, 3L, 1L };
        for (int length = array.length, i = 0; i < length; ++i) {
            final long days2 = array[i];
            if (sender.hasPermission("dban.maxduration." + type + "." + days2)) {
                return days2 * 24L * 60L * 60L * 1000L;
            }
        }
        final long defaultLimit = this.getConfig().getLong("default-max-duration." + type, -2L);
        if (defaultLimit == -2L) {
            return -1L;
        }
        return defaultLimit * 1000L;
    }
    
    private void addHistory(final String uuid, final String playerName, final String type, final String reason, final String admin, final String duration) {
        final int index = this.punishmentsConfig.getList("history." + uuid, (List)new ArrayList()).size();
        final String path = "history." + uuid + "." + index;
        this.punishmentsConfig.set(path + ".name", (Object)playerName);
        this.punishmentsConfig.set(path + ".type", (Object)type);
        this.punishmentsConfig.set(path + ".reason", (Object)reason);
        this.punishmentsConfig.set(path + ".admin", (Object)admin);
        this.punishmentsConfig.set(path + ".duration", (Object)duration);
        this.punishmentsConfig.set(path + ".timestamp", (Object)System.currentTimeMillis());
        this.savePunishments();
    }
    
    public boolean onCommand(final CommandSender sender, final Command cmd, final String label, final String[] args) {
        if (cmd.getName().equalsIgnoreCase("kick")) {
            if (!sender.hasPermission("dban.kick")) {
                sender.sendMessage(this.getPrefix() + this.getMsg("no_perm"));
                return true;
            }
            if (args.length < 2) {
                sender.sendMessage(this.getPrefix() + this.getMsg("usage_kick"));
                return true;
            }
            final Player target = Bukkit.getPlayer(args[0]);
            if (target == null) {
                sender.sendMessage(this.getPrefix() + this.getMsg("player_not_found"));
                return true;
            }
            final String reason = this.buildReason(args, 1);
            target.kickPlayer(this.getMsg("kick_screen").replace("%reason%", reason).replace("%admin%", sender.getName()));
            Bukkit.broadcastMessage(this.getPrefix() + this.getMsg("kick_broadcast").replace("%player%", target.getName()).replace("%reason%", reason));
            this.addHistory(target.getUniqueId().toString(), target.getName(), "KICK", reason, sender.getName(), "-");
            return true;
        }
        else if (cmd.getName().equalsIgnoreCase("ban")) {
            if (!sender.hasPermission("dban.ban")) {
                sender.sendMessage(this.getPrefix() + this.getMsg("no_perm"));
                return true;
            }
            if (args.length < 2) {
                sender.sendMessage(this.getPrefix() + this.getMsg("usage_ban"));
                return true;
            }
            final OfflinePlayer target2 = Bukkit.getOfflinePlayer(args[0]);
            final long duration = this.parseDuration(args[1]);
            long end = -1L;
            String reason2;
            String timeDisplay;
            if (duration > 0L) {
                final long maxDur = this.getMaxDuration(sender, "ban");
                if (maxDur != -1L && duration > maxDur) {
                    sender.sendMessage(this.getPrefix() + this.getMsg("duration_too_long").replace("%max%", this.formatRemainingTime(maxDur)));
                    return true;
                }
                end = System.currentTimeMillis() + duration;
                reason2 = this.buildReason(args, 2);
                timeDisplay = args[1];
            }
            else {
                final long maxDur = this.getMaxDuration(sender, "ban");
                if (maxDur != -1L) {
                    sender.sendMessage(this.getPrefix() + this.getMsg("no_permanent").replace("%max%", this.formatRemainingTime(maxDur)));
                    return true;
                }
                reason2 = this.buildReason(args, 1);
                timeDisplay = "Permanent";
            }
            if (reason2.isEmpty()) {
                reason2 = "Kein Grund";
            }
            this.punishmentsConfig.set("bans." + String.valueOf(target2.getUniqueId()) + ".name", (Object)target2.getName());
            this.punishmentsConfig.set("bans." + String.valueOf(target2.getUniqueId()) + ".reason", (Object)reason2);
            this.punishmentsConfig.set("bans." + String.valueOf(target2.getUniqueId()) + ".admin", (Object)sender.getName());
            this.punishmentsConfig.set("bans." + String.valueOf(target2.getUniqueId()) + ".end", (Object)end);
            this.savePunishments();
            this.addHistory(target2.getUniqueId().toString(), (target2.getName() != null) ? target2.getName() : args[0], "BAN", reason2, sender.getName(), timeDisplay);
            if (target2.isOnline()) {
                target2.getPlayer().kickPlayer(this.getMsg("ban_screen").replace("%reason%", reason2).replace("%admin%", sender.getName()).replace("%duration%", timeDisplay));
            }
            final String msgKey = (end == -1L) ? "ban_broadcast" : "tempban_broadcast";
            Bukkit.broadcastMessage(this.getPrefix() + this.getMsg(msgKey).replace("%player%", (target2.getName() != null) ? target2.getName() : args[0]).replace("%reason%", reason2).replace("%duration%", timeDisplay));
            return true;
        }
        else if (cmd.getName().equalsIgnoreCase("unban")) {
            if (!sender.hasPermission("dban.unban")) {
                sender.sendMessage(this.getPrefix() + this.getMsg("no_perm"));
                return true;
            }
            if (args.length != 1) {
                sender.sendMessage(this.getPrefix() + this.getMsg("usage_unban"));
                return true;
            }
            final OfflinePlayer target2 = Bukkit.getOfflinePlayer(args[0]);
            if (this.punishmentsConfig.contains("bans." + String.valueOf(target2.getUniqueId()))) {
                this.punishmentsConfig.set("bans." + String.valueOf(target2.getUniqueId()), (Object)null);
                this.savePunishments();
                sender.sendMessage(this.getPrefix() + this.getMsg("unban_success").replace("%player%", args[0]));
            }
            else {
                sender.sendMessage(this.getPrefix() + this.getMsg("not_banned"));
            }
            return true;
        }
        else if (cmd.getName().equalsIgnoreCase("mute")) {
            if (!sender.hasPermission("dban.mute")) {
                sender.sendMessage(this.getPrefix() + this.getMsg("no_perm"));
                return true;
            }
            if (args.length < 2) {
                sender.sendMessage(this.getPrefix() + this.getMsg("usage_mute"));
                return true;
            }
            final OfflinePlayer target2 = Bukkit.getOfflinePlayer(args[0]);
            final long duration = this.parseDuration(args[1]);
            long end = -1L;
            String reason2;
            String timeDisplay;
            if (duration > 0L) {
                final long maxDur = this.getMaxDuration(sender, "mute");
                if (maxDur != -1L && duration > maxDur) {
                    sender.sendMessage(this.getPrefix() + this.getMsg("duration_too_long").replace("%max%", this.formatRemainingTime(maxDur)));
                    return true;
                }
                end = System.currentTimeMillis() + duration;
                reason2 = this.buildReason(args, 2);
                timeDisplay = args[1];
            }
            else {
                final long maxDur = this.getMaxDuration(sender, "mute");
                if (maxDur != -1L) {
                    sender.sendMessage(this.getPrefix() + this.getMsg("no_permanent").replace("%max%", this.formatRemainingTime(maxDur)));
                    return true;
                }
                reason2 = this.buildReason(args, 1);
                timeDisplay = "Permanent";
            }
            if (reason2.isEmpty()) {
                reason2 = "Kein Grund";
            }
            this.punishmentsConfig.set("mutes." + String.valueOf(target2.getUniqueId()) + ".name", (Object)target2.getName());
            this.punishmentsConfig.set("mutes." + String.valueOf(target2.getUniqueId()) + ".reason", (Object)reason2);
            this.punishmentsConfig.set("mutes." + String.valueOf(target2.getUniqueId()) + ".admin", (Object)sender.getName());
            this.punishmentsConfig.set("mutes." + String.valueOf(target2.getUniqueId()) + ".end", (Object)end);
            this.savePunishments();
            this.addHistory(target2.getUniqueId().toString(), (target2.getName() != null) ? target2.getName() : args[0], "MUTE", reason2, sender.getName(), timeDisplay);
            final String msgKey = (end == -1L) ? "mute_broadcast" : "tempmute_broadcast";
            Bukkit.broadcastMessage(this.getPrefix() + this.getMsg(msgKey).replace("%player%", (target2.getName() != null) ? target2.getName() : args[0]).replace("%reason%", reason2).replace("%duration%", timeDisplay));
            return true;
        }
        else if (cmd.getName().equalsIgnoreCase("unmute")) {
            if (!sender.hasPermission("dban.unmute")) {
                sender.sendMessage(this.getPrefix() + this.getMsg("no_perm"));
                return true;
            }
            if (args.length != 1) {
                sender.sendMessage(this.getPrefix() + this.getMsg("usage_unmute"));
                return true;
            }
            final OfflinePlayer target2 = Bukkit.getOfflinePlayer(args[0]);
            if (this.punishmentsConfig.contains("mutes." + String.valueOf(target2.getUniqueId()))) {
                this.punishmentsConfig.set("mutes." + String.valueOf(target2.getUniqueId()), (Object)null);
                this.savePunishments();
                sender.sendMessage(this.getPrefix() + this.getMsg("unmute_success").replace("%player%", args[0]));
            }
            else {
                sender.sendMessage(this.getPrefix() + this.getMsg("not_muted"));
            }
            return true;
        }
        else if (cmd.getName().equalsIgnoreCase("warn")) {
            if (!sender.hasPermission("dban.warn")) {
                sender.sendMessage(this.getPrefix() + this.getMsg("no_perm"));
                return true;
            }
            if (args.length < 2) {
                sender.sendMessage(this.getPrefix() + this.color("&#FF0000Benutze: /warn <Spieler> <Grund>"));
                return true;
            }
            final Player target = Bukkit.getPlayer(args[0]);
            if (target == null) {
                sender.sendMessage(this.getPrefix() + this.getMsg("player_not_found"));
                return true;
            }
            final String reason = this.buildReason(args, 1);
            String uuid = null;
            int warnIndex = 0;
            for (uuid = target.getUniqueId().toString(), warnIndex = 0; this.punishmentsConfig.contains("warns." + uuid + "." + warnIndex); ++warnIndex) {}
            this.punishmentsConfig.set("warns." + uuid + "." + warnIndex + ".reason", (Object)reason);
            this.punishmentsConfig.set("warns." + uuid + "." + warnIndex + ".admin", (Object)sender.getName());
            this.punishmentsConfig.set("warns." + uuid + "." + warnIndex + ".timestamp", (Object)System.currentTimeMillis());
            this.savePunishments();
            this.addHistory(uuid, target.getName(), "WARN", reason, sender.getName(), "-");
            final int totalWarns = warnIndex + 1;
            target.sendMessage(this.getPrefix() + this.color("&#FF0000Du wurdest verwarnt! (&e" + totalWarns + ". Verwarnung&c)").replace("%reason%", reason));
            target.sendMessage(this.getPrefix() + this.color("&7Grund: &e" + reason));
            Bukkit.broadcastMessage(this.getPrefix() + this.color("&#4CFF00" + target.getName() + " &7wurde verwarnt &8(&e" + totalWarns + "x&8)&7. Grund: &e" + reason + " &8| &7Von: &b" + sender.getName()));
            final int maxWarns = this.getConfig().getInt("auto-punish.warns-for-ban", 0);
            if (maxWarns > 0 && totalWarns >= maxWarns) {
                final String banReason = this.getConfig().getString("auto-punish.ban-reason", "Zu viele Verwarnungen");
                final long autoBanDays = this.getConfig().getLong("auto-punish.ban-days", 7L);
                final long end2 = System.currentTimeMillis() + autoBanDays * 24L * 60L * 60L * 1000L;
                this.punishmentsConfig.set("bans." + uuid + ".name", (Object)target.getName());
                this.punishmentsConfig.set("bans." + uuid + ".reason", (Object)banReason);
                this.punishmentsConfig.set("bans." + uuid + ".admin", (Object)"System");
                this.punishmentsConfig.set("bans." + uuid + ".end", (Object)end2);
                this.savePunishments();
                target.kickPlayer(this.color("&4Automatischer Ban nach " + totalWarns + """
                                                                                         Verwarnungen!
                                                                                        
                                                                                        &7Grund: &e""" + banReason));
                Bukkit.broadcastMessage(this.getPrefix() + this.color("&#4CFF00" + target.getName() + " &7wurde automatisch f\u00fcr &e" + autoBanDays + "d &7gebannt. &8(Max. Verwarnungen erreicht)"));
            }
            return true;
        }
        else if (cmd.getName().equalsIgnoreCase("warnings")) {
            if (!sender.hasPermission("dban.warnings")) {
                sender.sendMessage(this.getPrefix() + this.getMsg("no_perm"));
                return true;
            }
            if (args.length != 1) {
                sender.sendMessage(this.getPrefix() + this.color("&#FF0000Benutze: /warnings <Spieler>"));
                return true;
            }
            final OfflinePlayer target2 = Bukkit.getOfflinePlayer(args[0]);
            final String uuid2 = target2.getUniqueId().toString();
            sender.sendMessage(this.color("&8&m                                                    "));
            sender.sendMessage(this.color("           " + this.getPrefix() + "&7- &e&lVERWARNUNGEN: &f" + ((target2.getName() != null) ? target2.getName() : args[0])));
            sender.sendMessage(" ");
            int count = 0;
            for (count = 0; this.punishmentsConfig.contains("warns." + uuid2 + "." + count); ++count) {
                final String reason3 = this.punishmentsConfig.getString("warns." + uuid2 + "." + count + ".reason");
                final String admin = this.punishmentsConfig.getString("warns." + uuid2 + "." + count + ".admin");
                sender.sendMessage(this.color("  &8[&e" + (count + 1) + "&8] &7Grund: &f" + reason3 + " &8| &7Von: &b" + admin));
            }
            if (count == 0) {
                sender.sendMessage(this.color("  &7Keine Verwarnungen."));
            }
            sender.sendMessage(this.color("&8&m                                                    "));
            return true;
        }
        else if (cmd.getName().equalsIgnoreCase("clearwarns")) {
            if (!sender.hasPermission("dban.clearwarns")) {
                sender.sendMessage(this.getPrefix() + this.getMsg("no_perm"));
                return true;
            }
            if (args.length != 1) {
                sender.sendMessage(this.getPrefix() + this.color("&#FF0000Benutze: /clearwarns <Spieler>"));
                return true;
            }
            final OfflinePlayer target2 = Bukkit.getOfflinePlayer(args[0]);
            this.punishmentsConfig.set("warns." + String.valueOf(target2.getUniqueId()), (Object)null);
            this.savePunishments();
            sender.sendMessage(this.getPrefix() + this.color("&#4CFF00Verwarnungen von &f" + ((target2.getName() != null) ? target2.getName() : args[0]) + " &agel\u00f6scht."));
            return true;
        }
        else if (cmd.getName().equalsIgnoreCase("history")) {
            if (!sender.hasPermission("dban.history")) {
                sender.sendMessage(this.getPrefix() + this.getMsg("no_perm"));
                return true;
            }
            if (args.length != 1) {
                sender.sendMessage(this.getPrefix() + this.color("&#FF0000Benutze: /history <Spieler>"));
                return true;
            }
            final OfflinePlayer target2 = Bukkit.getOfflinePlayer(args[0]);
            final String uuid2 = target2.getUniqueId().toString();
            sender.sendMessage(this.color("&8&m                                                    "));
            sender.sendMessage(this.color("           " + this.getPrefix() + "&7- &6&lHISTORY: &f" + ((target2.getName() != null) ? target2.getName() : args[0])));
            sender.sendMessage(" ");
            if (!this.punishmentsConfig.contains("history." + uuid2)) {
                sender.sendMessage(this.color("  &7Keine History vorhanden."));
                sender.sendMessage(this.color("&8&m                                                    "));
                return true;
            }
            int i = 0;
            for (i = 0; this.punishmentsConfig.contains("history." + uuid2 + "." + i); ++i) {
                final String type = this.punishmentsConfig.getString("history." + uuid2 + "." + i + ".type");
                final String reason4 = this.punishmentsConfig.getString("history." + uuid2 + "." + i + ".reason");
                final String admin2 = this.punishmentsConfig.getString("history." + uuid2 + "." + i + ".admin");
                final String duration2 = this.punishmentsConfig.getString("history." + uuid2 + "." + i + ".duration");
                final String typeColor = type.equals("BAN") ? "&4" : (type.equals("MUTE") ? "&6" : (type.equals("WARN") ? "&e" : "&7"));
                sender.sendMessage(this.color("  &8[" + typeColor + type + "&8] &7Grund: &f" + reason4 + " &8| &7Von: &b" + admin2 + " &8| &7Dauer: &e" + duration2));
            }
            if (i == 0) {
                sender.sendMessage(this.color("  &7Keine History vorhanden."));
            }
            sender.sendMessage(this.color("&8&m                                                    "));
            return true;
        }
        else if (cmd.getName().equalsIgnoreCase("ipban")) {
            if (!sender.hasPermission("dban.ipban")) {
                sender.sendMessage(this.getPrefix() + this.getMsg("no_perm"));
                return true;
            }
            if (args.length < 1) {
                sender.sendMessage(this.getPrefix() + this.color("&#FF0000Benutze: /ipban <Spieler> [Grund]"));
                return true;
            }
            final Player target = Bukkit.getPlayer(args[0]);
            if (target == null) {
                sender.sendMessage(this.getPrefix() + this.getMsg("player_not_found"));
                return true;
            }
            final String ip = target.getAddress().getAddress().getHostAddress();
            String reason5 = this.buildReason(args, 1);
            if (reason5.isEmpty()) {
                reason5 = "IP-Ban";
            }
            this.punishmentsConfig.set("ipbans." + ip + ".player", (Object)target.getName());
            this.punishmentsConfig.set("ipbans." + ip + ".reason", (Object)reason5);
            this.punishmentsConfig.set("ipbans." + ip + ".admin", (Object)sender.getName());
            this.savePunishments();
            target.kickPlayer(this.color("""
                                         &4Du wurdest per IP gebannt!
                                         
                                         &7Grund: &e""" + reason5 + "\n&7Von: &b" + sender.getName()));
            Bukkit.broadcastMessage(this.getPrefix() + this.color("&#4CFF00" + target.getName() + " &7wurde per &4IP &7gebannt. Grund: &e" + reason5));
            return true;
        }
        else if (cmd.getName().equalsIgnoreCase("ipunban")) {
            if (!sender.hasPermission("dban.ipban")) {
                sender.sendMessage(this.getPrefix() + this.getMsg("no_perm"));
                return true;
            }
            if (args.length != 1) {
                sender.sendMessage(this.getPrefix() + this.color("&#FF0000Benutze: /ipunban <IP>"));
                return true;
            }
            if (this.punishmentsConfig.contains("ipbans." + args[0])) {
                this.punishmentsConfig.set("ipbans." + args[0], (Object)null);
                this.savePunishments();
                sender.sendMessage(this.getPrefix() + this.color("&#4CFF00IP &f" + args[0] + " &awurde entbannt."));
            }
            else {
                sender.sendMessage(this.getPrefix() + this.color("&#FF0000Diese IP ist nicht gebannt."));
            }
            return true;
        }
        else if (cmd.getName().equalsIgnoreCase("banlist")) {
            if (!sender.hasPermission("dban.banlist")) {
                return true;
            }
            this.listPunishments(sender, "bans", "BANLIST");
            return true;
        }
        else if (cmd.getName().equalsIgnoreCase("mutelist")) {
            if (!sender.hasPermission("dban.mutelist")) {
                return true;
            }
            this.listPunishments(sender, "mutes", "MUTELIST");
            return true;
        }
        else {
            if (!cmd.getName().equalsIgnoreCase("dbanreload")) {
                return false;
            }
            if (!sender.hasPermission("dban.reload")) {
                return true;
            }
            this.reloadConfig();
            this.createPunishmentsConfig();
            sender.sendMessage(this.getPrefix() + this.getMsg("reload_success"));
            return true;
        }
    }
    
    private void listPunishments(final CommandSender sender, final String section, final String title) {
        sender.sendMessage(this.color("&8&m                                                    "));
        sender.sendMessage(this.color("           " + this.getPrefix() + "&7- &c&l" + title));
        sender.sendMessage(" ");
        if (this.punishmentsConfig.getConfigurationSection(section) == null) {
            sender.sendMessage(this.color("  &7Keine aktiven Eintr\u00e4ge."));
            sender.sendMessage(this.color("&8&m                                                    "));
            return;
        }
        final Set<String> keys = this.punishmentsConfig.getConfigurationSection(section).getKeys(false);
        int count = 0;
        for (String uuid : keys) {
            final long end = this.punishmentsConfig.getLong(section + "." + uuid + ".end");
            if (end == -1L || end > System.currentTimeMillis()) {
                ++count;
                final String name = this.punishmentsConfig.getString(section + "." + uuid + ".name");
                final String reason = this.punishmentsConfig.getString(section + "." + uuid + ".reason");
                final String admin = this.punishmentsConfig.getString(section + "." + uuid + ".admin");
                final String duration = (end == -1L) ? "&4Permanent" : ("&e" + this.formatRemainingTime(end - System.currentTimeMillis()));
                sender.sendMessage(this.color(" &8» &c" + name));
                sender.sendMessage(this.color("    &8\u25aa &7Grund: &f" + reason));
                sender.sendMessage(this.color("    &8\u25aa &7Von: &b" + admin + " &8| &7Dauer: " + duration));
                sender.sendMessage(" ");
            }
        }
        if (count == 0) {
            sender.sendMessage(this.color("  &7Keine aktiven Eintr\u00e4ge."));
        }
        sender.sendMessage(this.color("&8&m                                                    "));
    }
    
    private String buildReason(final String[] args, final int start) {
        final StringBuilder sb = new StringBuilder();
        for (int i = start; i < args.length; ++i) {
            sb.append(args[i]).append(" ");
        }
        return sb.toString().trim();
    }
    
    @EventHandler
    public void onLogin(final PlayerLoginEvent e) {
        final String uuid = e.getPlayer().getUniqueId().toString();
        final String ip = e.getAddress().getHostAddress();
        if (this.punishmentsConfig.contains("ipbans." + ip)) {
            final String reason = this.punishmentsConfig.getString("ipbans." + ip + ".reason");
            final String admin = this.punishmentsConfig.getString("ipbans." + ip + ".admin");
            e.disallow(PlayerLoginEvent.Result.KICK_BANNED, this.color("""
                                                                       &4Du bist per IP gebannt!
                                                                       
                                                                       &7Grund: &e""" + reason + "\n&7Von: &b" + admin));
            return;
        }
        if (this.punishmentsConfig.contains("bans." + uuid)) {
            final long end = this.punishmentsConfig.getLong("bans." + uuid + ".end");
            if (end != -1L && System.currentTimeMillis() > end) {
                this.punishmentsConfig.set("bans." + uuid, (Object)null);
                this.savePunishments();
                return;
            }
            final String reason2 = this.punishmentsConfig.getString("bans." + uuid + ".reason");
            final String admin2 = this.punishmentsConfig.getString("bans." + uuid + ".admin");
            final String duration = (end == -1L) ? "Permanent" : this.formatRemainingTime(end - System.currentTimeMillis());
            e.disallow(PlayerLoginEvent.Result.KICK_BANNED, this.getMsg("ban_screen").replace("%reason%", reason2).replace("%admin%", admin2).replace("%duration%", duration));
        }
    }
    
    @EventHandler
    public void onChat(final AsyncPlayerChatEvent e) {
        final String uuid = e.getPlayer().getUniqueId().toString();
        if (this.punishmentsConfig.contains("mutes." + uuid)) {
            final long end = this.punishmentsConfig.getLong("mutes." + uuid + ".end");
            if (end != -1L && System.currentTimeMillis() > end) {
                this.punishmentsConfig.set("mutes." + uuid, (Object)null);
                this.savePunishments();
                return;
            }
            e.setCancelled(true);
            final String reason = this.punishmentsConfig.getString("mutes." + uuid + ".reason");
            final String duration = (end == -1L) ? "Permanent" : this.formatRemainingTime(end - System.currentTimeMillis());
            e.getPlayer().sendMessage(this.getPrefix() + this.getMsg("mute_chat_deny").replace("%reason%", reason).replace("%duration%", duration));
        }
    }
}
