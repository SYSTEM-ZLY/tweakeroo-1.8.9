package fi.dy.masa.malilib.config;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import fi.dy.masa.malilib.hotkeys.KeybindManager;

/**
 * Lightweight stand-in for MaLiLib's config registry + JSON persistence.
 * Uses a plain .cfg properties file so the rewrite has zero dependencies.
 */
public final class ConfigManager
{
    private static final List<ConfigBoolean> BOOLEANS = new ArrayList<ConfigBoolean>();
    private static final List<ConfigInteger> INTEGERS = new ArrayList<ConfigInteger>();
    private static final Map<String, String> HOTKEYS = new HashMap<String, String>();
    private static boolean hotkeysLoaded = false;
    private static File configFile;

    private ConfigManager() {}

    public static void register(ConfigBoolean value) { BOOLEANS.add(value); }
    public static void register(ConfigInteger value) { INTEGERS.add(value); }
    public static List<ConfigBoolean> getBooleans() { return BOOLEANS; }
    public static List<ConfigInteger> getIntegers() { return INTEGERS; }

    public static void setFile(File file)
    {
        configFile = file;
        HOTKEYS.clear();
        hotkeysLoaded = false;
    }

    public static void load()
    {
        if (configFile == null || !configFile.exists()) return;
        Properties props = readProperties();
        if (props == null) return;

        for (ConfigBoolean c : BOOLEANS)
        {
            String s = props.getProperty(c.getKey());
            if (s != null) c.setBooleanValue(Boolean.parseBoolean(s));
        }
        for (ConfigInteger c : INTEGERS)
        {
            String s = props.getProperty(c.getKey());
            if (s != null)
            {
                try { c.setIntegerValue(Integer.parseInt(s)); }
                catch (NumberFormatException ignored) {}
            }
        }
        cacheHotkeys(props);
    }

    public static void save()
    {
        if (configFile == null) return;
        Properties props = new Properties();
        for (ConfigBoolean c : BOOLEANS) props.setProperty(c.getKey(), Boolean.toString(c.getBooleanValue()));
        for (ConfigInteger c : INTEGERS) props.setProperty(c.getKey(), Integer.toString(c.getIntegerValue()));
        for (KeybindManager.KeybindEntry e : KeybindManager.getEntries())
        {
            String code = Integer.toString(e.binding.getKeyCode());
            props.setProperty("hotkey." + e.id, code);
            HOTKEYS.put(e.id, code);
        }
        hotkeysLoaded = true;

        FileOutputStream out = null;
        try
        {
            if (configFile.getParentFile() != null) configFile.getParentFile().mkdirs();
            out = new FileOutputStream(configFile);
            props.store(out, "Tweakeroo / MaLiLib 1.8.9 rewrite configuration");
        }
        catch (Exception e) { System.err.println("[malilib189] Failed to save config: " + e); }
        finally
        {
            if (out != null) try { out.close(); } catch (Exception ignored) {}
        }
    }

    /** Read the saved key code once and cache it (avoids 20+ file reads at startup). */
    public static String getHotkey(String id)
    {
        if (!hotkeysLoaded)
        {
            hotkeysLoaded = true;
            Properties props = readProperties();
            if (props != null) cacheHotkeys(props);
        }
        return HOTKEYS.get(id);
    }

    /**
     * Keybindings can also be changed in the vanilla Controls screen, which
     * never closes our ConfigGui - so save() would never be called and the
     * change would be lost on restart. Called periodically from the tick handler.
     */
    public static void saveIfHotkeysChanged()
    {
        for (KeybindManager.KeybindEntry e : KeybindManager.getEntries())
        {
            String code = Integer.toString(e.binding.getKeyCode());
            if (!code.equals(HOTKEYS.get(e.id))) { save(); return; }
        }
    }

    private static void cacheHotkeys(Properties props)
    {
        for (String key : props.stringPropertyNames())
        {
            if (key.startsWith("hotkey.")) HOTKEYS.put(key.substring(7), props.getProperty(key));
        }
        hotkeysLoaded = true;
    }

    private static Properties readProperties()
    {
        if (configFile == null || !configFile.exists()) return null;
        Properties props = new Properties();
        FileInputStream in = null;
        try
        {
            in = new FileInputStream(configFile);
            props.load(in);
            return props;
        }
        catch (Exception e)
        {
            System.err.println("[malilib189] Failed to read config: " + e);
            return null;
        }
        finally
        {
            if (in != null) try { in.close(); } catch (Exception ignored) {}
        }
    }
}
