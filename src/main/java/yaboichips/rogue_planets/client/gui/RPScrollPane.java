package yaboichips.rogue_planets.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * A column of wrapped text and item icons that scrolls with the mouse wheel when it's taller than
 * its box. Fill it top to bottom with {@link #heading}, {@link #paragraph} and {@link #entry}.
 */
public class RPScrollPane {
    private static final int LINE_HEIGHT = 10;
    private static final int ICON_SIZE = 16;
    private static final int SCROLL_STEP = 14;
    // Room kept down the right side for the scroll bar.
    private static final int BAR_SPACE = 5;
    private static final int HEADING_COLOR = 0xFFFFD83D;
    private static final int TEXT_COLOR = 0xFFD0D0D0;

    private interface Painter {
        void paint(GuiGraphics guiGraphics, int x, int y);
    }

    private record Piece(int offset, int height, Painter painter) {
    }

    private final Font font;
    private final int x;
    private final int y;
    private final int width;
    private final int height;
    private final List<Piece> pieces = new ArrayList<>();
    private int contentHeight;
    private int scroll;

    public RPScrollPane(Font font, int x, int y, int width, int height) {
        this.font = font;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public RPScrollPane heading(Component text) {
        lines(text, HEADING_COLOR);
        return gap(2);
    }

    public RPScrollPane paragraph(Component text) {
        lines(text, TEXT_COLOR);
        return gap(5);
    }

    /** A line of text that sits tight against the next one, for lists. */
    public RPScrollPane line(Component text) {
        lines(text, TEXT_COLOR);
        return this;
    }

    /** An item's icon with its name beside it. */
    public RPScrollPane entry(ItemStack icon, Component name) {
        List<FormattedCharSequence> wrapped = font.split(name, width - BAR_SPACE - ICON_SIZE - 4);
        int textHeight = wrapped.size() * LINE_HEIGHT;
        int entryHeight = Math.max(ICON_SIZE, textHeight);
        add(entryHeight, (guiGraphics, left, top) -> {
            guiGraphics.renderItem(icon, left, top);
            int textY = top + (entryHeight - textHeight) / 2 + 1;
            for (FormattedCharSequence row : wrapped) {
                guiGraphics.drawString(font, row, left + ICON_SIZE + 4, textY, HEADING_COLOR, false);
                textY += LINE_HEIGHT;
            }
        });
        return gap(3);
    }

    public RPScrollPane gap(int size) {
        contentHeight += size;
        return this;
    }

    private void lines(Component text, int color) {
        for (FormattedCharSequence row : font.split(text, width - BAR_SPACE)) {
            add(LINE_HEIGHT, (guiGraphics, left, top) -> guiGraphics.drawString(font, row, left, top, color, false));
        }
    }

    private void add(int pieceHeight, Painter painter) {
        pieces.add(new Piece(contentHeight, pieceHeight, painter));
        contentHeight += pieceHeight;
    }

    // Trailing gaps don't count, or there would be blank space to scroll into.
    private int maxScroll() {
        if (pieces.isEmpty()) return 0;
        Piece last = pieces.get(pieces.size() - 1);
        return Math.max(0, last.offset() + last.height() - height);
    }

    public void render(GuiGraphics guiGraphics) {
        guiGraphics.enableScissor(x, y, x + width, y + height);
        for (Piece piece : pieces) {
            int top = y + piece.offset() - scroll;
            if (top + piece.height() < y || top > y + height) continue;
            piece.painter().paint(guiGraphics, x, top);
        }
        guiGraphics.disableScissor();

        int max = maxScroll();
        if (max > 0) {
            int thumb = Math.max(12, height * height / (height + max));
            int thumbY = y + (height - thumb) * scroll / max;
            guiGraphics.fill(x + width - 2, y, x + width, y + height, 0xFF1A1A1A);
            guiGraphics.fill(x + width - 2, thumbY, x + width, thumbY + thumb, 0xFF8B8B8B);
        }
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (mouseX < x || mouseX >= x + width || mouseY < y || mouseY >= y + height) return false;
        scroll = Mth.clamp(scroll - (int) Math.signum(delta) * SCROLL_STEP, 0, maxScroll());
        return true;
    }
}
