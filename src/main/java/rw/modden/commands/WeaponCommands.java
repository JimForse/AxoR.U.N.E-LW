package rw.modden.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.CommandSource;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import rw.modden.Axorunelostworlds;
import rw.modden.combat.BattleWeapon;
import rw.modden.combat.PairedWeapons;

import java.util.ArrayList;
import java.util.List;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public class WeaponCommands {
    public static void initialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> weapon(dispatcher));
    }

    private static void weapon(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(literal("weapon")
            .requires(source -> source.hasPermissionLevel(4))
            .then(literal("add")
                .then(literal("paired")
                    .then(argument("weaponID", StringArgumentType.greedyString())
                        .suggests((context, builder) -> CommandSource.suggestMatching(Axorunelostworlds.permitted_equipment.stream()
                                .filter(id -> !PairedWeapons.isBuiltIn(id) && !PairedWeapons.custom().contains(id)), builder))
                            .executes(WeaponCommands::addPaired))))

            .then(literal("remove")
                .then(literal("paired")
                    .then(argument("weaponID", StringArgumentType.greedyString())
                        .suggests((context, builder) -> CommandSource.suggestMatching(PairedWeapons.custom(), builder))
                            .executes(WeaponCommands::removePaired))))

            .then(literal("list")
                .then(literal("paired")
                    .executes(WeaponCommands::listPaired)))

            .then(literal("reload")
                .then(literal("paired")
                    .executes(WeaponCommands::reloadPaired)))
        );
    }

    private static int addPaired(CommandContext<ServerCommandSource> ctx) {
        String id = StringArgumentType.getString(ctx, "weaponID").trim();
        if (PairedWeapons.isBroken()) {
            ctx.getSource().sendError(Text.literal("paired_weapon.json has an error, fix it and use /weapon reload paired"));
            return 0;
        }
        String error = BattleWeapon.checkId(id);
        if (error != null) {
            ctx.getSource().sendError(Text.literal(error));
            return 0;
        }
        if (PairedWeapons.isBuiltIn(id)) {
            ctx.getSource().sendError(Text.literal("Weapon " + id + " is already paired (built-in)"));
            return 0;
        }
        if (!PairedWeapons.add(id)) {
            ctx.getSource().sendError(Text.literal(PairedWeapons.custom().contains(id)?"Weapon " + id + " is already paired":"Cannot save paired weapons, see log"));
            return 0;
        }
        ctx.getSource().sendFeedback(() -> Text.literal("Weapon " + id + " is now paired"), true);
        return 1;
    }

    private static int removePaired(CommandContext<ServerCommandSource> ctx) {
        String id = StringArgumentType.getString(ctx, "weaponID").trim();
        if (PairedWeapons.isBuiltIn(id)) {
            ctx.getSource().sendError(Text.literal("Weapon " + id + " is built-in, can't be removed"));
            return 0;
        }
        if (PairedWeapons.isBroken()) {
            ctx.getSource().sendError(Text.literal("paired_weapon.json has an error, fix it and use /weapon reload paired"));
            return 0;
        }
        if (!PairedWeapons.custom().contains(id)) {
            ctx.getSource().sendError(Text.literal("Weapon " + id + " is not paired"));
            return 0;
        }
        if (!PairedWeapons.remove(id)) {
            ctx.getSource().sendError(Text.literal("Cannot save paired weapons, see log"));
            return 0;
        }
        ctx.getSource().sendFeedback(() -> Text.literal("Weapon " + id + " is no longer paired"), true);
        return 1;
    }

    private static int listPaired(CommandContext<ServerCommandSource> ctx) {
        List<String> lines = new ArrayList<>();
        for(String id: PairedWeapons.builtIn()) lines.add(id + " [built-in]");
        for(String id: PairedWeapons.custom()) lines.add(id + (BattleWeapon.itemExists(id)?" [custom]":" [custom, no such item]"));
        String list = lines.isEmpty()?"none":String.join("\n", lines);
        ctx.getSource().sendFeedback(() -> Text.literal("Paired weapons:\n" + list), false);
        return 1;
    }

    private static int reloadPaired(CommandContext<ServerCommandSource> ctx) {
        List<String> errors = PairedWeapons.reload();
        for(String error: errors) ctx.getSource().sendError(Text.literal(error));
        ctx.getSource().sendFeedback(() -> Text.literal("Loaded " + PairedWeapons.custom().size() + " custom paired weapon(s), " + errors.size() + " error(s)"), true);
        return errors.isEmpty()?1:0;
    }
}
