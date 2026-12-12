package com.cylee.taczpickups.config;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.List;

public record AmmoBoxDefinition(
        String id,
        int sortOrder,
        String displayName,
        @Nullable TextColor nameColor,
        float refillMagazines,
        int cooldownTicks,
        float requiredMeleeDamage,
        float buffDurationSeconds,
        List<String> commands,
        List<String> extraTooltips,
        int bodyTint,
        int ringTint,
        ResourceLocation ringTexture,
        boolean glint
) {
    public static final int DEFAULT_BODY_TINT = 0x727D6B;
    public static final int DEFAULT_RING_TINT = 0xFFFFFF;
    public static final ResourceLocation DEFAULT_RING_TEXTURE =
            ResourceLocation.tryParse("tacz:item/ammo_box/upgrade_ring_iron");

    public static final AmmoBoxDefinition FALLBACK = new AmmoBoxDefinition(
            "iron",
            0,
            "Ammo Box",
            null,
            1.25F,
            20 * 20,
            6.0F,
            0.0F,
            List.of(),
            List.of(),
            DEFAULT_BODY_TINT,
            DEFAULT_RING_TINT,
            DEFAULT_RING_TEXTURE,
            false
    );

    public AmmoBoxDefinition {
        commands = commands == null ? List.of() : List.copyOf(commands);
        extraTooltips = extraTooltips == null ? List.of() : List.copyOf(extraTooltips);
        ringTexture = ringTexture == null ? DEFAULT_RING_TEXTURE : ringTexture;
    }

    public void writeToNetwork(FriendlyByteBuf buf) {
        buf.writeUtf(id);
        buf.writeVarInt(sortOrder);
        buf.writeUtf(displayName);
        buf.writeBoolean(nameColor != null);
        if (nameColor != null) {
            buf.writeInt(nameColor.getValue());
        }
        buf.writeFloat(refillMagazines);
        buf.writeVarInt(cooldownTicks);
        buf.writeFloat(requiredMeleeDamage);
        buf.writeFloat(buffDurationSeconds);
        buf.writeCollection(extraTooltips, FriendlyByteBuf::writeUtf);
        buf.writeInt(bodyTint);
        buf.writeInt(ringTint);
        buf.writeResourceLocation(ringTexture);
        buf.writeBoolean(glint);
    }

    public static AmmoBoxDefinition readFromNetwork(FriendlyByteBuf buf) {
        String id = buf.readUtf();
        int sortOrder = buf.readVarInt();
        String displayName = buf.readUtf();
        TextColor nameColor = buf.readBoolean() ? TextColor.fromRgb(buf.readInt()) : null;
        float refillMagazines = buf.readFloat();
        int cooldownTicks = buf.readVarInt();
        float requiredMeleeDamage = buf.readFloat();
        float buffDurationSeconds = buf.readFloat();
        List<String> extraTooltips = buf.readList(FriendlyByteBuf::readUtf);
        int bodyTint = buf.readInt();
        int ringTint = buf.readInt();
        ResourceLocation ringTexture = buf.readResourceLocation();
        boolean glint = buf.readBoolean();
        return new AmmoBoxDefinition(
                id,
                sortOrder,
                displayName,
                nameColor,
                refillMagazines,
                cooldownTicks,
                requiredMeleeDamage,
                buffDurationSeconds,
                Collections.emptyList(),
                extraTooltips,
                bodyTint,
                ringTint,
                ringTexture,
                glint
        );
    }
}
