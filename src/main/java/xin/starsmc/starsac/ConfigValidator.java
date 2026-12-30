package xin.starsmc.starsac;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.util.Map;

import org.yaml.snakeyaml.Yaml;

final class ConfigValidator {
    private ConfigValidator() {
    }

    static boolean isValidFile(File file) {
        if (file == null || !file.isFile()) {
            return false;
        }
        Reader reader = null;
        try {
            reader = LanguageSupport.newUtf8Reader(new FileInputStream(file));
            return isValid(reader);
        } catch (IOException e) {
            return false;
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    static boolean isValidYaml(String content) {
        return content != null && isValid(new StringReader(content));
    }

    private static boolean isValid(Reader reader) {
        Object root;
        try {
            root = new Yaml().load(reader);
        } catch (RuntimeException e) {
            return false;
        }
        if (!(root instanceof Map)) {
            return false;
        }

        Map<?, ?> map = (Map<?, ?>) root;
        if (!validBoolean(map, "lenient-mode", "宽松模式")
                || !validBoolean(map, "ban-on-trigger", "触发反作弊是否封禁")) {
            return false;
        }

        if (map.containsKey("language") && !validLanguage(map.get("language"))) {
            return false;
        }
        if (map.containsKey("语言") && !validLanguage(map.get("语言"))) {
            return false;
        }

        String[] commandKeys = {"kick-command", "ban-command", "踢出命令", "封禁命令"};
        for (int i = 0; i < commandKeys.length; i++) {
            Object value = map.get(commandKeys[i]);
            if (value != null && !(value instanceof String)) {
                return false;
            }
        }
        return true;
    }

    private static boolean validLanguage(Object value) {
        return value instanceof String && LanguageSupport.normalizeLanguage((String) value) != null;
    }

    private static boolean validBoolean(Map<?, ?> map, String key, String aliasKey) {
        if (map.containsKey(key)) {
            return isBooleanValue(map.get(key));
        }
        if (map.containsKey(aliasKey)) {
            return isBooleanValue(map.get(aliasKey));
        }
        return true;
    }

    private static boolean isBooleanValue(Object value) {
        if (value instanceof Boolean) {
            return true;
        }
        if (value instanceof String) {
            String text = ((String) value).trim();
            return "true".equalsIgnoreCase(text) || "false".equalsIgnoreCase(text);
        }
        return false;
    }
}
