package yaboichips.rogue_planets.client.screens;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;
import yaboichips.rogue_planets.client.KeyBindings;
import yaboichips.rogue_planets.client.gui.RPButton;
import yaboichips.rogue_planets.client.gui.RPScreenUtil;
import yaboichips.rogue_planets.client.gui.RPScrollPane;
import yaboichips.rogue_planets.client.gui.RPTabButton;
import yaboichips.rogue_planets.common.entities.goober.GooberData;
import yaboichips.rogue_planets.common.entities.workers.merchant.MerchantBuy;
import yaboichips.rogue_planets.common.items.augments.AugmentType;
import yaboichips.rogue_planets.network.RenameGooberPacket;
import yaboichips.rogue_planets.network.RoguePackets;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * The Planeteer Manual: a guide to the mod, with sections down the left and, inside most of them,
 * tabs along the top. The words are in {@link GuideContent}.
 */
public class PlaneteerInfoScreen extends Screen {

    private enum Section {
        WORKERS("Workers"),
        GOOBER("Goober"),
        PLANETS("Planets"),
        EQUIPMENT("Equipment"),
        MOBS("Mobs");

        private final String title;

        Section(String title) {
            this.title = title;
        }
    }

    private static final int MAX_WIDTH = 360;
    private static final int MAX_HEIGHT = 224;
    private static final int MARGIN = 4;
    private static final int GAP = 2;
    private static final int HEADER_HEIGHT = 20;
    private static final int SIDEBAR_WIDTH = 58;
    private static final int SIDE_TAB_HEIGHT = 20;
    private static final int TAB_HEIGHT = 16;
    private static final int PADDING = 5;
    // The column holding an entity render or a planet's texture.
    private static final int PICTURE_WIDTH = 72;
    private static final int PLANET_TEXTURE_SIZE = 64;
    private static final int NAME_ROW_HEIGHT = 24;
    private static final int PANE_BACKGROUND = 0x90000000;

    private final int credits;
    // What the server has the Goober's name as, and what is in the text box.
    private String savedName;
    private String draftName;
    private boolean justSaved;

    private Section section = Section.WORKERS;
    // Each section remembers which of its top tabs was open.
    private final int[] topTabs = new int[Section.values().length];
    // Entities to draw, made once and never added to the world.
    private final Map<EntityType<?>, LivingEntity> models = new HashMap<>();

    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    // The area to the right of the sidebar and under the top tabs.
    private int pageX;
    private int pageY;
    private int pageWidth;
    private int pageHeight;

    private RPScrollPane text;
    // Whatever the page draws besides its text.
    private PageArt art;
    @Nullable
    private EditBox nameBox;
    @Nullable
    private RPButton save;

    public PlaneteerInfoScreen(int credits, String gooberName) {
        super(Component.literal("Planeteer Manual"));
        this.credits = credits;
        this.savedName = gooberName;
        this.draftName = gooberName;
    }

    @Override
    protected void init() {
        panelWidth = Math.min(MAX_WIDTH, this.width - MARGIN);
        panelHeight = Math.min(MAX_HEIGHT, this.height - MARGIN);
        left = (this.width - panelWidth) / 2;
        top = (this.height - panelHeight) / 2;

        for (Section each : Section.values()) {
            this.addRenderableWidget(new RPTabButton(left + MARGIN, top + HEADER_HEIGHT + each.ordinal() * (SIDE_TAB_HEIGHT + GAP),
                    SIDEBAR_WIDTH, SIDE_TAB_HEIGHT, Component.literal(each.title), () -> this.section == each, button -> {
                this.section = each;
                this.rebuildWidgets();
            }));
        }

        pageX = left + MARGIN + SIDEBAR_WIDTH + MARGIN;
        pageY = top + HEADER_HEIGHT;
        pageWidth = left + panelWidth - MARGIN - pageX;
        pageHeight = top + panelHeight - MARGIN - pageY;
        nameBox = null;
        save = null;
        art = (guiGraphics, mouseX, mouseY) -> {
        };

        switch (section) {
            case WORKERS -> initCreaturePage(GuideContent.workers());
            case GOOBER -> initGooberPage();
            case PLANETS -> initPlanetPage();
            case EQUIPMENT -> initEquipmentPage();
            case MOBS -> initCreaturePage(GuideContent.mobs());
        }
    }

    /** Adds the row of tabs across the top of the page and returns the one that's open. */
    private <T> T addTopTabs(List<T> pages, Function<T, String> label) {
        // Tabs are as wide as their names need, sharing what's left of the row.
        int spare = pageWidth - GAP * (pages.size() - 1);
        for (T page : pages) {
            spare -= this.font.width(label.apply(page));
        }
        int x = pageX;
        for (int i = 0; i < pages.size(); i++) {
            int index = i;
            String name = label.apply(pages.get(i));
            boolean last = i == pages.size() - 1;
            int tabWidth = last ? pageX + pageWidth - x : this.font.width(name) + spare / pages.size();
            this.addRenderableWidget(new RPTabButton(x, pageY, tabWidth, TAB_HEIGHT, Component.literal(name),
                    () -> topTabs[section.ordinal()] == index, button -> {
                topTabs[section.ordinal()] = index;
                this.rebuildWidgets();
            }));
            x += tabWidth + GAP;
        }
        pageY += TAB_HEIGHT + MARGIN;
        pageHeight -= TAB_HEIGHT + MARGIN;
        return pages.get(topTabs[section.ordinal()]);
    }

    // A text pane filling the page from the given point down and across.
    private RPScrollPane textPane(int x, int y) {
        return new RPScrollPane(this.font, x + PADDING, y + PADDING,
                pageX + pageWidth - x - 2 * PADDING, pageY + pageHeight - y - 2 * PADDING);
    }

    private static void write(RPScrollPane pane, List<String> paragraphs) {
        for (String paragraph : paragraphs) {
            if (paragraph.startsWith("#")) {
                pane.gap(2).heading(Component.literal(paragraph.substring(1)));
            } else {
                pane.paragraph(Component.literal(paragraph));
            }
        }
    }

    private interface PageArt {
        void render(GuiGraphics guiGraphics, int mouseX, int mouseY);
    }

    private void initCreaturePage(List<GuideContent.Creature> creatures) {
        GuideContent.Creature creature = addTopTabs(creatures, GuideContent.Creature::tab);
        EntityType<? extends LivingEntity> type = creature.type().get();

        text = textPane(pageX + PICTURE_WIDTH, pageY);
        text.heading(Component.literal(creature.tab()));
        write(text, creature.paragraphs());

        LivingEntity model = models.computeIfAbsent(type, key -> type.create(this.minecraft.level));
        art = (guiGraphics, mouseX, mouseY) -> {
            if (model == null) return;
            int scale = Math.min(48, (pageHeight - 2 * PADDING) / 2);
            int x = pageX + PICTURE_WIDTH / 2;
            int feet = pageY + pageHeight / 2 + scale;
            InventoryScreen.renderEntityInInventoryFollowsMouse(guiGraphics, x, feet, scale,
                    x - mouseX, feet - scale * 1.6F - mouseY, model);
        };
    }

    private void initPlanetPage() {
        GuideContent.Planet planet = addTopTabs(GuideContent.planets(), GuideContent.Planet::name);

        text = textPane(pageX + PICTURE_WIDTH, pageY);
        text.heading(Component.literal(planet.name()));
        write(text, planet.paragraphs());

        art = (guiGraphics, mouseX, mouseY) -> {
            int x = pageX + (PICTURE_WIDTH - PLANET_TEXTURE_SIZE) / 2;
            int y = pageY + PADDING;
            guiGraphics.fill(x - 1, y - 1, x + PLANET_TEXTURE_SIZE + 1, y + PLANET_TEXTURE_SIZE + 1, 0xFF8B8B8B);
            guiGraphics.fill(x, y, x + PLANET_TEXTURE_SIZE, y + PLANET_TEXTURE_SIZE, 0xFF000000);
            guiGraphics.blit(planet.texture(), x, y, 0, 0, PLANET_TEXTURE_SIZE, PLANET_TEXTURE_SIZE, PLANET_TEXTURE_SIZE, PLANET_TEXTURE_SIZE);
        };
    }

    private void initEquipmentPage() {
        GuideContent.GearPage page = addTopTabs(GuideContent.equipment(), GuideContent.GearPage::tab);

        text = textPane(pageX, pageY);
        for (GuideContent.Gear gear : page.entries()) {
            text.entry(icon(gear.item().get(), gear.standIn()), Component.literal(gear.name()));
            text.paragraph(Component.literal(gear.text()));
            if (gear.target() != null) {
                text.line(Component.literal("Augments:"));
                for (AugmentType type : AugmentType.values()) {
                    if (!type.isValidFor(gear.target())) continue;
                    String description = type.getDescription();
                    if (type == AugmentType.POCKETS) {
                        description += " (" + KeyBindings.OPEN_POCKETS.getTranslatedKeyMessage().getString() + ")";
                    }
                    text.line(Component.literal("- " + type.getDisplayName() + ": " + description));
                }
            }
            text.gap(8);
        }
    }

    // Items still waiting on a texture would show as purple squares, so they borrow a vanilla icon.
    private ItemStack icon(Item item, Item standIn) {
        ItemStack stack = new ItemStack(item);
        BakedModel model = this.minecraft.getItemRenderer().getModel(stack, this.minecraft.level, this.minecraft.player, 0);
        boolean missing = model.getParticleIcon().contents().name().equals(MissingTextureAtlasSprite.getLocation());
        return missing ? new ItemStack(standIn) : stack;
    }

    private void initGooberPage() {
        int labelWidth = this.font.width("Name") + PADDING + 4;
        int buttonWidth = 48;
        nameBox = new EditBox(this.font, pageX + labelWidth, pageY + 2, pageWidth - labelWidth - buttonWidth - 6, 16,
                Component.literal("Goober name"));
        nameBox.setMaxLength(GooberData.MAX_NAME_LENGTH);
        nameBox.setValue(draftName);
        nameBox.setHint(Component.literal(GooberData.defaultName(this.minecraft.player.getGameProfile().getName())));
        nameBox.setResponder(value -> {
            draftName = value;
            justSaved = false;
            updateSaveButton();
        });
        this.addRenderableWidget(nameBox);
        save = this.addRenderableWidget(RPButton.text(pageX + pageWidth - buttonWidth, pageY, buttonWidth, 20,
                Component.literal("Save"), button -> saveName()));
        updateSaveButton();

        text = textPane(pageX, pageY + NAME_ROW_HEIGHT);
        write(text, GuideContent.goober());
        for (MerchantBuy buy : MerchantBuy.BUYS) {
            if (buy.price() > 0) {
                text.line(Component.empty().append(buy.item().getHoverName()).append(": " + buy.price() + "₡"));
            }
        }
        art = (guiGraphics, mouseX, mouseY) ->
                guiGraphics.drawString(this.font, "Name", pageX + PADDING, pageY + 6, 0xFFFFFF, false);
    }

    private boolean nameChanged() {
        return !GooberData.cleanName(draftName).equals(savedName);
    }

    private void updateSaveButton() {
        if (save == null) return;
        save.active = nameChanged();
        save.setMessage(Component.literal(justSaved ? "Saved" : "Save"));
    }

    // Saving an empty box goes back to the default name.
    private void saveName() {
        if (nameBox == null || !nameChanged()) return;
        String name = GooberData.cleanName(draftName);
        RoguePackets.CHANNEL.sendToServer(new RenameGooberPacket(name));
        savedName = name;
        nameBox.setValue(name);
        justSaved = true;
        updateSaveButton();
    }

    @Override
    public void tick() {
        // Keeps the cursor blinking.
        if (nameBox != null) nameBox.tick();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (nameBox != null && nameBox.isFocused() && (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER)) {
            saveName();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        return text.mouseScrolled(mouseX, mouseY, delta) || super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(guiGraphics);
        RPScreenUtil.renderPanel(guiGraphics, left, top, panelWidth, panelHeight);

        guiGraphics.drawString(this.font, this.title, left + MARGIN + 2, top + 7, 0xFFFFFF, true);
        String balance = "Credits: " + credits + "₡";
        guiGraphics.drawString(this.font, balance, left + panelWidth - MARGIN - 2 - this.font.width(balance), top + 7, 0xFFFFD83D, true);

        guiGraphics.fill(pageX, pageY, pageX + pageWidth, pageY + pageHeight, PANE_BACKGROUND);
        art.render(guiGraphics, mouseX, mouseY);
        text.render(guiGraphics);

        super.render(guiGraphics, mouseX, mouseY, partialTicks);
    }
}
