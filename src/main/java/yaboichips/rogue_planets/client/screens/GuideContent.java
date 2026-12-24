package yaboichips.rogue_planets.client.screens;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.RegistryObject;
import yaboichips.rogue_planets.capabilties.player.PlayerData;
import yaboichips.rogue_planets.common.entities.goober.GooberData;
import yaboichips.rogue_planets.common.entities.goober.GooberUpgrade;
import yaboichips.rogue_planets.common.entities.workers.ceo.CEOMenu;
import yaboichips.rogue_planets.common.entities.workers.forgemaster.ForgeMasterMenu;
import yaboichips.rogue_planets.common.entities.workers.merchant.MerchantBuy;
import yaboichips.rogue_planets.common.entities.workers.merchant.MerchantSales;
import yaboichips.rogue_planets.common.items.augments.AugmentTarget;
import yaboichips.rogue_planets.core.RPEntities;
import yaboichips.rogue_planets.core.RPItems;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Supplier;

import static yaboichips.rogue_planets.RoguePlanets.MODID;

/**
 * Everything written in the Planeteer Manual. Edit the text here; the layout lives in
 * {@link PlaneteerInfoScreen}. A paragraph starting with {@code #} is shown as a heading.
 */
final class GuideContent {

    private GuideContent() {
    }

    /** A worker or a mob: a tab, a render of the entity and some text about it. */
    record Creature(String tab, Supplier<? extends EntityType<? extends LivingEntity>> type, List<String> paragraphs) {
    }

    record Planet(String name, ResourceLocation texture, List<String> paragraphs) {
    }

    /**
     * A piece of equipment. The stand-in icon is used while the item has no texture of its own,
     * and a piece with an augment target also lists the augments that fit it.
     */
    record Gear(RegistryObject<Item> item, Item standIn, String name, @Nullable AugmentTarget target, String text) {
    }

    record GearPage(String tab, List<Gear> entries) {
    }

    private static <T extends LivingEntity> Creature creature(String tab, RegistryObject<EntityType<T>> type, String... paragraphs) {
        return new Creature(tab, type, List.of(paragraphs));
    }

    private static Planet planet(String name, String texture, String... paragraphs) {
        return new Planet(name, ResourceLocation.fromNamespaceAndPath(MODID, "textures/gui/planets/" + texture + ".png"), List.of(paragraphs));
    }

    private static String credits(int amount) {
        return amount + "₡";
    }

    private static int saleValue(RegistryObject<Item> item) {
        return MerchantBuy.priceOf(item.get());
    }

    // Built when asked for, since the prices and entity types only exist once the game has registered them.
    static List<Creature> workers() {
        int maxLevel = ForgeMasterMenu.MAX_LEVEL;
        return List.of(
                creature("CEO", RPEntities.CEO,
                        "Runs the company, and your first stop. Right-click the CEO to be hired.",
                        "You're handed this manual to keep. You're also issued a Planeteer Pickaxe, a Planeteer Sword, the Planeteer suit, 12 Rope and 32 Space Torches, which wait in company storage until you launch.",
                        "#Your first trip",
                        "Right-click the cannon to be fired at a planet. Your own inventory is put aside and handed back when you leave.",
                        "#Getting laid off",
                        "Get any piece of gear to level " + CEOMenu.LAY_OFF_LEVEL + " and the CEO can lay you off. Pick one of those pieces to prestige. You get an Augment, plus back any installed on your gear.",
                        "The CEO keeps count of how many times each piece has been prestiged.",
                        "Your gear and storage are wiped, so talk to the CEO again to be rehired with a fresh kit.",
                        "#Where to find them",
                        "All the workers and the cannon are at the Planet Workshop. Each world has just one, within 200 blocks of spawn."),
                creature("Merchant", RPEntities.RP_MERCHANT,
                        "Sells food, a Stone Sword, Rope, Space Torches, Port-a-Platforms and Ender Pearls for credits.",
                        "Purchases go into company storage and arrive with you on your next launch. Supplies you bring home unused go back into storage. Die on the planet and they are lost.",
                        "The shop opens on your favorites. Click the star on an item to keep it there.",
                        "Lost your pickaxe or sword? The Merchant replaces either for free."),
                creature("Forge Master", RPEntities.FORGE_MASTER,
                        "Levels up your pickaxe, sword and suit, up to level " + maxLevel + ".",
                        "Each pickaxe level mines about 10% faster and lasts 10% longer. Each suit level makes that piece about 8% more durable.",
                        "Each sword level hits a little harder and lasts longer, from 5 damage and 40 uses up to 10 damage and 1000 uses at level " + maxLevel + ".",
                        "The first level on a piece is free, then " + credits(50) + ", " + credits(100) + ", " + credits(150) + " and so on.",
                        "Gear is repaired at the start of every trip and never breaks for good. A worn out pickaxe just stops mining, and a worn out sword hits like a fist, until then."),
                creature("Augmentor", RPEntities.AUGMENTOR,
                        "Installs abilities on your gear. Each one uses up an Augment from your inventory.",
                        "Installed augments stay until you're laid off, and then come back to you.",
                        "Each piece starts with one slot. Prestiging it at the CEO three times adds a second, and six times a third. The Helmet stops at two.",
                        "The Equipment tab lists which augments fit each piece."),
                creature("Mechanic", RPEntities.MECHANIC,
                        "Upgrades your Goober.",
                        "#Storage",
                        "+" + GooberData.SLOTS_PER_UPGRADE + " bag slots a level, from " + GooberData.BASE_SLOTS + " up to " + GooberData.MAX_SLOTS
                                + ". The first costs " + credits(GooberUpgrade.STORAGE.getCost(0)) + ", and each one after that "
                                + credits(GooberUpgrade.STORAGE.getCost(1) - GooberUpgrade.STORAGE.getCost(0)) + " more.",
                        "#Combat",
                        "Your Goober bites whatever attacks you, and whatever you attack.",
                        "Level 1 bites for " + Math.round(GooberData.attackDamage(1)) + " damage every " + GooberData.attackTicks(1) / 20
                                + " seconds. Level " + GooberUpgrade.COMBAT.getMaxLevel() + " bites for "
                                + Math.round(GooberData.attackDamage(GooberUpgrade.COMBAT.getMaxLevel())) + " damage every "
                                + GooberData.attackTicks(GooberUpgrade.COMBAT.getMaxLevel()) / 20 + " second.",
                        "The first costs " + credits(GooberUpgrade.COMBAT.getCost(0)) + ", and each one after that "
                                + credits(GooberUpgrade.COMBAT.getCost(1) - GooberUpgrade.COMBAT.getCost(0)) + " more.")
        );
    }

    static List<String> goober() {
        return List.of(
                "Your pack buddy. It drops onto each planet beside you, follows you around and carries things in the bag on its back. Right-click it to open the bag.",
                "#Bringing loot home",
                "This is how you earn credits. The bag only takes things the company buys, and when you leave a planet your Goober sells them.",
                "Of what you carry yourself, only things the Merchant sells come home. The rest is left behind, so fill the bag before you fly home.",
                "If you die on a planet, the bag goes back to how it was when you arrived.",
                "#Upgrades",
                "See the Mechanic at the Planet Workshop. Storage adds room to the bag (" + GooberData.BASE_SLOTS + " to " + GooberData.MAX_SLOTS
                        + " slots), and Combat lets your Goober fight.",
                "#Sale prices");
    }

    static List<Planet> planets() {
        int minutes = Math.round(PlayerData.MAX_O2 / (20F * 60F));
        String unknown = "The company hasn't surveyed this planet yet. Check back after a future update.";
        return List.of(
                planet("Voidstone Caves", "voidstone_caves",
                        "A sunless world of voidstone, riddled with caves, stone spikes and arches, with abandoned camps and houses. Every launch finds a brand new one.",
                        "#Where the ore is (height)",
                        "Quartzine: 95 to 122\nAmber: 55 to 110\nPyrite: 30 to 85\nOnyx: 10 to 65\nTopaz: -10 to 35\nOpal: -35 to 0\nSapphire: -60 to 0\nRuby: -63 to -20",
                        "#Staying alive",
                        "Your O2 lasts about " + minutes + " minutes. Run out and you die.",
                        "Nothing hunts you until you are below height 64. Down there, hostile waves get bigger and come faster the deeper you go and the less O2 you have: zombies, Aliens, Cyclopes and, at the very worst, Ravagers.",
                        "To leave, follow your compass back to the cannon you landed beside."),
                planet("Planet 2", "planet_2", unknown),
                planet("Planet 3", "planet_3", unknown),
                planet("Planet 4", "planet_4", unknown)
        );
    }

    static List<GearPage> equipment() {
        return List.of(
                new GearPage("Gear", List.of(
                        new Gear(RPItems.PLANETEER_PICKAXE, Items.IRON_PICKAXE, "Planeteer Pickaxe", AugmentTarget.PICKAXE,
                                "Mines like iron to begin with. Levels make it faster and tougher."),
                        new Gear(RPItems.PLANETEER_SWORD, Items.STONE_SWORD, "Planeteer Sword", AugmentTarget.SWORD,
                                "Hits like a stone sword to begin with. Levels make it hit harder and last longer."),
                        new Gear(RPItems.PLANETEER_HELMET, Items.GOLDEN_HELMET, "Planeteer Helmet", AugmentTarget.HELMET,
                                "The head of the suit. Levels make it more durable."),
                        new Gear(RPItems.PLANETEER_CHESTPLATE, Items.GOLDEN_CHESTPLATE, "Planeteer Chestplate (Jacket)", AugmentTarget.CHESTPLATE,
                                "The body of the suit. Levels make it more durable."),
                        new Gear(RPItems.PLANETEER_LEGGINGS, Items.GOLDEN_LEGGINGS, "Planeteer Leggings (Pantaloons)", AugmentTarget.LEGGINGS,
                                "The legs of the suit. Levels make it more durable."),
                        new Gear(RPItems.PLANETEER_BOOTS, Items.GOLDEN_BOOTS, "Planeteer Boots", AugmentTarget.BOOTS,
                                "The feet of the suit. Levels make it more durable."))),
                new GearPage("Supplies", List.of(
                        new Gear(RPItems.ROPE, Items.STRING, "Rope", null,
                                "Use it on a block with open air under it and rope unrolls downward, one length every half second, from your inventory. Climb it like a ladder. "
                                        + credits(MerchantSales.ROPE.price()) + " at the Merchant."),
                        new Gear(RPItems.SPACE_TORCH, Items.TORCH, "Space Torch", null,
                                "A bright torch for the pitch black caves. " + credits(MerchantSales.SPACE_TORCH.price()) + " at the Merchant."),
                        new Gear(RPItems.PORTAPLATFORM, Items.SMOOTH_STONE, "Port-a-Platform", null,
                                "Throw it and it bursts into a 3x3 stone platform where it lands, or in mid air after a couple of seconds. It only fills open space, fluids and plants. "
                                        + credits(MerchantSales.PORTAPLATFORM.price()) + " at the Merchant."),
                        new Gear(RPItems.AUGMENT, Items.PAPER, "Augment", null,
                                "A blank upgrade, earned when the CEO lays you off. Take it to the Augmentor to choose its ability."))),
                new GearPage("Crystals", List.of(
                        new Gear(RPItems.AZURIUM, Items.AMETHYST_SHARD, "Azurium", null,
                                "Right-click for about 30 more seconds of O2."),
                        new Gear(RPItems.PYROLITH, Items.AMETHYST_SHARD, "Pyrolith", null,
                                "Sends out a ring of fire that hurts hostile mobs and sets them alight, and gives you 30 seconds of Fire Resistance. 30 second cooldown."),
                        new Gear(RPItems.ELECTRYTE, Items.AMETHYST_SHARD, "Electryte", null,
                                "Sends out an electric ring that hurts hostile mobs and roots them for 7 seconds, and gives you 30 seconds of Speed III. 30 second cooldown."),
                        new Gear(RPItems.CHLOROSYNTH, Items.AMETHYST_SHARD, "Chlorosynth", null,
                                "Heals you fully, with a minute of Strength II and 30 seconds of Absorption IV. 30 second cooldown.")))
        );
    }

    static List<Creature> mobs() {
        return List.of(
                creature("Alien", RPEntities.ALIEN,
                        "Chases you on sight and attacks up close.",
                        "30 health (15 hearts), light armor, 3 attack damage.",
                        "A regular part of the hostile waves below height 64.",
                        "#Drops",
                        "1 to 3 Alien Hearts, worth " + credits(saleValue(RPItems.ALIEN_HEART)) + " each."),
                creature("Cyclops", RPEntities.CYCLOPS,
                        "Chases you on sight and attacks up close.",
                        "30 health (15 hearts), light armor, 3 attack damage.",
                        "Rare at first, but the deeper you are and the less O2 you have, the more Cyclopes turn up in each wave.",
                        "#Drops",
                        "Sometimes a Cyclops Eye, worth " + credits(saleValue(RPItems.CYCLOPS_EYE)) + ".")
        );
    }
}
