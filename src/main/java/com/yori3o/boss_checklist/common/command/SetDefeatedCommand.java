package com.yori3o.boss_checklist.common.command;


import com.yori3o.boss_checklist.common.network.ServerSender;
import com.yori3o.boss_checklist.common.server.ServerStorage;
import com.yori3o.boss_checklist.common.server.data.ServerBossIdsLoader;
import com.yori3o.boss_checklist.impl.PlatformCommandRegistry;

//? if >=26.1 {
import net.minecraft.commands.arguments.IdentifierArgument;
//? } elif <26.1 {
//import net.minecraft.commands.arguments.ResourceLocationArgument;
//?}
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import java.util.Set;
//? if >=26.1 {
import net.minecraft.server.permissions.Permissions;
//? } elif <26.1 {
//?}

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import java.util.concurrent.CompletableFuture;



public final class SetDefeatedCommand {

    public static void register() {
        PlatformCommandRegistry.registerCommand((dispatcher) -> registerCommands(dispatcher));
    }

    private static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
            Commands.literal("boss_checklist")
//? if >=26.4 {
/*                .requires(Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(Permissions.COMMANDS_ADMIN)))
*///? } elif >=26.1 {
                .requires(src -> src.permissions().hasPermission(Permissions.COMMANDS_ADMIN))
//? } elif <26.1 {
//                .requires(src -> src.hasPermission(2))
//?}
                .then(Commands.literal("set_defeated")
//? if >=26.1 {
                    .then(Commands.argument("boss_id", IdentifierArgument.id())
//? } elif <26.1 {
//                    .then(Commands.argument("boss_id", ResourceLocationArgument.id())
//?}
                        //? if >=26.4 {
                        /*.suggests(net.minecraft.commands.suggestions.SuggestionProviders.serverOnly(
                            (server, context, builder) -> suggestBossIds(builder)))
                        *///? } else {
                        .suggests((context, builder) -> suggestBossIds(builder))
                        //? }
                        .then(Commands.argument("defeated", BoolArgumentType.bool())
                            .executes(SetDefeatedCommand::executeSetDefeated)
                        )
                    )
                )
        );
    }

    private static CompletableFuture<Suggestions> suggestBossIds(SuggestionsBuilder builder) {
        for (String id : ServerBossIdsLoader.LOADED_BOSSES) {
            if (ServerBossIdsLoader.isBoss(id)) builder.suggest(id);
        }
        return builder.buildFuture();
    }

    private static int executeSetDefeated(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
//? if >=26.1 {
        String bossId = IdentifierArgument.getId(ctx, "boss_id").toString();
//? } elif <26.1 {
//        String bossId = ResourceLocationArgument.getId(ctx, "boss_id").toString();
//?}
        boolean defeated = BoolArgumentType.getBool(ctx, "defeated");
        CommandSourceStack source = ctx.getSource();

        if (!ServerBossIdsLoader.isBoss(bossId)) {
            throw new com.mojang.brigadier.exceptions.SimpleCommandExceptionType(
                Component.literal(Component.translatable("command.boss_checklist.invalid_boss_id").getString() + bossId)
            ).create();
        }

        ServerSender.sendDefeatedBossDataToAllPlayers(source.getLevel(), bossId, "", defeated, "", "", "#####", "#####", Set.of());

        ServerStorage.markBoss(bossId, "", null, defeated);

        source.sendSuccess(() ->
            Component.translatable("command.boss_checklist.boss_marked_successfully_" + (defeated ? "true" : "false"), bossId),
            true
        );

        return 1;
    }
}