package dinkplugin.util.text;

import lombok.Getter;

import java.util.HashMap;
import java.util.Map;

/**
 * Context for variable storage and player info
 */
public class ExpansionContext {
    private static final String PLAYER_NAME_TAG = "str_name";

    private final Map<String, Integer> intVars = new HashMap<>();
    private final Map<String, Long> longVars = new HashMap<>();
    private final Map<String, Boolean> boolVars = new HashMap<>();
    private final Map<String, String> strVars = new HashMap<>();

    private @Getter final int pronoun;
    private final String playerName;

    public ExpansionContext(int pronoun, String playerName) {
        this.pronoun = pronoun;
        this.playerName = playerName != null ? playerName : "%USERNAME%";
    }

    public Integer getInt(String name) {
        return intVars.get(name);
    }

    public Long getLong(String name) {
        return longVars.get(name);
    }

    public Boolean getBool(String name) {
        return boolVars.get(name);
    }

    public String getStr(String name) {
        if (PLAYER_NAME_TAG.equals(name)) return playerName;
        return strVars.get(name);
    }

    public void setInt(String name, Integer value) {
        intVars.put(name, value);
    }

    public void setLong(String name, Long value) {
        longVars.put(name, value);
    }

    public void setBool(String name, Boolean value) {
        boolVars.put(name, value);
    }

    public void setStr(String name, String value) {
        strVars.put(name, value);
    }
}
