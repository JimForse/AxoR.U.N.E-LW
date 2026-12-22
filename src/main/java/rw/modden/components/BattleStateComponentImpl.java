package rw.modden.components;

import dev.onyxstudios.cca.api.v3.component.Component;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import rw.modden.combat.CombatState;
import rw.modden.combat.ReturnPoint;

import java.util.ArrayList;
import java.util.List;

public class BattleStateComponentImpl implements BattleStateComponent {
    private CombatState state = CombatState.NONE;
    private final PlayerEntity player;
    private float preBattleHealth = -1.0F;
    private int assistPoints = 0, savedSlot = -1;
    private ItemStack savedMainHand = ItemStack.EMPTY, savedOffHand = ItemStack.EMPTY;
    private ReturnPoint returnPoint;
    private List<StatusEffect> eventEffects = List.of();

    public BattleStateComponentImpl(PlayerEntity player) {
        this.player = player;
    }

    @Override
    public CombatState getState() {
        return state;
    }
    @Override
    public void setState(CombatState state) {
        this.state = state;
    }
    @Override
    public float getPreBattleHealth() {
        return preBattleHealth;
    }
    @Override
    public void setPreBattleHealth(float health) {
        this.preBattleHealth = health;
    }
    @Override public int getAssistPoints() { return assistPoints; }
    @Override public void setAssistPoints(int points) { this.assistPoints = Math.max(0, points); }
    @Override public int getSavedSlot() { return savedSlot; }
    @Override public void setSavedSlot(int slot) { this.savedSlot = slot; }
    @Override public ItemStack getSavedMainHand() { return savedMainHand; }
    @Override public void setSavedMainHand(ItemStack stack) { this.savedMainHand = stack; }
    @Override public ItemStack getSavedOffHand() { return savedOffHand; }
    @Override public void setSavedOffHand(ItemStack stack) { this.savedOffHand = stack; }
    @Override public ReturnPoint getReturnPoint() { return returnPoint; }
    @Override public void setReturnPoint(ReturnPoint point) { returnPoint = point; }
    @Override public List<StatusEffect> getEventEffects() { return eventEffects; }
    @Override public void setEventEffects(List<StatusEffect> effects) { eventEffects = effects; }

    @Override
    public void readFromNbt(NbtCompound nbt) {
        setState(CombatState.valueOf(nbt.getString("battle_state")));
        preBattleHealth = nbt.contains("pre_battle_health") ? nbt.getFloat("pre_battle_health"):-1.0F;
        assistPoints = nbt.getInt("assist_points");
        savedSlot = nbt.contains("saved_slot")?nbt.getInt("saved_slot"):-1;
        savedMainHand = ItemStack.fromNbt(nbt.getCompound("saved_main_hand"));
        savedOffHand = ItemStack.fromNbt(nbt.getCompound("saved_off_hand"));
        returnPoint = nbt.contains("return_point")?ReturnPoint.fromNbt(nbt.getCompound("return_point")):null;
        eventEffects = new ArrayList<>();
        for(NbtElement id: nbt.getList("event_effects", NbtElement.STRING_TYPE)) {
            StatusEffect effect = Registries.STATUS_EFFECT.get(Identifier.tryParse(id.asString()));
            if (effect != null) eventEffects.add(effect);
        }
    }
    @Override
    public void writeToNbt(NbtCompound nbt) {
        nbt.putString("battle_state", state.name());
        nbt.putFloat("pre_battle_health", preBattleHealth);
        nbt.putInt("assist_points", assistPoints);
        nbt.putInt("saved_slot", savedSlot);
        nbt.put("saved_main_hand", savedMainHand.writeNbt(new NbtCompound()));
        nbt.put("saved_off_hand", savedOffHand.writeNbt(new NbtCompound()));
        if (returnPoint != null) nbt.put("return_point", returnPoint.toNbt());
        NbtList effects = new NbtList();
        for(StatusEffect effect: eventEffects) effects.add(NbtString.of(Registries.STATUS_EFFECT.getId(effect).toString()));
        nbt.put("event_effects", effects);
    }
}
