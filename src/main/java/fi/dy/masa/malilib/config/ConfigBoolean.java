package fi.dy.masa.malilib.config;

/**
 * Minimal re-implementation of a MaLiLib-style boolean config value.
 * Written from scratch for Minecraft Forge 1.8.9 (no Mixin, no ASM).
 */
public class ConfigBoolean
{
    private final String name;
    private final String displayName;
    private final String category;
    private final String comment;
    private final boolean defaultValue;
    private boolean value;

    public ConfigBoolean(String name, String displayName, String category, boolean defaultValue, String comment)
    {
        this.name = name;
        this.displayName = displayName;
        this.category = category;
        this.defaultValue = defaultValue;
        this.comment = comment;
        this.value = defaultValue;
    }

    public String getName() { return this.name; }
    public String getDisplayName() { return this.displayName; }
    public String getCategory() { return this.category; }
    public String getComment() { return this.comment; }
    public boolean getDefaultBooleanValue() { return this.defaultValue; }
    public boolean getBooleanValue() { return this.value; }
    public void setBooleanValue(boolean value) { this.value = value; }
    public void toggle() { this.value = !this.value; }
    public String getKey() { return this.category + "." + this.name; }
}
