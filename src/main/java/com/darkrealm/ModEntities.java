package com.darkrealm;

import com.darkrealm.entity.*;
import com.darkrealm.item.LoreItem;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, DarkRealm.MODID);
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, DarkRealm.MODID);

    public static final RegistryObject<EntityType<WizardEntity>> WIZARD = ENTITIES.register("wizard",
            () -> EntityType.Builder.of(WizardEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F).clientTrackingRange(10).build("wizard"));

    public static final RegistryObject<EntityType<RoyalNpcEntity>> ROYAL_NPC = ENTITIES.register("royal_npc",
            () -> EntityType.Builder.of(RoyalNpcEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F).clientTrackingRange(10).build("royal_npc"));

    public static final RegistryObject<EntityType<RoyalKnightEntity>> ROYAL_KNIGHT = ENTITIES.register("royal_knight",
            () -> EntityType.Builder.of(RoyalKnightEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F).clientTrackingRange(10).build("royal_knight"));

    public static final RegistryObject<EntityType<DarkKnightEntity>> DARK_KNIGHT = ENTITIES.register("dark_knight",
            () -> EntityType.Builder.of(DarkKnightEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).clientTrackingRange(10).build("dark_knight"));

    public static final RegistryObject<EntityType<DarkWizardEntity>> DARK_WIZARD = ENTITIES.register("dark_wizard",
            () -> EntityType.Builder.of(DarkWizardEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).clientTrackingRange(10).build("dark_wizard"));

    public static final RegistryObject<EntityType<DarkSkeletonEntity>> DARK_SKELETON = ENTITIES.register("dark_skeleton",
            () -> EntityType.Builder.of(DarkSkeletonEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.99F).clientTrackingRange(8).build("dark_skeleton"));

    public static final RegistryObject<EntityType<SkeletonMageEntity>> SKELETON_MAGE = ENTITIES.register("skeleton_mage",
            () -> EntityType.Builder.of(SkeletonMageEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.99F).clientTrackingRange(10).build("skeleton_mage"));

    public static final RegistryObject<EntityType<FrozenZombieEntity>> FROZEN_ZOMBIE = ENTITIES.register("frozen_zombie",
            () -> EntityType.Builder.<FrozenZombieEntity>of(FrozenZombieEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).clientTrackingRange(8).build("frozen_zombie"));

    public static final RegistryObject<EntityType<FrostKingEntity>> FROST_KING = ENTITIES.register("frost_king",
            () -> EntityType.Builder.of(FrostKingEntity::new, MobCategory.MONSTER)
                    .sized(0.8F, 2.6F).clientTrackingRange(12).build("frost_king"));

    // Objetos
    public static final RegistryObject<Item> FROST_CROWN = ITEMS.register("frost_crown",
            () -> new LoreItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant(), true, "item.darkrealm.frost_crown.lore"));
    public static final RegistryObject<Item> ETERNAL_FROST = ITEMS.register("eternal_frost",
            () -> new LoreItem(new Item.Properties().rarity(Rarity.RARE), false, "item.darkrealm.eternal_frost.lore"));

    // Spawn eggs
    public static final RegistryObject<Item> WIZARD_EGG = ITEMS.register("wizard_spawn_egg",
            () -> new ForgeSpawnEggItem(WIZARD, 0x1B2A8A, 0xD4AF37, new Item.Properties()));
    public static final RegistryObject<Item> ROYAL_NPC_EGG = ITEMS.register("royal_npc_spawn_egg",
            () -> new ForgeSpawnEggItem(ROYAL_NPC, 0x6A1B9A, 0xFFD700, new Item.Properties()));
    public static final RegistryObject<Item> ROYAL_KNIGHT_EGG = ITEMS.register("royal_knight_spawn_egg",
            () -> new ForgeSpawnEggItem(ROYAL_KNIGHT, 0x9AA3B0, 0x1E3A8A, new Item.Properties()));
    public static final RegistryObject<Item> DARK_KNIGHT_EGG = ITEMS.register("dark_knight_spawn_egg",
            () -> new ForgeSpawnEggItem(DARK_KNIGHT, 0x14141C, 0x8B0000, new Item.Properties()));
    public static final RegistryObject<Item> DARK_WIZARD_EGG = ITEMS.register("dark_wizard_spawn_egg",
            () -> new ForgeSpawnEggItem(DARK_WIZARD, 0x2A0A3A, 0xB000FF, new Item.Properties()));
    public static final RegistryObject<Item> DARK_SKELETON_EGG = ITEMS.register("dark_skeleton_spawn_egg",
            () -> new ForgeSpawnEggItem(DARK_SKELETON, 0x3A3540, 0xFF2020, new Item.Properties()));
    public static final RegistryObject<Item> SKELETON_MAGE_EGG = ITEMS.register("skeleton_mage_spawn_egg",
            () -> new ForgeSpawnEggItem(SKELETON_MAGE, 0x1C1A24, 0x2FD5E0, new Item.Properties()));
    public static final RegistryObject<Item> FROZEN_ZOMBIE_EGG = ITEMS.register("frozen_zombie_spawn_egg",
            () -> new ForgeSpawnEggItem(FROZEN_ZOMBIE, 0x9ED8E8, 0x3F6F8F, new Item.Properties()));
    public static final RegistryObject<Item> FROST_KING_EGG = ITEMS.register("frost_king_spawn_egg",
            () -> new ForgeSpawnEggItem(FROST_KING, 0x1E3F7A, 0xBFEFFF, new Item.Properties()));

    public static void registerAttributes(EntityAttributeCreationEvent e) {
        e.put(WIZARD.get(), WizardEntity.createAttributes().build());
        e.put(ROYAL_NPC.get(), RoyalNpcEntity.createAttributes().build());
        e.put(ROYAL_KNIGHT.get(), RoyalKnightEntity.createAttributes().build());
        e.put(DARK_KNIGHT.get(), DarkKnightEntity.createAttributes().build());
        e.put(DARK_WIZARD.get(), DarkWizardEntity.createAttributes().build());
        e.put(DARK_SKELETON.get(), DarkSkeletonEntity.createAttributes().build());
        e.put(SKELETON_MAGE.get(), SkeletonMageEntity.createAttributes().build());
        e.put(FROZEN_ZOMBIE.get(), FrozenZombieEntity.createAttributes().build());
        e.put(FROST_KING.get(), FrostKingEntity.createAttributes().build());
    }

    public static void registerSpawnPlacements(SpawnPlacementRegisterEvent e) {
        e.register(WIZARD.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mob::checkMobSpawnRules, SpawnPlacementRegisterEvent.Operation.OR);
        e.register(ROYAL_NPC.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mob::checkMobSpawnRules, SpawnPlacementRegisterEvent.Operation.OR);
        e.register(ROYAL_KNIGHT.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mob::checkMobSpawnRules, SpawnPlacementRegisterEvent.Operation.OR);
        e.register(DARK_KNIGHT.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.OR);
        e.register(DARK_WIZARD.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.OR);
        e.register(DARK_SKELETON.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.OR);
        e.register(SKELETON_MAGE.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.OR);
        e.register(FROZEN_ZOMBIE.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.OR);
    }

    public static void addToCreativeTab(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            e.accept(WIZARD_EGG);
            e.accept(ROYAL_NPC_EGG);
            e.accept(ROYAL_KNIGHT_EGG);
            e.accept(DARK_KNIGHT_EGG);
            e.accept(DARK_WIZARD_EGG);
            e.accept(DARK_SKELETON_EGG);
            e.accept(SKELETON_MAGE_EGG);
            e.accept(FROZEN_ZOMBIE_EGG);
            e.accept(FROST_KING_EGG);
        }
        if (e.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            e.accept(FROST_CROWN);
            e.accept(ETERNAL_FROST);
        }
    }
}
