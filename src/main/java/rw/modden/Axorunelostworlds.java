package rw.modden;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.api.ModInitializer;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import rw.modden.characters.CharacterInitializer;
import rw.modden.characters.CharacterTemplates;
import rw.modden.commands.BattleCommands;
import rw.modden.commands.CharacterCommands;
import rw.modden.combat.BattleWeapon;
import rw.modden.combat.PairedWeapons;
import rw.modden.commands.NpcCommands;
import rw.modden.commands.WeaponCommands;
import rw.modden.npc.ModEntities;
import rw.modden.npc.dialogue.DialogueManager;
import rw.modden.network.ServerNetwork;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class Axorunelostworlds implements ModInitializer {
	private static final Path configDir = FabricLoader.getInstance().getConfigDir();
	private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();
 	private static final Map<String, UUID> uuid = new HashMap<>();
	public static final String MOD_ID = "axorunelostworlds";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	public static ArrayList<String> permitted_equipment = new ArrayList<>();

	public static String getUniqueItemID() {
		return UUID.randomUUID().toString();
	}

	@Override
	public void onInitialize() {
		LOGGER.info("Server on initialized");
        try {
			readFromEquipmentsJson();
            Files.createDirectories(configDir.resolve("arlwEvents"));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

		CharacterTemplates.initialize();
		new CharacterInitializer().getOrCreate();
		ModEntities.initialize();
		CharacterCommands.initialize();
		NpcCommands.initialize();
		DialogueManager.initialize();
        BattleCommands.initialize();
		PairedWeapons.initialize();
		BattleWeapon.initialize();
		WeaponCommands.initialize();
		ServerNetwork.registerGlobalRecevier();
	}

	@SuppressWarnings("unchecked")
	private static void readFromEquipmentsJson() {
		ArrayList<String> list = new ArrayList<>();
		File fileW = configDir.resolve("arlw/equipments.json").toFile();
		if (fileW.exists()) {
			try (FileReader reader = new FileReader(fileW)) {
				list = gson.fromJson(reader, ArrayList.class);
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
		else
			LOGGER.error("This file doesn`t exist: {}", fileW.getAbsolutePath());
		permitted_equipment = list;
	}
}