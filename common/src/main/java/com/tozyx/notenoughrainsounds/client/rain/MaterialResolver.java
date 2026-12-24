package com.tozyx.notenoughrainsounds.client.rain;

import com.tozyx.notenoughrainsounds.client.config.BlockSelector;
import com.tozyx.notenoughrainsounds.client.config.SoundConfig;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.GlazedTerracottaBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.state.BlockState;

public final class MaterialResolver {
    private final SoundConfig.Rain config;
    private final List<Rule> overrides = new ArrayList<>();
    private final Map<RainMaterial, List<BlockSelector>> exclusions = new EnumMap<>(RainMaterial.class);
    private final List<BlockSelector> dripExclusions;

    public MaterialResolver(SoundConfig.Rain config) {
        this.config = config;
        for (SoundConfig.Override override : config.overrides) {
            overrides.add(new Rule(BlockSelector.parse(override.match), RainMaterial.byId(override.material)));
        }
        // Exact IDs precede tags. Stable order resolves ties in the same layer.
        overrides.sort(java.util.Comparator.comparing(rule -> rule.selector.tag()));
        for (RainMaterial material : RainMaterial.values()) {
            if (material != RainMaterial.VANILLA) {
                exclusions.put(material, config.materials.get(material.id()).exclude.stream().map(BlockSelector::parse).toList());
            }
        }
        dripExclusions = config.plantDrips.exclude.stream().map(BlockSelector::parse).toList();
    }

    public Match resolve(BlockState state, boolean waterSurface) {
        RainMaterial material = classify(state, waterSurface);
        // Once classified, an exclusion must not silently reclassify the block.
        boolean enabled = material != RainMaterial.VANILLA && config.enabled
                && config.materials.get(material.id()).enabled
                && exclusions.get(material).stream().noneMatch(selector -> selector.matches(state));
        boolean plantDrips = !waterSurface && supportsPlantDrips(state) && config.enabled
                && config.plantDrips.enabled && dripExclusions.stream().noneMatch(selector -> selector.matches(state));
        return new Match(material, enabled, plantDrips);
    }

    private RainMaterial classify(BlockState state, boolean waterSurface) {
        for (Rule rule : overrides) {
            if (rule.selector.matches(state)) return rule.material;
        }
        if (state.is(Blocks.BIG_DRIPLEAF) || state.is(Blocks.SMALL_DRIPLEAF)
                || state.is(Blocks.LILY_PAD) || state.is(Blocks.SEAGRASS) || state.is(Blocks.TALL_SEAGRASS)
                || state.is(Blocks.KELP) || state.is(Blocks.KELP_PLANT)) return RainMaterial.AQUATIC_PLANT;
        if (waterSurface) return RainMaterial.WATER;
        if (state.getFluidState().is(FluidTags.LAVA) || state.is(Blocks.MAGMA_BLOCK)
                || CampfireBlock.isLitCampfire(state)) return RainMaterial.VANILLA;
        if (state.is(BlockTags.LEAVES)) return RainMaterial.FOLIAGE;
        // Compare registry keys so classification also works before datapack values are resolved.
        ResourceKey<BlockSoundSet> sound = state.getSounds().orElse(null);
        if (is(sound, BlockSoundSets.BAMBOO, BlockSoundSets.BAMBOO_SAPLING, BlockSoundSets.BAMBOO_WOOD, BlockSoundSets.BAMBOO_WOOD_HANGING_SIGN)
                || state.is(Blocks.BAMBOO_SIGN) || state.is(Blocks.BAMBOO_WALL_SIGN)) return RainMaterial.BAMBOO;
        if (state.is(BlockTags.PLANKS) || state.is(BlockTags.LOGS) || state.is(BlockTags.ALL_SIGNS)) return RainMaterial.WOOD;
        if (state.is(BlockTags.WOOL) || state.is(BlockTags.WOOL_CARPETS) || state.is(BlockTags.SNOW)) return RainMaterial.SOFT;
        if (state.is(BlockTags.TERRACOTTA) || state.is(Blocks.TERRACOTTA) || state.getBlock() instanceof GlazedTerracottaBlock
                || state.is(Blocks.BRICKS) || state.is(Blocks.BRICK_SLAB)
                || state.is(Blocks.BRICK_STAIRS) || state.is(Blocks.BRICK_WALL)) return RainMaterial.CERAMIC;
        // Several soil blocks share vanilla's GRAVEL sound set with actual gravel.
        if (state.is(BlockTags.DIRT) || state.is(Blocks.DIRT) || state.is(Blocks.COARSE_DIRT)
                || state.is(Blocks.ROOTED_DIRT) || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.PODZOL)
                || state.is(Blocks.DIRT_PATH) || state.is(Blocks.FARMLAND)) return RainMaterial.GROUND;
        if (is(sound, BlockSoundSets.WOOD, BlockSoundSets.NETHER_WOOD, BlockSoundSets.CHERRY_WOOD,
                BlockSoundSets.STEM, BlockSoundSets.SCAFFOLDING, BlockSoundSets.CHISELED_BOOKSHELF)) return RainMaterial.WOOD;
        if (is(sound, BlockSoundSets.METAL, BlockSoundSets.IRON, BlockSoundSets.ANVIL, BlockSoundSets.COPPER, BlockSoundSets.COPPER_BULB,
                BlockSoundSets.COPPER_GRATE, BlockSoundSets.NETHERITE_BLOCK, BlockSoundSets.CHAIN,
                BlockSoundSets.LANTERN, BlockSoundSets.HEAVY_CORE, BlockSoundSets.SPAWNER)) return RainMaterial.METAL;
        if (is(sound, BlockSoundSets.GLASS, BlockSoundSets.AMETHYST_BLOCK, BlockSoundSets.AMETHYST_CLUSTER,
                BlockSoundSets.SMALL_AMETHYST_BUD, BlockSoundSets.MEDIUM_AMETHYST_BUD, BlockSoundSets.LARGE_AMETHYST_BUD)) return RainMaterial.GLASS;
        if (is(sound, BlockSoundSets.BIG_DRIPLEAF, BlockSoundSets.SMALL_DRIPLEAF, BlockSoundSets.AZALEA_LEAVES,
                BlockSoundSets.CHERRY_LEAVES, BlockSoundSets.LILY_PAD, BlockSoundSets.VINE)) return RainMaterial.FOLIAGE;
        if (is(sound, BlockSoundSets.GRASS, BlockSoundSets.WET_GRASS, BlockSoundSets.MUD, BlockSoundSets.PACKED_MUD,
                BlockSoundSets.ROOTED_DIRT, BlockSoundSets.MOSS, BlockSoundSets.MOSS_CARPET, BlockSoundSets.SOUL_SOIL)) return RainMaterial.GROUND;
        if (is(sound, BlockSoundSets.SAND, BlockSoundSets.GRAVEL, BlockSoundSets.SOUL_SAND,
                BlockSoundSets.SUSPICIOUS_SAND, BlockSoundSets.SUSPICIOUS_GRAVEL)) return RainMaterial.GRANULAR;
        if (is(sound, BlockSoundSets.WOOL, BlockSoundSets.SNOW, BlockSoundSets.POWDER_SNOW, BlockSoundSets.SPONGE,
                BlockSoundSets.WET_SPONGE)) return RainMaterial.SOFT;
        if (is(sound, BlockSoundSets.DECORATED_POT, BlockSoundSets.DECORATED_POT_CRACKED, BlockSoundSets.MUD_BRICKS)) return RainMaterial.CERAMIC;
        if (is(sound, BlockSoundSets.STONE, BlockSoundSets.DEEPSLATE, BlockSoundSets.DEEPSLATE_BRICKS,
                BlockSoundSets.DEEPSLATE_TILES, BlockSoundSets.POLISHED_DEEPSLATE, BlockSoundSets.TUFF,
                BlockSoundSets.TUFF_BRICKS, BlockSoundSets.POLISHED_TUFF, BlockSoundSets.CALCITE,
                BlockSoundSets.BASALT, BlockSoundSets.DRIPSTONE_BLOCK)) return RainMaterial.STONE;
        return RainMaterial.VANILLA;
    }

    public static boolean supportsPlantDrips(BlockState state) {
        return state.is(BlockTags.LEAVES) || state.is(Blocks.BIG_DRIPLEAF) || state.is(Blocks.SMALL_DRIPLEAF);
    }

    @SafeVarargs
    private static boolean is(ResourceKey<BlockSoundSet> actual, ResourceKey<BlockSoundSet>... candidates) {
        for (ResourceKey<BlockSoundSet> candidate : candidates) if (candidate.equals(actual)) return true;
        return false;
    }

    private record Rule(BlockSelector selector, RainMaterial material) {}
    public record Match(RainMaterial material, boolean enhanced, boolean plantDrips) {}
}
