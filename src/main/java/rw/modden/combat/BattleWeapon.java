package rw.modden.combat;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.entity.passive.AllayEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import rw.modden.Axorunelostworlds;
import rw.modden.characters.Character;
import rw.modden.components.BattleStateComponent;
import rw.modden.components.ModComponents;
import rw.modden.items.ABEquip;

import java.util.List;

import static rw.modden.Axorunelostworlds.LOGGER;

public final class BattleWeapon {
    public static final TagKey<Item> PAIRED = TagKey.of(RegistryKeys.ITEM, new Identifier(Axorunelostworlds.MOD_ID, "paired_weapon"));

    private static final String MARK = "ArlwBattleWeapon";

    private BattleWeapon() {}

    public static void initialize() {
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            boolean takesItems = entity instanceof ItemFrameEntity || entity instanceof ArmorStandEntity || entity instanceof AllayEntity;
            if (!takesItems || !(player instanceof ServerPlayerEntity serverPlayer) || !inBattle(serverPlayer)) return ActionResult.PASS;
            serverPlayer.currentScreenHandler.syncState();
            return ActionResult.FAIL;
        });
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> !(player instanceof ServerPlayerEntity serverPlayer) || !inBattle(serverPlayer));
    }

    public static boolean inBattle(ServerPlayerEntity player) { return ModComponents.BATTLE_STATE.get(player).getState() != CombatState.NONE; }
    public static boolean itemExists(String id) {
        Identifier identifier = Identifier.tryParse(id);
        return identifier != null && Registries.ITEM.containsId(identifier);
    }
    public static String checkId(String id) {
        if (!Axorunelostworlds.permitted_equipment.contains(id)) return "Weapon " + id + " is not permitted";
        return itemExists(id)?null:"No such item: " + id;
    }
    private static boolean isBattleWeapon(ItemStack stack) { return stack.hasNbt() && stack.getNbt().getBoolean(MARK); }

    public static void equip(ServerPlayerEntity player, Character character) {
        BattleStateComponent state = ModComponents.BATTLE_STATE.get(player);
        boolean first = state.getSavedSlot()<0;
        if (first) {
            if (player.currentScreenHandler != player.playerScreenHandler) player.closeHandledScreen();
            state.setSavedSlot(player.getInventory().selectedSlot);
            state.setSavedMainHand(player.getMainHandStack().copy());
            state.setSavedOffHand(player.getOffHandStack().copy());
        }
        List<ItemStack> extra = first?List.of():List.of(player.getMainHandStack(), player.getOffHandStack());
        ItemStack weapon = create(character);
        player.setStackInHand(Hand.MAIN_HAND, weapon);
        player.setStackInHand(Hand.OFF_HAND, PairedWeapons.isPaired(weapon)?weapon.copy():ItemStack.EMPTY);
        giveBack(player, extra);
    }

    public static void unequip(ServerPlayerEntity player) {
        BattleStateComponent state = ModComponents.BATTLE_STATE.get(player);
        if (state.getSavedSlot()<0) return;
        PlayerInventory inventory = player.getInventory();
        for(int i = 0; i<inventory.size(); i++)
            if (isBattleWeapon(inventory.getStack(i))) inventory.setStack(i, ItemStack.EMPTY);
        List<ItemStack> extra = List.of(inventory.getStack(state.getSavedSlot()), inventory.getStack(PlayerInventory.OFF_HAND_SLOT));
        inventory.setStack(state.getSavedSlot(), state.getSavedMainHand());
        inventory.setStack(PlayerInventory.OFF_HAND_SLOT, state.getSavedOffHand());
        state.setSavedSlot(-1);
        state.setSavedMainHand(ItemStack.EMPTY);
        state.setSavedOffHand(ItemStack.EMPTY);
        giveBack(player, extra);
    }

    private static void giveBack(ServerPlayerEntity player, List<ItemStack> stacks) {
        for(ItemStack stack: stacks) {
            if (stack.isEmpty() || isBattleWeapon(stack)) continue;
            LOGGER.info("[ARLW-WEAPON] {}: {} was in the weapon slot, returned", player.getName().getString(), stack);
            player.getInventory().offerOrDrop(stack);
        }
    }

    private static ItemStack create(Character character) {
        ABEquip equip = character == null?null:character.getWeapon();
        Identifier id = equip == null?null:Identifier.tryParse(equip.getItemID());
        Item item = id == null?Items.AIR:Registries.ITEM.get(id);
        if (item == Items.AIR) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(item);
        stack.getOrCreateNbt().putBoolean("Unbreakable", true);
        stack.getOrCreateNbt().putBoolean(MARK, true);
        return stack;
    }
}
