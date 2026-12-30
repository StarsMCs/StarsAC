package xin.starsmc.starsac;

import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

public final class StarsACPlugin extends JavaPlugin implements Listener {
    public static final String AUTHOR = LanguageSupport.AUTHOR;
    public static final String WEBSITE = LanguageSupport.WEBSITE;
    private static final String ADMIN_PERMISSION = "starsac.admin";

    private volatile Settings settings;
    private ActionExecutor actionExecutor;

    private static final class Settings {
        final boolean lenientMode;
        final boolean banOnTrigger;
        final String kickCommand;
        final String banCommand;
        final String languageId;
        final boolean configError;
        final String version;
        final LanguageSupport.Bundle bundle;

        Settings(boolean lenientMode, boolean banOnTrigger, String kickCommand, String banCommand,
                 String languageId, boolean configError, String version, LanguageSupport.Bundle bundle) {
            this.lenientMode = lenientMode;
            this.banOnTrigger = banOnTrigger;
            this.kickCommand = kickCommand;
            this.banCommand = banCommand;
            this.languageId = languageId;
            this.configError = configError;
            this.version = version;
            this.bundle = bundle;
        }
    }

    @Override
    public void onEnable() {
        saveDefaultConfig();
        actionExecutor = new ActionExecutor(this);
        Settings loaded = reloadSettings();

        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("StarsAC " + loaded.version + " enabled - Author: " + AUTHOR + ", Website: " + WEBSITE);
        getLogger().info("Lenient mode: " + (loaded.lenientMode ? "ON (all players exempted)" : "OFF (trigger on join)")
                + ", Ban on trigger: " + (loaded.banOnTrigger ? "true (ban)" : "false (kick)")
                + ", Language: " + loaded.languageId);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Settings current = settings;
        if (current == null || !shouldTrigger(current.lenientMode)) {
            return;
        }
        String kickMessage = current.bundle.messages.get("kick-message");
        if (current.banOnTrigger) {
            actionExecutor.ban(event.getPlayer(), current.banCommand, kickMessage);
        } else {
            actionExecutor.kick(event.getPlayer(), current.kickCommand, kickMessage);
        }
        getLogger().info("Triggered anti-cheat for player " + event.getPlayer().getName()
                + ": action=" + (current.banOnTrigger ? "ban" : "kick"));
    }

    static boolean shouldTrigger(boolean lenientMode) {
        return !lenientMode;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(ADMIN_PERMISSION)) {
            sender.sendMessage(format("no-permission", settings));
            return true;
        }

        if (args == null || args.length == 0 || "help".equalsIgnoreCase(args[0])) {
            sendHelp(sender, settings);
            return true;
        }

        if ("reload".equalsIgnoreCase(args[0])) {
            Settings loaded = reloadSettings();
            sender.sendMessage(format(loaded.configError ? "config-error" : "reload-success", loaded));
            return true;
        }

        sender.sendMessage(format("unknown-command", settings));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> result = new ArrayList<String>();
        if (sender.hasPermission(ADMIN_PERMISSION) && args != null && args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ENGLISH);
            String[] candidates = {"help", "reload"};
            for (int i = 0; i < candidates.length; i++) {
                if (candidates[i].startsWith(prefix)) {
                    result.add(candidates[i]);
                }
            }
        }
        return result;
    }

    private Settings reloadSettings() {
        boolean configValid = ConfigValidator.isValidFile(new File(getDataFolder(), "config.yml"));
        saveDefaultConfig();
        reloadConfig();
        Settings loaded = loadSettings(configValid);
        settings = loaded;
        if (loaded.configError) {
            getLogger().warning(ChatColor.stripColor(LanguageSupport.color(loaded.bundle.messages.get("config-error"))));
        }
        return loaded;
    }

    private Settings loadSettings(boolean configValid) {
        String languageId = LanguageSupport.ZH_CN;
        boolean lenient = false;
        boolean banOnTrigger = false;
        String kickCommand = ActionExecutor.DEFAULT_KICK_COMMAND;
        String banCommand = ActionExecutor.DEFAULT_BAN_COMMAND;
        boolean configError = !configValid;

        if (configValid) {
            String normalized = LanguageSupport.normalizeLanguage(LanguageSupport.readRawLanguage(getConfig()));
            if (normalized != null) {
                languageId = normalized;
                lenient = LanguageSupport.readLenientMode(getConfig());
                banOnTrigger = LanguageSupport.readBanOnTrigger(getConfig());
                kickCommand = LanguageSupport.readKickCommand(getConfig());
                banCommand = LanguageSupport.readBanCommand(getConfig());
            } else {
                configError = true;
            }
        }

        String version = getDescription().getVersion();
        LanguageSupport.Bundle bundle = readLanguageBundle(languageId);
        return new Settings(lenient, banOnTrigger, kickCommand, banCommand,
                languageId, configError, version, bundle);
    }

    private LanguageSupport.Bundle readLanguageBundle(String languageId) {
        String resourcePath = "lang/" + languageId + ".yml";
        InputStream bundled = getResource(resourcePath);
        if (bundled == null) {
            throw new IllegalStateException("Missing bundled language file: " + resourcePath);
        }
        try {
            return LanguageSupport.loadBundle(bundled);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load StarsAC language file: " + resourcePath, e);
        } finally {
            closeQuietly(bundled);
        }
    }

    private void sendHelp(CommandSender sender, Settings current) {
        if (current == null) {
            return;
        }
        List<String> lines = current.bundle.helpLines;
        Map<String, String> placeholders = mergePlaceholders(current);
        for (int i = 0; i < lines.size(); i++) {
            sender.sendMessage(LanguageSupport.render(lines.get(i), placeholders));
        }
    }

    private String format(String key, Settings current) {
        if (current == null) {
            return "";
        }
        String template = current.bundle.messages.get(key);
        return LanguageSupport.render(template == null ? "" : template, mergePlaceholders(current));
    }

    private Map<String, String> mergePlaceholders(Settings current) {
        Map<String, String> placeholders = new LinkedHashMap<String, String>();
        placeholders.put("%lenient%", current.bundle.messages.get(current.lenientMode ? "state-on" : "state-off"));
        placeholders.put("%lang%", current.languageId);
        placeholders.put("%author%", AUTHOR);
        placeholders.put("%website%", WEBSITE);
        placeholders.put("%version%", current.version);
        return placeholders;
    }

    private static void closeQuietly(Closeable closeable) {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (IOException ignored) {
            }
        }
    }
}
