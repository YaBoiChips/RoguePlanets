package yaboichips.rogue_planets.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import yaboichips.rogue_planets.capabilties.player.PlayerData;
import yaboichips.rogue_planets.capabilties.player.ClientPlayerData;
import yaboichips.rogue_planets.common.items.augments.AugmentType;
import yaboichips.rogue_planets.common.items.augments.AugmentUtil;
import yaboichips.rogue_planets.network.DoubleJumpPacket;
import yaboichips.rogue_planets.network.OpenPocketsPacket;
import yaboichips.rogue_planets.network.RoguePackets;

import static yaboichips.rogue_planets.RoguePlanets.MODID;

@Mod.EventBusSubscriber(modid = MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ClientEventHandler {
    private static final int DOUBLE_JUMP_AIRBORNE_TICKS = 20;
    private static final double DOUBLE_JUMP_VELOCITY = 0.6;

    private static final int O2_BAR_WIDTH = 182;
    private static final int O2_BAR_HEIGHT = 5;
    private static final float O2_ALERT_SCALE = 2.5F;
    private static final int O2_ALERT_DISPLAY_TICKS = 60;
    private static final float O2_ALERT_SOUND_PITCH = 0.5F;

    private static int airborneTicks = 0;
    private static boolean usedDoubleJump = false;
    private static boolean wasJumpKeyDown = false;
    private static int lastO2AlertSecond = Integer.MIN_VALUE;
    private static String activeO2AlertText = null;
    private static int activeO2AlertTicks = 0;

    @SubscribeEvent
    public static void onRenderGuiOverlay(RenderGuiOverlayEvent.Post event) {
        if (event.getOverlay() == VanillaGuiOverlay.PLAYER_HEALTH.type()) {
            renderO2Hud(event.getGuiGraphics());
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        if (player.onGround()) {
            airborneTicks = 0;
            usedDoubleJump = false;
        } else {
            airborneTicks++;
        }

        boolean jumpKeyDown = mc.options.keyJump.isDown();
        boolean justPressed = jumpKeyDown && !wasJumpKeyDown;
        wasJumpKeyDown = jumpKeyDown;

        if (justPressed && !player.onGround() && airborneTicks > DOUBLE_JUMP_AIRBORNE_TICKS && !usedDoubleJump) {
            ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
            if (AugmentUtil.hasAugment(boots, AugmentType.DOUBLE_JUMP)) {
                usedDoubleJump = true;
                Vec3 motion = player.getDeltaMovement();
                player.setDeltaMovement(motion.x, DOUBLE_JUMP_VELOCITY, motion.z);
                RoguePackets.CHANNEL.sendToServer(new DoubleJumpPacket());
            }
        }

        while (KeyBindings.OPEN_POCKETS.consumeClick()) {
            RoguePackets.CHANNEL.sendToServer(new OpenPocketsPacket());
        }

        // Counted in ticks, and not while paused, the same way the O2 itself runs down.
        if (activeO2AlertTicks > 0 && !mc.isPaused()) {
            activeO2AlertTicks--;
        }

        if (isInPlanetDimension(player)) {
            // Each extra tank makes a unit of O2 last one tick longer.
            int secondsLeft = Math.max(0, ClientPlayerData.getO2()) * (1 + AugmentUtil.extraTanks(player)) / 20;
            if (secondsLeft != lastO2AlertSecond) {
                String alertText = getO2AlertText(secondsLeft);
                if (alertText != null) {
                    player.playSound(SoundEvents.NOTE_BLOCK_HARP.value(), 1.0F, O2_ALERT_SOUND_PITCH);
                    activeO2AlertText = alertText;
                    activeO2AlertTicks = O2_ALERT_DISPLAY_TICKS;
                }
            }
            lastO2AlertSecond = secondsLeft;
        } else {
            lastO2AlertSecond = Integer.MIN_VALUE;
            activeO2AlertTicks = 0;
        }
    }

    private static boolean isInPlanetDimension(LocalPlayer player) {
        return player.level().dimension().location().getPath().contains("planet");
    }

    private static void renderO2Hud(GuiGraphics guiGraphics) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || !player.isLocalPlayer()) return;
        if (!isInPlanetDimension(player)) return;

        int o2 = ClientPlayerData.getO2();
        float fraction = Mth.clamp(o2 / (float) PlayerData.MAX_O2, 0F, 1F);

        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int x = (screenWidth - O2_BAR_WIDTH) / 2;
        int y = 10;

        RenderSystem.enableBlend();
        guiGraphics.fill(x - 1, y - 1, x + O2_BAR_WIDTH + 1, y + O2_BAR_HEIGHT + 1, 0xFF8B8B8B);
        guiGraphics.fill(x, y, x + O2_BAR_WIDTH, y + O2_BAR_HEIGHT, 0xFF2B2B2B);
        int filledWidth = (int) (O2_BAR_WIDTH * fraction);
        if (filledWidth > 0) {
            guiGraphics.fill(x, y, x + filledWidth, y + O2_BAR_HEIGHT, o2BarColor(fraction));
        }
        RenderSystem.disableBlend();

        if (activeO2AlertText != null && activeO2AlertTicks > 0) {
            renderCenteredAlert(guiGraphics, mc, activeO2AlertText);
        }
    }

    private static int o2BarColor(float fraction) {
        int red = (int) (255 * (1 - fraction));
        int green = (int) (255 * fraction);
        return 0xFF000000 | (red << 16) | (green << 8);
    }

    private static String getO2AlertText(int secondsLeft) {
        if (secondsLeft == 60) return "1 minute left";
        if (secondsLeft == 30) return "30 seconds left";
        if (secondsLeft >= 1 && secondsLeft <= 10) return String.valueOf(secondsLeft);
        return null;
    }

    private static void renderCenteredAlert(GuiGraphics guiGraphics, Minecraft mc, String text) {
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();
        int textWidth = mc.font.width(text);

        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(screenWidth / 2.0, screenHeight / 2.0 - 40, 0);
        guiGraphics.pose().scale(O2_ALERT_SCALE, O2_ALERT_SCALE, O2_ALERT_SCALE);
        guiGraphics.drawString(mc.font, text, -textWidth / 2, 0, 0xFFFFFF);
        guiGraphics.pose().popPose();
    }
}
