package rw.modden.components;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.item.ItemStack;
import rw.modden.combat.CombatState;
import rw.modden.combat.ReturnPoint;
import dev.onyxstudios.cca.api.v3.component.Component;

import java.util.List;

public interface BattleStateComponent extends Component {
    CombatState getState();
    void setState(CombatState state);
    float getPreBattleHealth();
    void setPreBattleHealth(float health);
    int getAssistPoints();
    void setAssistPoints(int points);
    int getSavedSlot();
    void setSavedSlot(int slot);
    ItemStack getSavedMainHand();
    void setSavedMainHand(ItemStack stack);
    ItemStack getSavedOffHand();
    void setSavedOffHand(ItemStack stack);
    ReturnPoint getReturnPoint();
    void setReturnPoint(ReturnPoint point);
    List<StatusEffect> getEventEffects();
    void setEventEffects(List<StatusEffect> effects);
}
