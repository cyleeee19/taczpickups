package com.cylee.taczpickups.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public final class DefaultAmmoBoxConfigs {
    private static final String COPPER_YAML = """
            id: copper
            sort_order: 10
            display_name: "Copper Ammo Box"
            name_color: "#D87F56"
            refill_magazines: 1.25
            cooldown_seconds: 20
            required_melee_damage: 6.0
            # Commands run as the player (permission level 2, silently) when used.
            # Supports @s, {player}, {duration}, {duration:N}, {effect:N}, {duration_int}, {duration_int:N}, {effect_int:N}.
            commands:
              - "cattributes mag @s next_reload cattributes:reload_speed_multiplier add_value {effect:0.5}"
            extra_tooltip: "Increases reload speed of next reload by +{effect:50}%."
            visuals:
              body_tint: "#727D6B"
              ring_tint: "#FFFFFF"
              ring_texture: "minecraft:block/copper_block"
              glint: false
            """;

    private static final String IRON_YAML = """
            id: iron
            sort_order: 20
            display_name: "Iron Ammo Box"
            name_color: "WHITE"
            refill_magazines: 1.25
            cooldown_seconds: 20
            required_melee_damage: 6.0
            buff_duration_seconds: 10
            commands:
              - "cattributes timed @s minecraft:generic.movement_speed add_multiplied_base {effect:0.3} {duration} amethyst_ammo_box"
            extra_tooltip: "Increases movement speed by +{effect:30}% for {duration}s."

            visuals:
              body_tint: "#727D6B"
              ring_tint: "#FFFFFF"
              ring_texture: "tacz:item/ammo_box/upgrade_ring_iron"
              glint: false
            """;

    private static final String GOLD_YAML = """
            id: gold
            sort_order: 30
            display_name: "Gold Ammo Box"
            name_color: "YELLOW"
            refill_magazines: 1.5
            cooldown_seconds: 20
            required_melee_damage: 9.0
            commands:
              - 'summon minecraft:item ~ ~ ~ {Item:{id:"taczpickups:ammo_pickup",Count:1b}}'
            extra_tooltip: "Drops an ammo pickup at your feet."
            visuals:
              body_tint: "#727D6B"
              ring_tint: "#FFFFFF"
              ring_texture: "tacz:item/ammo_box/upgrade_ring_gold"
              glint: false
            """;

    private static final String AMETHYST_YAML = """
            id: amethyst
            sort_order: 40
            display_name: "Amethyst Ammo Box"
            name_color: "LIGHT_PURPLE"
            refill_magazines: 1.5
            cooldown_seconds: 20
            required_melee_damage: 9.0
            buff_duration_seconds: 10
            commands:
              - "cattributes jump_crits @s true {duration} iron_ammo_box"
            extra_tooltip: "Multiplies melee damage by x1.5 while falling for {duration}s."
            visuals:
              body_tint: "#727D6B"
              ring_tint: "#FFFFFF"
              ring_texture: "minecraft:block/amethyst_block"
              glint: false
            """;

    private static final String DIAMOND_YAML = """
            id: diamond
            sort_order: 50
            display_name: "Diamond Ammo Box"
            name_color: "AQUA"
            refill_magazines: 2.0
            cooldown_seconds: 20
            required_melee_damage: 14.0
            buff_duration_seconds: 6
            commands:
              - "cattributes cleanse @s"
              - "cattributes timed @s cattributes:direct_hps add_value {effect:2} {duration} diamond_ammo_box"
            extra_tooltip: "Cleanses all negative effects and restores {effect:2} HP/s for {duration}s."
            visuals:
              body_tint: "#727D6B"
              ring_tint: "#FFFFFF"
              ring_texture: "tacz:item/ammo_box/upgrade_ring_diamond"
              glint: false
            """;

    private static final String NETHERITE_YAML = """
            id: netherite
            sort_order: 60
            display_name: "Netherite Ammo Box"
            name_color: "#8E7A8E"
            refill_magazines: 2.5
            cooldown_seconds: 20
            required_melee_damage: 18.0
            commands:
              - "cattributes queue @s universal cattributes:lifesteal add_value {effect:0.5}"
              - "cattributes queue @s universal cattributes:lifesteal_cap set 30"
            extra_tooltip: "Increases life steal by +{effect:50}% (capped at 30 HP/s) for the next hit."
            visuals:
              body_tint: "#3B373B"
              ring_tint: "#FFFFFF"
              ring_texture: "minecraft:block/netherite_block"
              glint: false
            """;

    private static final Map<String, String> DEFAULTS;

    static {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("copper.yaml", COPPER_YAML);
        map.put("iron.yaml", IRON_YAML);
        map.put("gold.yaml", GOLD_YAML);
        map.put("amethyst.yaml", AMETHYST_YAML);
        map.put("diamond.yaml", DIAMOND_YAML);
        map.put("netherite.yaml", NETHERITE_YAML);
        DEFAULTS = Map.copyOf(map);
    }

    private DefaultAmmoBoxConfigs() {}

    public static void writeDefaults(Path dir) throws IOException {
        for (Map.Entry<String, String> entry : DEFAULTS.entrySet()) {
            Files.writeString(dir.resolve(entry.getKey()), entry.getValue(), StandardCharsets.UTF_8);
        }
    }
}
