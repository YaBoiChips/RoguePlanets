package yaboichips.rogue_planets.core;

import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import yaboichips.rogue_planets.common.entities.goober.GooberMenu;
import yaboichips.rogue_planets.common.entities.workers.augmentor.AugmentorMenu;
import yaboichips.rogue_planets.common.entities.workers.ceo.CEOMenu;
import yaboichips.rogue_planets.common.entities.workers.forgemaster.ForgeMasterMenu;
import yaboichips.rogue_planets.common.entities.workers.mechanic.MechanicMenu;
import yaboichips.rogue_planets.common.entities.workers.merchant.MerchantMenu;
import yaboichips.rogue_planets.common.items.augments.PocketsMenu;

import static yaboichips.rogue_planets.RoguePlanets.MODID;


public class RPMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, MODID);

    public static final RegistryObject<MenuType<ForgeMasterMenu>> FORGE_MASTER_MENU = MENUS.register("forge_master_menu", () -> IForgeMenuType.create(ForgeMasterMenu::new));
    public static final RegistryObject<MenuType<MerchantMenu>> MERCHANT_MENU = MENUS.register("rp_merchant_menu", () -> IForgeMenuType.create(MerchantMenu::new));
    public static final RegistryObject<MenuType<AugmentorMenu>> AUGMENTOR_MENU = MENUS.register("augmentor_menu", () -> IForgeMenuType.create(AugmentorMenu::new));
    public static final RegistryObject<MenuType<CEOMenu>> CEO_MENU = MENUS.register("ceo_menu", () -> IForgeMenuType.create(CEOMenu::new));
    public static final RegistryObject<MenuType<PocketsMenu>> POCKETS_MENU = MENUS.register("pockets_menu", () -> IForgeMenuType.create(PocketsMenu::new));
    public static final RegistryObject<MenuType<MechanicMenu>> MECHANIC_MENU = MENUS.register("mechanic_menu", () -> IForgeMenuType.create(MechanicMenu::new));
    public static final RegistryObject<MenuType<GooberMenu>> GOOBER_MENU = MENUS.register("goober_menu", () -> IForgeMenuType.create(GooberMenu::new));
}
