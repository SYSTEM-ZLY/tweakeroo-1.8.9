package fi.dy.masa.malilib.gui;

import java.util.List;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.settings.KeyBinding;
import org.lwjgl.input.Keyboard;
import fi.dy.masa.malilib.config.ConfigBoolean;
import fi.dy.masa.malilib.config.ConfigInteger;
import fi.dy.masa.malilib.config.ConfigManager;

/**
 * Lightweight replacement for MaLiLib's config screen.
 *
 * Layout is fully adaptive: at large GUI widths toggles/hotkeys and numeric
 * options sit side by side, at small widths they are shown on separate pages.
 * Row counts depend on the available height, and every label is trimmed to
 * the width it has available. This avoids off-screen buttons, overlapping
 * columns and clipped text at large GUI scales / small windows.
 */
public class ConfigGui extends GuiScreen
{
    public interface HotkeyProvider
    {
        KeyBinding getHotkey(ConfigBoolean config);
    }

    private static final int TOGGLE_W = 190;
    private static final int HOTKEY_W = 76;
    private static final int ROW_H = 22;
    private static final int NUM_ROW_H = 32;
    private static final int TOP = 42;

    private final GuiScreen parent;
    private final HotkeyProvider hotkeys;
    private int page = 0;
    private int bindingIndex = -1;   // absolute index into ConfigManager.getBooleans()

    public ConfigGui(GuiScreen parent, HotkeyProvider hotkeys)
    {
        this.parent = parent;
        this.hotkeys = hotkeys;
    }

    private boolean twoColumns() { return this.width >= 700; }
    private int toggleRows() { return Math.max(1, Math.min(9, (this.height - 120) / ROW_H)); }
    private int numberRows() { return Math.max(1, Math.min(6, (this.height - 120) / NUM_ROW_H)); }
    private int togglePages()
    {
        return Math.max(1, (ConfigManager.getBooleans().size() + toggleRows() - 1) / toggleRows());
    }
    private int numberPages()
    {
        return Math.max(1, (ConfigManager.getIntegers().size() + numberRows() - 1) / numberRows());
    }
    private int getPageCount()
    {
        return twoColumns() ? Math.max(togglePages(), numberPages()) : togglePages() + numberPages();
    }

    /** First toggle shown on this page (absolute index). */
    private int toggleStart() { return this.page * toggleRows(); }
    /** First numeric option shown on this page, or -1 if this page has none. */
    private int numberStart()
    {
        int p = twoColumns() ? this.page : this.page - togglePages();
        return p < 0 ? -1 : p * numberRows();
    }

    private int leftCol()
    {
        if (twoColumns()) return Math.max(8, this.width / 2 - 310);
        return Math.max(8, (this.width - (TOGGLE_W + 4 + HOTKEY_W)) / 2);
    }
    private int rightCol()
    {
        int max = Math.max(8, this.width - 220);
        return twoColumns() ? Math.min(max, this.width / 2 + 10) : Math.min(max, this.leftCol());
    }

    private String trim(String text, int maxWidth)
    {
        return this.fontRendererObj.trimStringToWidth(text, maxWidth);
    }

    @Override
    public void initGui()
    {
        this.page = Math.max(0, Math.min(this.page, this.getPageCount() - 1));
        this.buttonList.clear();
        int left = this.leftCol();
        int right = this.rightCol();
        int tStart = this.toggleStart();
        int nStart = this.numberStart();

        List<ConfigBoolean> toggles = ConfigManager.getBooleans();
        for (int i = 0; i < toggleRows(); i++)
        {
            int index = tStart + i;
            if (index >= toggles.size()) break;
            ConfigBoolean c = toggles.get(index);
            int y = TOP + i * ROW_H;
            String label = c.getDisplayName() + ": " + (c.getBooleanValue() ? "\u00a7aON" : "\u00a7cOFF");
            this.buttonList.add(new GuiButton(100 + i, left, y, TOGGLE_W, 20, this.trim(label, TOGGLE_W - 8)));

            KeyBinding kb = this.hotkeys.getHotkey(c);
            String keyName = (kb == null || kb.getKeyCode() == 0) ? "-" : Keyboard.getKeyName(kb.getKeyCode());
            this.buttonList.add(new GuiButton(300 + i, left + TOGGLE_W + 4, y, HOTKEY_W, 20,
                    this.trim(keyName, HOTKEY_W - 8)));
        }

        if (nStart >= 0)
        {
            List<ConfigInteger> numbers = ConfigManager.getIntegers();
            for (int i = 0; i < numberRows(); i++)
            {
                int index = nStart + i;
                if (index >= numbers.size()) break;
                int y = TOP + i * NUM_ROW_H;
                this.buttonList.add(new GuiButton(500 + i, right + 130, y, 20, 20, "-"));
                this.buttonList.add(new GuiButton(700 + i, right + 190, y, 20, 20, "+"));
            }
        }

        int bw = Math.max(40, Math.min(70, (this.width - 32) / 3 - 6));
        int gap = 6;
        int start = Math.max(4, (this.width - (bw * 3 + gap * 2)) / 2);
        int bottomY = this.height - 28;
        this.buttonList.add(new GuiButton(900, start, bottomY, bw, 20, this.trim("< 上一页", bw - 8)));
        this.buttonList.add(new GuiButton(901, start + bw + gap, bottomY, bw, 20, this.trim("下一页 >", bw - 8)));
        this.buttonList.add(new GuiButton(902, start + 2 * (bw + gap), bottomY, bw, 20, this.trim("完成", bw - 8)));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        this.drawDefaultBackground();
        this.drawCenteredString(this.fontRendererObj,
                this.trim("Tweakeroo 1.8.9 - 配置 (" + (this.page + 1) + "/" + this.getPageCount() + ")",
                        this.width - 16),
                this.width / 2, 16, 0xFFFFFF);
        super.drawScreen(mouseX, mouseY, partialTicks);

        int nStart = this.numberStart();
        if (nStart >= 0)
        {
            List<ConfigInteger> numbers = ConfigManager.getIntegers();
            int right = this.rightCol();
            for (int i = 0; i < numberRows(); i++)
            {
                int index = nStart + i;
                if (index >= numbers.size()) break;
                ConfigInteger c = numbers.get(index);
                int y = TOP + i * NUM_ROW_H;
                this.fontRendererObj.drawStringWithShadow(this.trim(c.getDisplayName(), 120), right, y + 6, 0xCCCCCC);
                this.fontRendererObj.drawStringWithShadow(Integer.toString(c.getIntegerValue()),
                        right + 156, y + 6, 0xFFFFFF);
            }
        }

        int infoY = this.height - 50;
        if (this.bindingIndex >= 0)
        {
            this.fontRendererObj.drawStringWithShadow(
                    this.trim("\u00a7e请按下要绑定的按键 (ESC 清除绑定)", this.width - 16), 8, infoY, 0xFFFF55);
        }
        else
        {
            String comment = this.getHoveredComment(mouseX, mouseY);
            if (comment != null)
            {
                this.fontRendererObj.drawStringWithShadow(this.trim(comment, this.width - 16), 8, infoY, 0xAAAAAA);
            }
        }
    }

    /** Show the Chinese description of whatever row the mouse is hovering. */
    private String getHoveredComment(int mouseX, int mouseY)
    {
        for (Object obj : this.buttonList)
        {
            GuiButton button = (GuiButton) obj;
            if (!button.visible) continue;
            if (mouseX < button.xPosition || mouseX >= button.xPosition + button.width) continue;
            if (mouseY < button.yPosition || mouseY >= button.yPosition + button.height) continue;

            int id = button.id;
            if (id >= 100 && id < 400)
            {
                int index = toggleStart() + (id >= 300 ? id - 300 : id - 100);
                List<ConfigBoolean> list = ConfigManager.getBooleans();
                if (index < list.size()) return list.get(index).getComment();
            }
            else if ((id >= 500 && id < 600) || (id >= 700 && id < 800))
            {
                int start = numberStart();
                if (start < 0) continue;
                int index = start + (id >= 700 ? id - 700 : id - 500);
                List<ConfigInteger> list = ConfigManager.getIntegers();
                if (index < list.size()) return list.get(index).getComment();
            }
        }
        return null;
    }

    @Override
    protected void actionPerformed(GuiButton button)
    {
        // Clicking anything other than a hotkey button cancels a pending binding.
        if (!(button.id >= 300 && button.id < 400)) this.bindingIndex = -1;

        if (button.id >= 100 && button.id < 200)
        {
            int index = toggleStart() + (button.id - 100);
            List<ConfigBoolean> toggles = ConfigManager.getBooleans();
            if (index < toggles.size()) toggles.get(index).toggle();
        }
        else if (button.id >= 300 && button.id < 400)
        {
            int index = toggleStart() + (button.id - 300);
            if (index < ConfigManager.getBooleans().size()) this.bindingIndex = index;
        }
        else if ((button.id >= 500 && button.id < 600) || (button.id >= 700 && button.id < 800))
        {
            int start = numberStart();
            if (start >= 0)
            {
                int i = button.id >= 700 ? button.id - 700 : button.id - 500;
                int index = start + i;
                List<ConfigInteger> numbers = ConfigManager.getIntegers();
                if (index < numbers.size())
                {
                    int delta = step(numbers.get(index));
                    if (button.id >= 500 && button.id < 600) delta = -delta;
                    numbers.get(index).setIntegerValue(numbers.get(index).getIntegerValue() + delta);
                }
            }
        }
        else if (button.id == 900)
        {
            this.page = Math.max(0, this.page - 1);
        }
        else if (button.id == 901)
        {
            this.page = Math.min(this.getPageCount() - 1, this.page + 1);
        }
        else if (button.id == 902)
        {
            ConfigManager.save();
            this.mc.displayGuiScreen(this.parent);
            return;
        }
        ConfigManager.save();
        this.initGui();
    }

    private static int step(ConfigInteger c)
    {
        int range = c.getMaxValue() - c.getMinValue();
        return range >= 500 ? 10 : 1;
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode)
    {
        if (this.bindingIndex >= 0)
        {
            List<ConfigBoolean> toggles = ConfigManager.getBooleans();
            if (this.bindingIndex < toggles.size())
            {
                KeyBinding kb = this.hotkeys.getHotkey(toggles.get(this.bindingIndex));
                if (kb != null) kb.setKeyCode(keyCode == Keyboard.KEY_ESCAPE ? 0 : keyCode);
            }
            this.bindingIndex = -1;
            ConfigManager.save();
            this.initGui();
            return;
        }
        try { super.keyTyped(typedChar, keyCode); }
        catch (Exception ignored) { this.mc.displayGuiScreen(this.parent); }
    }

    @Override
    public void onGuiClosed()
    {
        ConfigManager.save();
    }
}
