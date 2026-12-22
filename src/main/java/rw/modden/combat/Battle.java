package rw.modden.combat;

import io.netty.buffer.Unpooled;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import rw.modden.characters.Character;
import rw.modden.characters.CharacterInitializer;
import rw.modden.characters.CharacterName;
import rw.modden.characters.CharacterTemplates;
import rw.modden.characters.RealizingCharacters;
import rw.modden.components.BattleStateComponent;
import rw.modden.components.CharactersComponent;
import rw.modden.components.ModComponents;
import rw.modden.network.ServerNetwork;

import java.util.ArrayList;
import java.util.List;

import static rw.modden.Axorunelostworlds.LOGGER;

public class Battle {
    private boolean battle;
    private static final int EVENT_EFFECT_TICKS = 48000;
    ServerPlayerEntity player;

    public Battle(ServerPlayerEntity player) {
        this.player = player;
    }

    /** null — можно начинать бой, иначе причина отказа. */
    public static String startError(ServerPlayerEntity player, List<CharacterName> group) {
        CharactersComponent component = ModComponents.CHARACTERS.get(player);
        if (group == null) return "Player hasn`t this group";
        if (group.isEmpty()) return "Group is empty";
        if (ModComponents.BATTLE_STATE.get(player).getState() == CombatState.EVENT) return "Player is in event battle, use /battle stop";
        for(CharacterName name: group) {
            Character character = component.getCharacter(name);
            if (character == null) return "Player hasn`t character " + name;
            if (character.isLocked()) return "Character " + name + " is locked (" + CharacterTemplates.lockReason(name) + ")";
            if (character.getWeapon() == null) return "Character " + name + " hasn`t weapon";
            if (!BattleWeapon.itemExists(character.getWeapon().getItemID())) return "Character " + name + ": no such item " + character.getWeapon().getItemID();
        }
        return null;
    }

    public String standartBattle(List<CharacterName> group) {
        String error = startError(player, group);
        if (error != null) return error;
        start(CombatState.STANDART, group);
        return null;
    }

    /** Тестовый бой одним персонажем. Если его нет у игрока, выдаётся на время боя. */
    public String testBattle(CharacterName name) {
        CharactersComponent component = ModComponents.CHARACTERS.get(player);
        boolean given = !component.hasCharacter(name);
        if (given && !component.addTemporary(name)) return name + ": " + CharacterTemplates.lockReason(name);
        String error = standartBattle(List.of(name));
        if (error != null && given) component.removeCharacter(name);
        return error;
    }

    public String eventBattle(String fileName) {
        CharacterName own = new CharacterInitializer().characterFor(player);
        if (own == null) return "Player has no event character";
        if (getState() != CombatState.NONE) return "Player is already in battle, use /battle stop";
        String error = startError(player, List.of(own));
        if (error != null) return error;

        List<StatusEffect> effects;
        ServerWorld world;
        Vec3d position;
        boolean returnBack;
        try {
            EventFile event = EventFile.load(fileName);
            effects = event.effects();
            world = event.findWorld(player.getServer());
            position = event.findPosition(world);
            returnBack = event.returnBack();
        } catch (EventFile.EventException e) {
            return e.getMessage();
        }

        BattleStateComponent battleState = ModComponents.BATTLE_STATE.get(player);
        if (returnBack) battleState.setReturnPoint(new ReturnPoint(player.getWorld().getRegistryKey().getValue(), player.getPos(), player.getYaw(), player.getPitch()));
        battleState.setEventEffects(effects);
        start(CombatState.EVENT, List.of(own));
        for(StatusEffect effect: effects) player.addStatusEffect(new StatusEffectInstance(effect, EVENT_EFFECT_TICKS, 0, false, false, false), player);
        player.teleport(world, position.x, position.y, position.z, player.getYaw(), player.getPitch());
        LOGGER.info("[ARLW-BATTLE] {}: event {} started at {} {}", player.getName().getString(), fileName, world.getRegistryKey().getValue(), position);
        return null;
    }

    private void start(CombatState state, List<CharacterName> group) {
        BattleStateComponent battleState = ModComponents.BATTLE_STATE.get(player);
        CharactersComponent component = ModComponents.CHARACTERS.get(player);
        battleState.setState(state);
        battle = true;
        if (battleState.getPreBattleHealth() < 0.0F) battleState.setPreBattleHealth(player.getHealth());
        battleState.setAssistPoints(state == CombatState.STANDART?CombatConstants.ASSIST_POINTS_MAX:0);
        component.setCurrentGroup(new ArrayList<>(group));
        for(CharacterName name: group) {
            Character character = component.getCharacter(name);
            character.setActivatedThisBattle(false);
            character.setDead(false);
            character.setEnergy(0);
            character.setEssence(0);
        }
        new RealizingCharacters().realizingCharacterForPlayer(group.get(0), player);
        component.removeTemporaryExcept(group);
        serverSend();
    }

    public void stopBattle() {
        LOGGER.info("Battle mode is stoped");
        battle = false;
        BattleWeapon.unequip(player);

        float healthBefore = player.getHealth();
        BattleStateComponent battleState = ModComponents.BATTLE_STATE.get(player);
        float savedHealth = battleState.getPreBattleHealth();

        new RealizingCharacters().standartAttributesForPlayer(player);

        float restore = savedHealth > 0.0F ? savedHealth : healthBefore;
        player.setHealth(Math.max(1.0F, Math.min(restore, player.getMaxHealth())));
        battleState.setPreBattleHealth(-1.0F);
        battleState.setAssistPoints(0);

        for(StatusEffect effect: battleState.getEventEffects()) player.removeStatusEffect(effect);
        battleState.setEventEffects(List.of());
        ModComponents.CHARACTERS.get(player).removeTemporaryExcept(List.of());
        ReturnPoint point = battleState.getReturnPoint();
        battleState.setReturnPoint(null);

        ModComponents.BATTLE_STATE.get(player).setState(CombatState.NONE);
        if (player.networkHandler!=null) {
            serverSend();
            if (point != null) point.teleport(player);
        }
    }

    public void combatStateToBattle() {
        CombatState state = getState();
        battle = state == CombatState.STANDART || state == CombatState.EVENT;
    }

    private CombatState getState() {
        return ModComponents.BATTLE_STATE.get(player).getState();
    }

    public boolean getBattle() {
        return battle;
    }

    private void serverSend() {
        PacketByteBuf buf1 = new PacketByteBuf(Unpooled.buffer());
        buf1.writeBoolean(battle);
        ServerNetwork.send(player, ServerNetwork.BATTLE_PACKET_ID, buf1);

        PacketByteBuf buf2 = new PacketByteBuf(Unpooled.buffer());
        buf2.writeString(getState().name());
        ServerNetwork.send(player, ServerNetwork.BATTLE_STATE_PACKET_ID, buf2);
    }
}
