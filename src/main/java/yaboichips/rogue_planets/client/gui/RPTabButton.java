package yaboichips.rogue_planets.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;

/** A tab in a row of tabs, underlined while it is the one being shown. */
public class RPTabButton extends RPButton {
    private static final int SELECTED_COLOR = 0xFFFFD83D;

    private final BooleanSupplier selected;

    public RPTabButton(int x, int y, int width, int height, Component label, BooleanSupplier selected, OnPress onPress) {
        super(x, y, width, height, label, null, onPress);
        this.selected = selected;
    }

    @Override
    public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.renderWidget(guiGraphics, mouseX, mouseY, partialTicks);
        if (selected.getAsBoolean()) {
            guiGraphics.fill(getX() + 1, getY() + height - 2, getX() + width - 1, getY() + height, SELECTED_COLOR);
        }
    }
}
