package fi.dy.masa.malilib.config;

/** Minimal re-implementation of a MaLiLib-style integer config value. */
public class ConfigInteger
{
    private final String name;
    private final String displayName;
    private final String category;
    private final String comment;
    private final int defaultValue;
    private final int minValue;
    private final int maxValue;
    private int value;

    public ConfigInteger(String name, String displayName, String category,
                         int defaultValue, int minValue, int maxValue, String comment)
    {
        this.name = name;
        this.displayName = displayName;
        this.category = category;
        this.comment = comment;
        this.defaultValue = defaultValue;
        this.minValue = minValue;
        this.maxValue = maxValue;
        this.value = defaultValue;
    }

    public String getName() { return this.name; }
    public String getDisplayName() { return this.displayName; }
    public String getCategory() { return this.category; }
    public String getComment() { return this.comment; }
    public int getDefaultIntegerValue() { return this.defaultValue; }
    public int getMinValue() { return this.minValue; }
    public int getMaxValue() { return this.maxValue; }
    public int getIntegerValue() { return this.value; }
    public void setIntegerValue(int value)
    {
        this.value = Math.max(this.minValue, Math.min(this.maxValue, value));
    }
    public String getKey() { return this.category + "." + this.name; }
}
