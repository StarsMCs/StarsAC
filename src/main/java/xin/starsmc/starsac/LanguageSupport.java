package xin.starsmc.starsac;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

final class LanguageSupport {
    static final String ZH_CN = "zh_CN";
    static final String EN = "en";
    static final String AUTHOR = "lithium1182";
    static final String WEBSITE = "www.starsmc.xin";

    private LanguageSupport() {
    }

    static final class Bundle {
        final Map<String, String> messages;
        final List<String> helpLines;

        Bundle(Map<String, String> messages, List<String> helpLines) {
            this.messages = Collections.unmodifiableMap(new LinkedHashMap<String, String>(messages));
            this.helpLines = Collections.unmodifiableList(new ArrayList<String>(helpLines));
        }
    }

    static String normalizeLanguage(String raw) {
        if (raw == null) {
            return ZH_CN;
        }
        String value = raw.trim().toLowerCase(Locale.ENGLISH);
        if (value.length() == 0) {
            return ZH_CN;
        }
        String compact = value.replace("_", "").replace("-", "").replace(" ", "");
        if (compact.startsWith("zh")) {
            return ZH_CN;
        }
        if (compact.startsWith("en")) {
            return EN;
        }
        return null;
    }

    static boolean readLenientMode(ConfigurationSection config) {
        return readBoolean(config, "lenient-mode", "宽松模式", false);
    }

    static String readRawLanguage(ConfigurationSection config) {
        return readString(config, "language", "语言", ZH_CN);
    }

    static boolean readBanOnTrigger(ConfigurationSection config) {
        return readBoolean(config, "ban-on-trigger", "触发反作弊是否封禁", false);
    }

    static String readKickCommand(ConfigurationSection config) {
        return readString(config, "kick-command", "踢出命令", ActionExecutor.DEFAULT_KICK_COMMAND);
    }

    static String readBanCommand(ConfigurationSection config) {
        return readString(config, "ban-command", "封禁命令", ActionExecutor.DEFAULT_BAN_COMMAND);
    }

    private static boolean readBoolean(ConfigurationSection config, String key, String alias, boolean fallback) {
        if (config == null) {
            return fallback;
        }
        if (config.contains(key)) {
            return config.getBoolean(key, fallback);
        }
        if (config.contains(alias)) {
            return config.getBoolean(alias, fallback);
        }
        return fallback;
    }

    private static String readString(ConfigurationSection config, String key, String alias, String fallback) {
        if (config == null) {
            return fallback;
        }
        String value;
        if (config.contains(key)) {
            value = config.getString(key, fallback);
        } else if (config.contains(alias)) {
            value = config.getString(alias, fallback);
        } else {
            return fallback;
        }
        return value == null ? fallback : value;
    }

    static Bundle loadBundle(InputStream bundledStream) throws IOException {
        YamlConfiguration defaults = loadYamlFromStream(bundledStream);
        Map<String, String> messages = new LinkedHashMap<String, String>();
        for (String key : defaults.getKeys(false)) {
            if (!"help".equals(key)) {
                String value = defaults.getString(key, "");
                messages.put(key, value == null ? "" : value);
            }
        }
        List<String> helpLines = defaults.getStringList("help");
        List<String> safeHelp = helpLines == null ? new ArrayList<String>() : new ArrayList<String>(helpLines);
        return new Bundle(messages, safeHelp);
    }

    private static YamlConfiguration loadYamlFromStream(InputStream stream) throws IOException {
        Reader reader = newUtf8Reader(stream);
        try {
            return YamlConfiguration.loadConfiguration(reader);
        } finally {
            reader.close();
        }
    }

    static Reader newUtf8Reader(InputStream stream) throws UnsupportedEncodingException {
        return new InputStreamReader(stream, "UTF-8");
    }

    static String color(String text) {
        return text == null ? "" : ChatColor.translateAlternateColorCodes('&', text);
    }

    static String render(String template, Map<String, String> placeholders) {
        String value = template == null ? "" : template;
        if (placeholders != null) {
            for (Map.Entry<String, String> entry : placeholders.entrySet()) {
                value = value.replace(entry.getKey(), entry.getValue() == null ? "" : entry.getValue());
            }
        }
        return color(value);
    }
}
