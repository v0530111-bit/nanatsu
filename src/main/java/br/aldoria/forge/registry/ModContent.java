package br.aldoria.forge.registry;

import br.aldoria.forge.AldoriaMod;
import br.aldoria.forge.entity.Acolyte;
import br.aldoria.forge.entity.LanceProjectile;
import br.aldoria.forge.entity.Regent;
import br.aldoria.forge.entity.Shade;
import br.aldoria.forge.item.DuskBlade;
import br.aldoria.forge.item.EclipseSeal;
import br.aldoria.forge.item.QuakeHammer;
import br.aldoria.forge.item.VesperLance;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModContent {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, AldoriaMod.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, AldoriaMod.MODID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AldoriaMod.MODID);

    public static final RegistryObject<EntityType<Shade>> SHADE = ENTITIES.register("sombra",
            () -> EntityType.Builder.of(Shade::new, MobCategory.MONSTER).sized(0.6f, 1.95f).build("sombra"));
    public static final RegistryObject<EntityType<Acolyte>> ACOLYTE = ENTITIES.register("acolito",
            () -> EntityType.Builder.of(Acolyte::new, MobCategory.MONSTER).sized(0.6f, 1.95f).build("acolito"));
    public static final RegistryObject<EntityType<Regent>> REGENT = ENTITIES.register("regente",
            () -> EntityType.Builder.of(Regent::new, MobCategory.MONSTER).sized(1.0f, 3.2f).fireImmune()
                    .clientTrackingRange(10).build("regente"));
    public static final RegistryObject<EntityType<LanceProjectile>> LANCE = ENTITIES.register("lanca_voadora",
            () -> EntityType.Builder.<LanceProjectile>of(LanceProjectile::new, MobCategory.MISC).sized(0.6f, 0.6f)
                    .clientTrackingRange(8).updateInterval(1).noSave().build("lanca_voadora"));

    public static final RegistryObject<Item> VESPER = ITEMS.register("vesper",
            () -> new VesperLance(new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> BLADE = ITEMS.register("lamina_crepusculo",
            () -> new DuskBlade(new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> HAMMER = ITEMS.register("martelo_abalo",
            () -> new QuakeHammer(new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> SEAL = ITEMS.register("selo_eclipse",
            () -> new EclipseSeal(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> FRAGMENT = ITEMS.register("fragmento_eclipse",
            () -> new Item(new Item.Properties().rarity(Rarity.EPIC).fireResistant()));
    private static final RegistryObject<Item> SHADE_EGG = ITEMS.register("ovo_sombra",
            () -> new ForgeSpawnEggItem(SHADE, 0x1B1426, 0x9B5CFF, new Item.Properties()));
    private static final RegistryObject<Item> ACOLYTE_EGG = ITEMS.register("ovo_acolito",
            () -> new ForgeSpawnEggItem(ACOLYTE, 0x3A1220, 0xFF6A4A, new Item.Properties()));

    static {
        TABS.register("aldoria", () -> CreativeModeTab.builder()
                .title(Component.translatable("aldoria.menu.title"))
                .icon(() -> new ItemStack(VESPER.get()))
                .displayItems((params, out) -> ITEMS.getEntries().forEach(item -> out.accept(item.get())))
                .build());
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        ENTITIES.register(bus);
        TABS.register(bus);
    }
}
