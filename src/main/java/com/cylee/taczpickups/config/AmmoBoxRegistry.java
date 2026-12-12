package com.cylee.taczpickups.config;

import com.cylee.taczpickups.TaczPickups;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.loading.FMLPaths;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

public final class AmmoBoxRegistry {
    private static volatile Map<String, AmmoBoxDefinition> serverDefinitions = Collections.emptyMap();
    private static volatile Map<String, AmmoBoxDefinition> clientDefinitions = Collections.emptyMap();
    @Nullable
    private static volatile Runnable onClientSyncCallback;

    public record ReloadResult(int loaded, int failed, List<String> errors) {}

    private AmmoBoxRegistry() {}

    public static Path getConfigDir() {
        return FMLPaths.CONFIGDIR.get().resolve(TaczPickups.MODID).resolve("ammo_boxes");
    }

    public static void setOnClientSyncCallback(@Nullable Runnable callback) {
        onClientSyncCallback = callback;
    }

    public static ReloadResult reloadFromDisk() {
        Path dir = getConfigDir();
        List<String> errors = new ArrayList<>();
        try {
            boolean dirExisted = Files.exists(dir);
            Files.createDirectories(dir);
            if (!dirExisted || !hasYamlFiles(dir)) {
                DefaultAmmoBoxConfigs.writeDefaults(dir);
            }
        } catch (IOException e) {
            String msg = "Failed to initialize ammo_boxes config directory: " + e.getMessage();
            TaczPickups.LOGGER.error(msg, e);
            errors.add(msg);
            return new ReloadResult(0, 1, errors);
        }

        List<Path> files;
        try (Stream<Path> stream = Files.list(dir)) {
            files = stream
                    .filter(Files::isRegularFile)
                    .filter(AmmoBoxRegistry::isYamlFile)
                    .sorted()
                    .toList();
        } catch (IOException e) {
            String msg = "Failed to list ammo_boxes config files: " + e.getMessage();
            TaczPickups.LOGGER.error(msg, e);
            errors.add(msg);
            return new ReloadResult(0, 1, errors);
        }

        List<AmmoBoxDefinition> parsedList = new ArrayList<>();
        int failed = 0;
        Yaml yaml = new Yaml(new SafeConstructor(new LoaderOptions()));

        for (Path file : files) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                Object raw = yaml.load(reader);
                if (!(raw instanceof Map<?, ?> map)) {
                    throw new IllegalArgumentException("Root YAML document must be a mapping");
                }
                parsedList.add(parseDefinition(file, map));
            } catch (Exception e) {
                failed++;
                String msg = file.getFileName() + ": " + e.getMessage();
                TaczPickups.LOGGER.error("Failed to load ammo box config {}", msg, e);
                errors.add(msg);
            }
        }

        parsedList.sort(Comparator.comparingInt(AmmoBoxDefinition::sortOrder).thenComparing(AmmoBoxDefinition::id));
        Map<String, AmmoBoxDefinition> loaded = new LinkedHashMap<>();
        for (AmmoBoxDefinition def : parsedList) {
            loaded.put(def.id(), def);
        }

        serverDefinitions = Collections.unmodifiableMap(loaded);
        TaczPickups.LOGGER.info("Loaded {} ammo box definitions ({} failed) from {}", loaded.size(), failed, dir);
        Runnable callback = onClientSyncCallback;
        if (callback != null) {
            callback.run();
        }
        return new ReloadResult(loaded.size(), failed, errors);
    }

    public static void applySynced(List<AmmoBoxDefinition> synced) {
        Map<String, AmmoBoxDefinition> map = new LinkedHashMap<>();
        for (AmmoBoxDefinition def : synced) {
            map.put(def.id(), def);
        }
        clientDefinitions = Collections.unmodifiableMap(map);
        Runnable callback = onClientSyncCallback;
        if (callback != null) {
            callback.run();
        }
    }

    public static void clearClientSynced() {
        clientDefinitions = Collections.emptyMap();
        Runnable callback = onClientSyncCallback;
        if (callback != null) {
            callback.run();
        }
    }

    private static Map<String, AmmoBoxDefinition> activeClientMap() {
        return clientDefinitions.isEmpty() ? serverDefinitions : clientDefinitions;
    }

    @Nullable
    public static AmmoBoxDefinition get(String id) {
        if (id == null) {
            return null;
        }
        return serverDefinitions.get(id.toLowerCase(Locale.ROOT));
    }

    public static AmmoBoxDefinition getServerOrFallback(@Nullable String id) {
        return getOrFallbackFrom(serverDefinitions, id);
    }

    public static AmmoBoxDefinition getClientOrFallback(@Nullable String id) {
        return getOrFallbackFrom(activeClientMap(), id);
    }

    public static AmmoBoxDefinition getOrFallback(@Nullable String id) {
        return getClientOrFallback(id);
    }

    private static AmmoBoxDefinition getOrFallbackFrom(Map<String, AmmoBoxDefinition> map, @Nullable String id) {
        if (id != null) {
            AmmoBoxDefinition found = map.get(id.toLowerCase(Locale.ROOT));
            if (found != null) {
                return found;
            }
        }
        AmmoBoxDefinition iron = map.get("iron");
        if (iron != null) {
            return iron;
        }
        if (!map.isEmpty()) {
            return map.values().iterator().next();
        }
        return AmmoBoxDefinition.FALLBACK;
    }

    public static String getDefaultId() {
        Map<String, AmmoBoxDefinition> map = activeClientMap();
        if (map.containsKey("iron")) {
            return "iron";
        }
        if (!map.isEmpty()) {
            return map.keySet().iterator().next();
        }
        return AmmoBoxDefinition.FALLBACK.id();
    }

    public static Collection<AmmoBoxDefinition> getAll() {
        return activeClientMap().values();
    }

    public static Collection<AmmoBoxDefinition> getAllServer() {
        return serverDefinitions.values();
    }

    public static Set<String> getIds() {
        return serverDefinitions.keySet();
    }

    private static boolean hasYamlFiles(Path dir) throws IOException {
        try (Stream<Path> stream = Files.list(dir)) {
            return stream.anyMatch(p -> Files.isRegularFile(p) && isYamlFile(p));
        }
    }

    private static boolean isYamlFile(Path path) {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        return name.endsWith(".yaml") || name.endsWith(".yml");
    }

    private static AmmoBoxDefinition parseDefinition(Path file, Map<?, ?> root) {
        String fileBaseName = stripExtension(file.getFileName().toString());
        String id = getString(root, "id", fileBaseName).trim().toLowerCase(Locale.ROOT);
        if (id.isEmpty()) {
            throw new IllegalArgumentException("id cannot be empty");
        }

        int sortOrder = getInt(root, "sort_order", 0);
        String defaultName = capitalize(id.replace('_', ' ')) + " Ammo Box";
        String displayName = getString(root, "display_name", defaultName);
        TextColor nameColor = parseTextColor(root.get("name_color"));
        float refillMagazines = Math.max(0.0F, getFloat(root, "refill_magazines", 1.0F));
        float cooldownSeconds = Math.max(0.0F, getFloat(root, "cooldown_seconds", 15.0F));
        int cooldownTicks = Math.round(cooldownSeconds * 20.0F);
        float requiredMeleeDamage = Math.max(0.0F, getFloat(root, "required_melee_damage", 5.0F));
        float buffDurationSeconds = Math.max(0.0F, getFloat(root, "buff_duration_seconds", 0.0F));
        List<String> commands = getStringList(root.get("commands"));
        List<String> extraTooltips = new ArrayList<>();
        extraTooltips.addAll(getStringList(root.get("extra_tooltip")));
        extraTooltips.addAll(getStringList(root.get("extra_tooltips")));

        int bodyTint = AmmoBoxDefinition.DEFAULT_BODY_TINT;
        int ringTint = AmmoBoxDefinition.DEFAULT_RING_TINT;
        ResourceLocation ringTexture = AmmoBoxDefinition.DEFAULT_RING_TEXTURE;
        boolean glint = false;

        Object visualsObj = root.get("visuals");
        if (visualsObj instanceof Map<?, ?> visuals) {
            bodyTint = parseColorInt(visuals.get("body_tint"), AmmoBoxDefinition.DEFAULT_BODY_TINT);
            ringTint = parseColorInt(visuals.get("ring_tint"), AmmoBoxDefinition.DEFAULT_RING_TINT);
            String texStr = getString(visuals, "ring_texture", "");
            if (!texStr.isBlank()) {
                ResourceLocation parsed = ResourceLocation.tryParse(texStr.trim());
                if (parsed == null) {
                    throw new IllegalArgumentException("Invalid ring_texture ResourceLocation: " + texStr);
                }
                ringTexture = parsed;
            }
            glint = getBoolean(visuals, "glint", false);
        }

        return new AmmoBoxDefinition(
                id,
                sortOrder,
                displayName,
                nameColor,
                refillMagazines,
                cooldownTicks,
                requiredMeleeDamage,
                buffDurationSeconds,
                commands,
                extraTooltips,
                bodyTint,
                ringTint,
                ringTexture,
                glint
        );
    }

    private static String stripExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot > 0 ? fileName.substring(0, dot) : fileName;
    }

    private static String capitalize(String s) {
        if (s.isEmpty()) return s;
        StringBuilder sb = new StringBuilder(s.length());
        boolean nextUpper = true;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isWhitespace(c)) {
                nextUpper = true;
                sb.append(c);
            } else if (nextUpper) {
                sb.append(Character.toUpperCase(c));
                nextUpper = false;
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static String getString(Map<?, ?> map, String key, String defaultValue) {
        Object val = map.get(key);
        return val != null ? val.toString() : defaultValue;
    }

    private static int getInt(Map<?, ?> map, String key, int defaultValue) {
        Object val = map.get(key);
        if (val instanceof Number n) {
            return n.intValue();
        }
        if (val instanceof String s && !s.isBlank()) {
            return Integer.parseInt(s.trim());
        }
        return defaultValue;
    }

    private static float getFloat(Map<?, ?> map, String key, float defaultValue) {
        Object val = map.get(key);
        if (val instanceof Number n) {
            return n.floatValue();
        }
        if (val instanceof String s && !s.isBlank()) {
            return Float.parseFloat(s.trim());
        }
        return defaultValue;
    }

    private static boolean getBoolean(Map<?, ?> map, String key, boolean defaultValue) {
        Object val = map.get(key);
        if (val instanceof Boolean b) {
            return b;
        }
        if (val instanceof String s && !s.isBlank()) {
            return Boolean.parseBoolean(s.trim());
        }
        return defaultValue;
    }

    private static List<String> getStringList(@Nullable Object raw) {
        if (raw == null) {
            return List.of();
        }
        if (raw instanceof String s) {
            return s.isBlank() ? List.of() : List.of(s);
        }
        if (raw instanceof List<?> list) {
            List<String> result = new ArrayList<>(list.size());
            for (Object entry : list) {
                if (entry != null) {
                    String s = entry.toString();
                    if (!s.isBlank()) {
                        result.add(s);
                    }
                }
            }
            return result;
        }
        return List.of();
    }

    @Nullable
    private static TextColor parseTextColor(@Nullable Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof Number n) {
            return TextColor.fromRgb(n.intValue() & 0xFFFFFF);
        }
        String s = raw.toString().trim();
        if (s.isEmpty() || s.equalsIgnoreCase("WHITE")) {
            return null;
        }
        ChatFormatting formatting = ChatFormatting.getByName(s.toLowerCase(Locale.ROOT));
        if (formatting != null && formatting.isColor()) {
            return TextColor.fromLegacyFormat(formatting);
        }
        TextColor parsed = TextColor.parseColor(s);
        if (parsed != null) {
            return parsed;
        }
        if (s.startsWith("0x") || s.startsWith("0X")) {
            return TextColor.fromRgb(Integer.parseInt(s.substring(2), 16) & 0xFFFFFF);
        }
        return null;
    }

    private static int parseColorInt(@Nullable Object raw, int defaultValue) {
        if (raw == null) {
            return defaultValue;
        }
        if (raw instanceof Number n) {
            return n.intValue() & 0xFFFFFF;
        }
        String s = raw.toString().trim();
        if (s.isEmpty()) {
            return defaultValue;
        }
        if (s.startsWith("#")) {
            return Integer.parseInt(s.substring(1), 16) & 0xFFFFFF;
        }
        if (s.startsWith("0x") || s.startsWith("0X")) {
            return Integer.parseInt(s.substring(2), 16) & 0xFFFFFF;
        }
        ChatFormatting formatting = ChatFormatting.getByName(s.toLowerCase(Locale.ROOT));
        if (formatting != null && formatting.getColor() != null) {
            return formatting.getColor() & 0xFFFFFF;
        }
        return Integer.parseInt(s, 16) & 0xFFFFFF;
    }
}
