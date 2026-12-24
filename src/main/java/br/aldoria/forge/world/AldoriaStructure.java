package br.aldoria.forge.world;

import br.aldoria.core.HeroType;
import br.aldoria.forge.entity.Hero;
import br.aldoria.forge.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Construções do mundo, montadas bloco a bloco. */
public final class AldoriaStructure extends Feature<NoneFeatureConfiguration> {
    public enum Kind {
        TOWER("torre", 3), CASTLE("castelo", 7), SHRINE("santuario", 6), DUNGEON("masmorra", 5), VILLAGE("vila", 13), SPIKES("espinhos_abismo", 2), GROVE("bosque_veu", 3);

        public final String id;
        public final int radius;

        Kind(String id, int radius) {
            this.id = id;
            this.radius = radius;
        }
    }

    private final Kind kind;

    public AldoriaStructure(Kind kind) {
        super(NoneFeatureConfiguration.CODEC);
        this.kind = kind;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos o = context.origin();
        if (!flat(level, o)) return false;
        switch (kind) {
            case TOWER -> tower(level, o, context.random());
            case CASTLE -> castle(level, o, context.random());
            case SHRINE -> shrine(level, o, context.random());
            case DUNGEON -> dungeon(level, o, context.random());
            case VILLAGE -> village(level, o, context.random());
            case SPIKES -> spikes(level, o, context.random());
            case GROVE -> grove(level, o, context.random());
        }
        return true;
    }

    private static void house(WorldGenLevel level, BlockPos o, Block roof, RandomSource random) {
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                set(level, o.offset(x, -1, z), Blocks.SPRUCE_PLANKS);
                boolean edge = Math.abs(x) == 3 || Math.abs(z) == 3;
                if (!edge) continue;
                for (int y = 0; y < 4; y++) {
                    boolean corner = Math.abs(x) == 3 && Math.abs(z) == 3;
                    boolean door = z == -3 && x == 0 && y < 2;
                    boolean window = y == 1 && !corner && (x == 0 || z == 0 || Math.abs(x) == 2 && z == -3);
                    set(level, o.offset(x, y, z), door ? Blocks.AIR : corner ? Blocks.STRIPPED_SPRUCE_LOG
                            : window ? Blocks.GLASS_PANE : y == 0 ? Blocks.COBBLESTONE : Blocks.WHITE_TERRACOTTA);
                }
            }
        }
        for (int layer = 0; layer < 5; layer++) {
            for (int x = -4 + layer; x <= 4 - layer; x++) {
                for (int z = -4 + layer; z <= 4 - layer; z++) set(level, o.offset(x, 4 + layer, z), roof);
            }
        }
        lantern(level, o.offset(0, 3, 0), true);
        set(level, o.offset(-2, 0, 2), Blocks.CRAFTING_TABLE);
        set(level, o.offset(-1, 0, 2), Blocks.BOOKSHELF);
        chest(level, o.offset(2, 0, 2), random, Items.BREAD, Items.APPLE, Items.EMERALD);
    }

    private static void village(WorldGenLevel level, BlockPos o, RandomSource random) {
        base(level, o, 13, 11, Blocks.GRASS_BLOCK);
        for (int i = -13; i <= 13; i++) {          // ruas em cruz
            for (int j = -1; j <= 1; j++) {
                set(level, o.offset(i, -1, j), Blocks.DIRT_PATH);
                set(level, o.offset(j, -1, i), Blocks.DIRT_PATH);
            }
        }
        Block[] roofs = {Blocks.RED_NETHER_BRICKS, Blocks.DARK_PRISMARINE, Blocks.DARK_OAK_PLANKS, Blocks.BRICKS};
        int n = 0;
        for (int x = -8; x <= 8; x += 16) {
            for (int z = -8; z <= 8; z += 16) house(level, o.offset(x, 0, z), roofs[n++], random);
        }
        for (int x = -2; x <= 2; x++) {            // poço
            for (int z = -2; z <= 2; z++) {
                boolean rim = Math.abs(x) == 2 || Math.abs(z) == 2;
                set(level, o.offset(x, -1, z), rim ? Blocks.STONE_BRICKS : Blocks.WATER);
                if (rim) set(level, o.offset(x, 0, z), Blocks.STONE_BRICK_SLAB);
                set(level, o.offset(x, 3, z), Blocks.SPRUCE_SLAB);
            }
        }
        for (int x = -2; x <= 2; x += 4) {
            for (int z = -2; z <= 2; z += 4) for (int y = 0; y < 3; y++) set(level, o.offset(x, y, z), Blocks.SPRUCE_FENCE);
        }
        for (int[] post : new int[][] {{-3, -7}, {3, 7}, {-7, 3}, {7, -3}}) {
            for (int y = 0; y < 3; y++) set(level, o.offset(post[0], y, post[1]), Blocks.SPRUCE_FENCE);
            lantern(level, o.offset(post[0], 3, post[1]), false);
        }
        for (int i = 3; i <= 11; i += 2) {
            set(level, o.offset(i, 0, 2), i % 4 == 1 ? Blocks.POPPY : Blocks.DANDELION);
            set(level, o.offset(-i, 0, -2), i % 4 == 1 ? Blocks.CORNFLOWER : Blocks.OXEYE_DAISY);
        }
        for (int i = 0; i < 4; i++) {
            var villager = net.minecraft.world.entity.EntityType.VILLAGER.create(level.getLevel());
            if (villager == null) continue;
            villager.setPersistenceRequired();
            villager.moveTo(o.getX() + (i % 2 == 0 ? 4.5 : -3.5), o.getY(), o.getZ() + (i < 2 ? 0.5 : -0.5), 0, 0);
            level.addFreshEntity(villager);
        }
        hero(level, o.offset(0, 0, -5), random.nextBoolean() ? HeroType.TOBIAS : HeroType.LIRI);
    }

    /** Agulhas de rocha negra do Abismo. */
    private static void spikes(WorldGenLevel level, BlockPos o, RandomSource random) {
        int height = 4 + random.nextInt(10);
        for (int y = -2; y < height; y++) {
            int r = y < height / 3 ? 1 : 0;
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    if (Math.abs(x) + Math.abs(z) <= 1 || y < 1) {
                        set(level, o.offset(x, y, z), random.nextInt(9) == 0 ? Blocks.CRYING_OBSIDIAN : Blocks.BLACKSTONE);
                    }
                }
            }
        }
        set(level, o.offset(0, height, 0), random.nextBoolean() ? Blocks.SHROOMLIGHT : Blocks.CRYING_OBSIDIAN);
        for (int i = 0; i < 5; i++) {
            BlockPos fire = o.offset(random.nextInt(7) - 3, -1, random.nextInt(7) - 3);
            if (!level.getBlockState(fire).isSolidRender(level, fire) || !level.isEmptyBlock(fire.above())) continue;
            set(level, fire, Blocks.SOUL_SOIL);
            set(level, fire.above(), Blocks.SOUL_FIRE);
        }
    }

    /** Cogumelos luminosos gigantes e cristais do Véu. */
    private static void grove(WorldGenLevel level, BlockPos o, RandomSource random) {
        int height = 5 + random.nextInt(6);
        Block cap = random.nextBoolean() ? Blocks.MAGENTA_STAINED_GLASS : Blocks.LIGHT_BLUE_STAINED_GLASS;
        for (int y = 0; y < height; y++) set(level, o.above(y), Blocks.MUSHROOM_STEM);
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                int d = x * x + z * z;
                if (d > 11) continue;
                set(level, o.offset(x, height + (d <= 4 ? 1 : 0), z), cap);
                if (d <= 1) set(level, o.offset(x, height, z), Blocks.SEA_LANTERN);
            }
        }
        for (int i = 0; i < 4; i++) {
            BlockPos at = o.offset(random.nextInt(7) - 3, -1, random.nextInt(7) - 3);
            if (!level.getBlockState(at).isSolidRender(level, at) || !level.isEmptyBlock(at.above())) continue;
            set(level, at, Blocks.AMETHYST_BLOCK);
            set(level, at.above(), Blocks.AMETHYST_CLUSTER);
        }
    }

    /** Só constrói em terreno firme e quase plano. */
    private boolean flat(WorldGenLevel level, BlockPos o) {
        int r = kind.radius;
        for (int[] c : new int[][] {{0, 0}, {r, r}, {-r, r}, {r, -r}, {-r, -r}}) {
            BlockPos ground = o.offset(c[0], -1, c[1]);
            boolean solid = false;
            for (int d = 0; d <= 2 && !solid; d++) {
                BlockState state = level.getBlockState(ground.below(d));
                solid = state.getFluidState().isEmpty() && state.isSolidRender(level, ground.below(d));
            }
            if (!solid || !level.getBlockState(o.offset(c[0], 3, c[1])).getFluidState().isEmpty()) return false;
        }
        return true;
    }

    private static void set(WorldGenLevel level, BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), 2);
    }

    private static Block stone(RandomSource random) {
        int i = random.nextInt(10);
        return i < 2 ? Blocks.MOSSY_STONE_BRICKS : i < 3 ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS;
    }

    /** Piso, fundação e espaço livre acima. */
    private static void base(WorldGenLevel level, BlockPos o, int r, int height, Block floor) {
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                set(level, o.offset(x, -1, z), floor);
                for (int y = -4; y < -1; y++) set(level, o.offset(x, y, z), Blocks.COBBLESTONE);
                for (int y = 0; y < height; y++) set(level, o.offset(x, y, z), Blocks.AIR);
            }
        }
    }

    private static void lantern(WorldGenLevel level, BlockPos pos, boolean hanging) {
        level.setBlock(pos, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, hanging), 2);
    }

    private static void chest(WorldGenLevel level, BlockPos pos, RandomSource random, Item... items) {
        set(level, pos, Blocks.CHEST);
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
            for (Item item : items) {
                chest.setItem(random.nextInt(27), new ItemStack(item, item.getMaxStackSize() > 1 ? 1 + random.nextInt(4) : 1));
            }
        }
    }

    private static void hero(WorldGenLevel level, BlockPos pos, HeroType type) {
        Hero hero = ModContent.HERO.get().create(level.getLevel());
        if (hero == null) return;
        hero.setHeroType(type);
        hero.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 180, 0);
        hero.restrictTo(pos, 6);
        level.addFreshEntity(hero);
    }

    /** Torre redonda com telhado azul; a porta fica ao norte. */
    private static void turret(WorldGenLevel level, BlockPos o, int r, int height, Block roof, RandomSource random) {
        for (int y = 0; y < height; y++) {
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    boolean edge = Math.abs(x) == r || Math.abs(z) == r;
                    if (!edge || Math.abs(x) == r && Math.abs(z) == r) continue;
                    boolean door = z == -r && x == 0 && y < 3;
                    boolean window = y % 4 == 3 && (x == 0 || z == 0);
                    set(level, o.offset(x, y, z), door ? Blocks.AIR : window ? Blocks.PURPLE_STAINED_GLASS : stone(random));
                }
            }
        }
        for (int layer = 0; layer <= r + 1; layer++) {
            int size = r + 1 - layer;
            for (int x = -size; x <= size; x++) {
                for (int z = -size; z <= size; z++) set(level, o.offset(x, height + layer, z), roof);
            }
        }
        set(level, o.offset(0, height + r + 2, 0), Blocks.STONE_BRICK_WALL);
        lantern(level, o.offset(0, height + r + 3, 0), false);
        lantern(level, o.offset(0, height - 1, 0), true);
    }

    private static void tower(WorldGenLevel level, BlockPos o, RandomSource random) {
        base(level, o, 3, 14, Blocks.STONE_BRICKS);
        turret(level, o, 3, 9, Blocks.DARK_OAK_PLANKS, random);
        chest(level, o.offset(2, 0, 2), random, Items.BREAD, Items.IRON_INGOT, Items.AMETHYST_SHARD);
        hero(level, o, random.nextBoolean() ? HeroType.TOBIAS : HeroType.SEFA);
    }

    private static void castle(WorldGenLevel level, BlockPos o, RandomSource random) {
        base(level, o, 7, 14, Blocks.STONE_BRICKS);
        for (int i = -7; i <= 7; i++) {
            for (int[] p : new int[][] {{i, -7}, {i, 7}, {-7, i}, {7, i}}) {
                for (int y = 0; y < 5; y++) {
                    boolean gate = p[1] == -7 && Math.abs(p[0]) <= 1 && y < 4;
                    set(level, o.offset(p[0], y, p[1]), gate ? Blocks.AIR : stone(random));
                }
                if (Math.floorMod(i, 2) == 0) set(level, o.offset(p[0], 5, p[1]), Blocks.STONE_BRICK_WALL);
            }
        }
        for (int x = -4; x <= 4; x += 8) {       // estandartes ao lado do portão
            for (int y = 1; y <= 4; y++) set(level, o.offset(x, y, -7), y == 3 ? Blocks.YELLOW_WOOL : Blocks.BLUE_WOOL);
        }
        for (int x = -2; x <= 2; x += 4) {       // postes de luz na entrada
            set(level, o.offset(x, -1, -9), Blocks.STONE_BRICKS);
            set(level, o.offset(x, 0, -9), Blocks.STONE_BRICK_WALL);
            set(level, o.offset(x, 1, -9), Blocks.STONE_BRICK_WALL);
            lantern(level, o.offset(x, 2, -9), false);
        }
        for (int i = 3; i <= 6; i++) {           // canteiros
            for (int x : new int[] {-i, i}) {
                set(level, o.offset(x, -1, -8), Blocks.MOSS_BLOCK);
                set(level, o.offset(x, 0, -8), i % 2 == 0 ? Blocks.POPPY : Blocks.CORNFLOWER);
            }
        }
        for (int x = -6; x <= 6; x += 12) {
            for (int z = -6; z <= 6; z += 12) turret(level, o.offset(x, 0, z), 1, 8, Blocks.RED_NETHER_BRICKS, random);
        }
        for (int x = -1; x <= 1; x++) {
            for (int z = -7; z <= 2; z++) set(level, o.offset(x, -1, z), Blocks.POLISHED_ANDESITE);
            set(level, o.offset(x, 0, 2), Blocks.RED_CARPET);
        }
        for (int x = -3; x <= 3; x += 6) {
            for (int y = 0; y < 4; y++) set(level, o.offset(x, y, 4), Blocks.CHISELED_STONE_BRICKS);
            lantern(level, o.offset(x, 4, 4), false);
        }
        for (int x = -2; x <= 2; x++) for (int y = 0; y < 5; y++) set(level, o.offset(x, y, 5), y > 0 && Math.abs(x) < 2
                ? Blocks.BLUE_WOOL : stone(random));
        set(level, o.offset(0, 3, 5), Blocks.GOLD_BLOCK);
        chest(level, o.offset(-4, 0, 4), random, Items.DIAMOND, Items.GOLD_INGOT, Items.GOLDEN_APPLE);
        chest(level, o.offset(4, 0, 4), random, Items.IRON_INGOT, Items.ARROW, Items.COOKED_BEEF);
        hero(level, o.offset(0, 0, 3), HeroType.ISAURA);
        hero(level, o.offset(3, 0, -3), HeroType.BORUN);
    }

    private static void shrine(WorldGenLevel level, BlockPos o, RandomSource random) {
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 6.3) continue;
                set(level, o.offset(x, -1, z), d > 5.2 ? Blocks.CRYING_OBSIDIAN
                        : d > 2.5 && d < 3.4 ? Blocks.AMETHYST_BLOCK : Blocks.POLISHED_BLACKSTONE_BRICKS);
                for (int y = 0; y < 8; y++) set(level, o.offset(x, y, z), Blocks.AIR);
            }
        }
        for (int i = 0; i < 8; i++) {
            int x = (int) Math.round(Math.cos(i * Math.PI / 4) * 5), z = (int) Math.round(Math.sin(i * Math.PI / 4) * 5);
            int h = 3 + i % 2 * 2;
            for (int y = 0; y < h; y++) set(level, o.offset(x, y, z), Blocks.POLISHED_BLACKSTONE_BRICKS);
            set(level, o.offset(x, h, z), Blocks.CRYING_OBSIDIAN);
            set(level, o.offset(x, h + 1, z), Blocks.SOUL_LANTERN);
        }
        set(level, o, Blocks.CHISELED_POLISHED_BLACKSTONE);
        chest(level, o.above(), random, ModContent.SEAL.get(), Items.AMETHYST_SHARD, Items.GOLD_INGOT);
        hero(level, o.offset(0, 0, -3), HeroType.VHAROK);
    }

    /** Entrada na superfície e sala subterrânea ao sul. */
    private static void dungeon(WorldGenLevel level, BlockPos o, RandomSource random) {
        for (int step = 0; step < 7; step++) {
            for (int x = -2; x <= 2; x++) {
                BlockPos p = o.offset(x, -step - 1, step - 5);
                for (int y = 0; y <= 3; y++) set(level, p.above(y), Math.abs(x) == 2 ? Blocks.DEEPSLATE_BRICKS : Blocks.AIR);
                set(level, p.below(), Blocks.DEEPSLATE_TILES);
            }
        }
        BlockPos room = o.offset(0, -8, 6);
        for (int x = -5; x <= 5; x++) {
            for (int z = -4; z <= 4; z++) {
                for (int y = -1; y <= 5; y++) {
                    boolean shell = Math.abs(x) == 5 || Math.abs(z) == 4 || y == -1 || y == 5;
                    boolean door = z == -4 && Math.abs(x) <= 1 && y >= 0 && y <= 2;
                    set(level, room.offset(x, y, z), shell && !door ? Blocks.DEEPSLATE_BRICKS : Blocks.AIR);
                }
            }
        }
        for (int x = -3; x <= 3; x += 6) {
            for (int z = -2; z <= 2; z += 4) lantern(level, room.offset(x, 4, z), true);
        }
        for (int x = -5; x <= 5; x++) if (Math.abs(x) == 2) for (int y = -1; y < 2; y++)
            set(level, o.offset(x, y, -5), Blocks.DEEPSLATE_BRICK_WALL);
        chest(level, room.offset(0, 0, 3), random, Items.DIAMOND, Items.EMERALD, ModContent.SEAL.get(), Items.GOLD_INGOT);
        hero(level, room.offset(-3, 0, 2), random.nextBoolean() ? HeroType.NAYELI : HeroType.LIRI);
        for (int x = -2; x <= 2; x += 4) {
            var shade = ModContent.SHADE.get().create(level.getLevel());
            if (shade == null) continue;
            shade.setPersistenceRequired();
            shade.moveTo(room.getX() + x + 0.5, room.getY(), room.getZ() + 0.5, 180, 0);
            level.addFreshEntity(shade);
        }
    }
}
