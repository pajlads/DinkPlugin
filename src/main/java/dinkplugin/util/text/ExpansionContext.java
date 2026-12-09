package dinkplugin.util.text;

import lombok.Getter;

import java.util.HashMap;
import java.util.Map;

/**
 * Context for variable storage and player info. The variable maps are created lazily on
 * first assignment: most messages define no variables, so eager maps would only allocate.
 */
public class ExpansionContext {
    private static final String PLAYER_NAME_TAG = "str_name";

    private Map<String, Integer> intVars;
    private Map<String, Long> longVars;
    private Map<String, Boolean> boolVars;
    private Map<String, String> strVars;

    private @Getter final int pronoun;
    private final String playerName;

    public ExpansionContext(int pronoun, String playerName) {
        this.pronoun = pronoun;
        this.playerName = playerName != null ? playerName : "%USERNAME%";
    }

    public Integer getInt(String name) {
        return intVars == null ? null : intVars.get(name);
    }

    public Long getLong(String name) {
        return longVars == null ? null : longVars.get(name);
    }

    public Boolean getBool(String name) {
        return boolVars == null ? null : boolVars.get(name);
    }

    public String getStr(String name) {
        // A set variable wins; only "str_name" falls back to the player name.
        var stored = strVars == null ? null : strVars.get(name);
        if (stored == null && PLAYER_NAME_TAG.equals(name)) return this.playerName;
        return stored;
    }

    public void setInt(String name, Integer value) {
        if (intVars == null) intVars = new HashMap<>();
        intVars.put(name, value);
    }

    public void setLong(String name, Long value) {
        if (longVars == null) longVars = new HashMap<>();
        longVars.put(name, value);
    }

    public void setBool(String name, Boolean value) {
        if (boolVars == null) boolVars = new HashMap<>();
        boolVars.put(name, value);
    }

    public void setStr(String name, String value) {
        if (strVars == null) strVars = new HashMap<>();
        strVars.put(name, value);
    }
}
