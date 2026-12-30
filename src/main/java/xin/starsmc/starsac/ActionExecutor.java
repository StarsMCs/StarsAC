package xin.starsmc.starsac;

import java.lang.reflect.Method;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

final class ActionExecutor {
    static final String DEFAULT_KICK_COMMAND = "kick %player% %reason%";
    static final String DEFAULT_BAN_COMMAND = "ban %player% %reason%";

    private final Plugin plugin;
    private final Object globalScheduler;
    private final Method globalExecuteMethod;

    ActionExecutor(Plugin plugin) {
        this.plugin = plugin;
        Object scheduler = null;
        Method executeMethod = null;
        try {
            Class<?> schedulerClass = Class.forName("io.papermc.paper.threadedregions.scheduler.GlobalRegionScheduler");
            Method getter = plugin.getServer().getClass().getMethod("getGlobalRegionScheduler");
            Object instance = getter.invoke(plugin.getServer());
            if (instance != null) {
                scheduler = instance;
                executeMethod = schedulerClass.getMethod("execute", Plugin.class, Runnable.class);
            }
        } catch (Throwable ignored) {
        }
        this.globalScheduler = scheduler;
        this.globalExecuteMethod = executeMethod;
    }

    void kick(Player player, String kickCommand, String kickMessage) {
        final Player target = player;
        final String kickScreenMessage = kickMessage;
        final String command = buildCommand(kickCommand, player.getName(),
                player.getUniqueId().toString(), toPlainReason(kickScreenMessage));

        if (command.length() == 0) {
            target.kickPlayer(kickScreenMessage);
            return;
        }

        runOnConsoleThread(new Runnable() {
            @Override
            public void run() {
                if (!dispatch(command) && target.isOnline()) {
                    target.kickPlayer(kickScreenMessage);
                }
            }
        });
    }

    void ban(Player player, String banCommand, String kickMessage) {
        String template = (banCommand == null || banCommand.trim().length() == 0)
                ? DEFAULT_BAN_COMMAND : banCommand;
        final String command = buildCommand(template, player.getName(),
                player.getUniqueId().toString(), toPlainReason(kickMessage));
        final Player target = player;
        final String kickScreenMessage = kickMessage;

        runOnConsoleThread(new Runnable() {
            @Override
            public void run() {
                dispatch(command);
                if (target.isOnline()) {
                    target.kickPlayer(kickScreenMessage);
                }
            }
        });
    }

    static String buildCommand(String template, String playerName, String uuid, String plainReason) {
        if (template == null) {
            return "";
        }
        String command = template.trim()
                .replace("%player%", playerName == null ? "" : playerName)
                .replace("%uuid%", uuid == null ? "" : uuid)
                .replace("%reason%", plainReason == null ? "" : plainReason);
        while (command.startsWith("/")) {
            command = command.substring(1).trim();
        }
        return command;
    }

    static String toPlainReason(String kickMessage) {
        if (kickMessage == null) {
            return "";
        }
        String stripped = ChatColor.stripColor(LanguageSupport.color(kickMessage));
        if (stripped == null) {
            return "";
        }
        String plain = stripped.replace('\r', ' ').replace('\n', ' ').trim();
        while (plain.contains("  ")) {
            plain = plain.replace("  ", " ");
        }
        return plain;
    }

    private boolean dispatch(String command) {
        try {
            return plugin.getServer().dispatchCommand(plugin.getServer().getConsoleSender(), command);
        } catch (Throwable throwable) {
            plugin.getLogger().warning("Failed to execute console command '" + command + "': " + throwable.getMessage());
            return false;
        }
    }

    private void runOnConsoleThread(Runnable task) {
        if (globalScheduler != null) {
            try {
                globalExecuteMethod.invoke(globalScheduler, plugin, task);
                return;
            } catch (Throwable throwable) {
                plugin.getLogger().warning("Failed to schedule Folia global task, running directly: " + throwable.getMessage());
            }
        }
        task.run();
    }
}
