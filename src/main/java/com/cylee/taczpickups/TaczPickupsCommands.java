package com.cylee.taczpickups;

import com.cylee.taczpickups.config.AmmoBoxDefinition;
import com.cylee.taczpickups.config.AmmoBoxRegistry;
import com.cylee.taczpickups.item.AmmoBoxItem;
import com.cylee.taczpickups.network.TaczPickupsNetwork;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Collection;

@Mod.EventBusSubscriber(modid = TaczPickups.MODID)
public final class TaczPickupsCommands {
    private static final SuggestionProvider<CommandSourceStack> BOX_ID_SUGGESTIONS =
            (context, builder) -> SharedSuggestionProvider.suggest(AmmoBoxRegistry.getIds(), builder);

    private TaczPickupsCommands() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("taczpickups")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("reload")
                                .executes(ctx -> executeReload(ctx.getSource()))
                        )
                        .then(Commands.literal("give")
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .then(Commands.argument("box_id", StringArgumentType.word())
                                                .suggests(BOX_ID_SUGGESTIONS)
                                                .executes(ctx -> executeGive(
                                                        ctx.getSource(),
                                                        EntityArgument.getPlayers(ctx, "targets"),
                                                        StringArgumentType.getString(ctx, "box_id")
                                                ))
                                        )
                                )
                        )
        );
    }

    private static int executeReload(CommandSourceStack source) {
        AmmoBoxRegistry.ReloadResult result = AmmoBoxRegistry.reloadFromDisk();
        if (source.getServer() != null) {
            TaczPickupsNetwork.syncAmmoBoxesToAll();
        }
        if (result.failed() == 0) {
            source.sendSuccess(
                    () -> Component.literal("Reloaded " + result.loaded() + " ammo box definition(s).")
                            .withStyle(ChatFormatting.GREEN),
                    true
            );
        } else {
            source.sendSuccess(
                    () -> Component.literal("Reloaded " + result.loaded() + " ammo box definition(s) with "
                                    + result.failed() + " error(s):")
                            .withStyle(ChatFormatting.YELLOW),
                    true
            );
            for (String error : result.errors()) {
                source.sendFailure(Component.literal(" - " + error));
            }
        }
        return Command.SINGLE_SUCCESS;
    }

    private static int executeGive(CommandSourceStack source, Collection<ServerPlayer> targets, String boxId) {
        AmmoBoxDefinition def = AmmoBoxRegistry.get(boxId);
        if (def == null) {
            source.sendFailure(Component.literal("Unknown ammo box id: " + boxId));
            return 0;
        }
        for (ServerPlayer player : targets) {
            ItemStack stack = AmmoBoxItem.createStack(def.id());
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        }
        source.sendSuccess(
                () -> Component.literal("Gave " + def.displayName() + " (" + def.id() + ") to "
                        + targets.size() + " player(s)."),
                true
        );
        return targets.size();
    }
}
