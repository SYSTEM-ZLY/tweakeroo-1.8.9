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
 * Toggles and hotkeys on the left, numeric options on the right - the two
 * columns are laid out so they never overlap at normal GUI scales.
 */
public class ConfigGui extends GuiScreen
{
    public interface HotkeyProvider
    {
        KeyBinding getHotkey(ConfigBoolean config);
    }

    private static final int PER_PAGE = 9;
    private static final int NUM_PER_PAGE = 6;
    private static final int TOGGLE_W = 190;
    private static final int HOTKEY_W = 76;

    private final GuiScreen parent;
    private final HotkeyProvider hotkeys;
    private int page = 0;
    private int bindingIndex = -1;

    public ConfigGui(GuiScreen parent, HotkeyProvider hotkeys)
    {
        this.parent = parent;
        this.hotkeys = hotkeys;
    }

    private int leftCol() { return this.width / 2 - 310; }
    private int rightCol() { return this.width / 2 + 10; }
    private int rowTop() { return 42; }

    private int getPageCount()
    {
        int p1 = (ConfigManager.getBooleans().size() + PER_PAGE - 1) / PER_PAGE;
        int p2 = (ConfigManager.getIntegers().size() + NUM_PER_PAGE - 1) / NUM_PER_PAGE;
        return Math.max(1, Math.max(p1, p2));
    }

    @Override
    public void initGui()
    {
        this.buttonList.clear();
        int left = this.leftCol();
        int right = this.rightCol();
        int top = this.rowTop();

        List<ConfigBoolean> toggles = ConfigManager.getBooleans();
        for (int i = 0; i < PER_PAGE; i++)
        {
            int index = this.page * PER_PAGE + i;
            if (index >= toggles.size()) break;
            ConfigBoolean c = toggles.get(index);
            int y = top + i * 22;
            String label = c.getDisplayName() + ": " + (c.getBooleanValue() ? "\u00a7aON" : "\u00a7cOFF");
            this.buttonList.add(new GuiButton(100 + i, left, y, TOGGLE_W, 20, label));

            KeyBinding kb = this.hotkeys.getHotkey(c);
            String keyName = (kb == null || kb.getKeyCode() == 0) ? "-" : Keyboard.getKeyName(kb.getKeyCode());
            this.buttonList.add(new GuiButton(300 + i, left + TOGGLE_W + 4, y, HOTKEY_W, 20, keyName));
        }

        List<ConfigInteger> numbers = ConfigManager.getIntegers();
        for (int i = 0; i < NUM_PER_PAGE; i++)
        {
            int index = this.page * NUM_PER_PAGE + i;
            if (index >= numbers.size()) break;
            int y = top + i * 32;
            this.buttonList.add(new GuiButton(500 + i, right + 130, y, 20, 20, "-"));
            this.buttonList.add(new GuiButton(700 + i, right + 190, y, 20, 20, "+"));
        }

        this.buttonList.add(new GuiButton(900, this.width / 2 - 155, this.height - 28, 70, 20, "< 上一页"));
        this.buttonList.add(new GuiButton(901, this.width / 2 - 78, this.height - 28, 70, 20, "下一页 >"));
        this.buttonList.add(new GuiButton(902, this.width / 2 + 85, this.height - 28, 70, 20, "完成"));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        this.drawDefaultBackground();
        this.drawCenteredString(this.fontRendererObj,
                "Tweakeroo 1.8.9 - 配置 (" + (this.page + 1) + "/" + this.getPageCount() + ")",
                this.width / 2, 16, 0xFFFFFF);
        super.drawScreen(mouseX, mouseY, partialTicks);

        List<ConfigInteger> numbers = ConfigManager.getIntegers();
        int right = this.rightCol();
        for (int i = 0; i < NUM_PER_PAGE; i++)
        {
            int index = this.page * NUM_PER_PAGE + i;
            if (index >= numbers.size()) break;
            ConfigInteger c = numbers.get(index);
            int y = this.rowTop() + i * 32;
            this.fontRendererObj.drawStringWithShadow(c.getDisplayName(), right, y + 6, 0xCCCCCC);
            this.fontRendererObj.drawStringWithShadow(Integer.toString(c.getIntegerValue()),
                    right + 156, y + 6, 0xFFFFFF);
        }

        if (this.bindingIndex >= 0)
        {
            this.fontRendererObj.drawStringWithShadow(
                    "\u00a7e请按下要绑定的按键 (ESC 清除绑定)", 8, this.height - 50, 0xFFFF55);
        }
        else
        {
            String comment = this.getHoveredComment(mouseX, mouseY);
            if (comment != null)
            {
                this.fontRendererObj.drawStringWithShadow(comment, 8, this.height - 50, 0xAAAAAA);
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
                int i = (id >= 300) ? id - 300 : id - 100;
                int index = this.page * PER_PAGE + i;
                List<ConfigBoolean> list = ConfigManager.getBooleans();
                if (index < list.size()) return list.get(index).getComment();
            }
            else if ((id >= 500 && id < 600) || (id >= 700 && id < 800))
            {
                int i = (id >= 700) ? id - 700 : id - 500;
                int index = this.page * NUM_PER_PAGE + i;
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
            int index = this.page * PER_PAGE + (button.id - 100);
            List<ConfigBoolean> toggles = ConfigManager.getBooleans();
            if (index < toggles.size()) toggles.get(index).toggle();
        }
        else if (button.id >= 300 && button.id < 400)
        {
            int index = this.page * PER_PAGE + (button.id - 300);
            if (index < ConfigManager.getBooleans().size()) this.bindingIndex = index;
        }
        else if (button.id >= 500 && button.id < 600)
        {
            int index = this.page * NUM_PER_PAGE + (button.id - 500);
            List<ConfigInteger> numbers = ConfigManager.getIntegers();
            if (index < numbers.size()) numbers.get(index).setIntegerValue(numbers.get(index).getIntegerValue() - step(numbers.get(index)));
        }
        else if (button.id >= 700 && button.id < 800)
        {
            int index = this.page * NUM_PER_PAGE + (button.id - 700);
            List<ConfigInteger> numbers = ConfigManager.getIntegers();
            if (index < numbers.size()) numbers.get(index).setIntegerValue(numbers.get(index).getIntegerValue() + step(numbers.get(index)));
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
