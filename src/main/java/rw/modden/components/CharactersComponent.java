package rw.modden.components;

import dev.onyxstudios.cca.api.v3.component.Component;
import net.minecraft.server.network.ServerPlayerEntity;
import rw.modden.characters.Character;
import rw.modden.characters.CharacterName;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public interface CharactersComponent extends Component {
    Character getCharacter(CharacterName name);
    void setCurrentCharacter(CharacterName name);
    CharacterName getCurrentCharacter();
    CharacterName getEventCharacter();
    void setEventCharacter(CharacterName name);

    int switcher();
    int switcher(int value);
    int switcher(ServerPlayerEntity player);
    int switcher(ServerPlayerEntity player, int value);

    boolean addCharacter(CharacterName character);
    void refreshLocks();
    Map<CharacterName, Character> getCharacters();
    String getCurrentGroupName();
    ArrayList<CharacterName> getCurrentGroup();
    void removeCharacterFromGroup(CharacterName name, String groupName);
    void removeCharacterFromGroup(CharacterName name);
    void removeGroupFromCharacterGroups(String groupName);
    void removeGroup(String groupName);
    void setCurrentGroupName(String name);
    void setCurrentGroup(ArrayList<CharacterName> group);
    boolean addTemporary(CharacterName name);
    boolean isTemporary(CharacterName name);
    void removeTemporaryExcept(List<CharacterName> keep);
    boolean hasCharacter(CharacterName name);
    void removeCharacter(CharacterName name);
    Map<String, ArrayList<CharacterName>> getAllCharactersGroups();
    ArrayList<CharacterName> getCharactersGroup(String groupName);
    int addCharacterToGroup(String groupName, CharacterName characterName);
    ArrayList<String> getGroupsList();
    void addGroupToCharacterGroups(String groupName);
    void addGroupToCharacterGroups(String groupName, ArrayList<CharacterName> group);
    void addGroupToGroupsList(String groupName);
    boolean hasListGroup(String groupName);
    void removeGroupFromGroupsList(String groupName);
}
