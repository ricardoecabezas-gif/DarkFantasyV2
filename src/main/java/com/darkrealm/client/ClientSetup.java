package com.darkrealm.client;

import com.darkrealm.DarkRealm;
import com.darkrealm.ModEntities;
import com.darkrealm.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DarkRealm.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    private static ResourceLocation tex(String name) {
        return new ResourceLocation(DarkRealm.MODID, "textures/entity/" + name + ".png");
    }

    // Skins por rol de la realeza: [rol][skin]
    private static final ResourceLocation[][] ROYALS = {
            {tex("king"), tex("king_2")},
            {tex("queen"), tex("queen_2")},
            {tex("princess"), tex("princess_2")},
            {tex("prince"), tex("prince_2")}
    };
    private static final ResourceLocation[] WIZARDS = {tex("wizard"), tex("wizard_2")};
    private static final ResourceLocation[] KNIGHTS = {tex("royal_knight"), tex("royal_knight_2")};
    private static final ResourceLocation[] DARK_KNIGHTS = {tex("dark_knight"), tex("dark_knight_2"), tex("fallen_knight")};
    private static final ResourceLocation[] DARK_WIZARDS = {tex("dark_wizard"), tex("dark_wizard_2"), tex("dark_wizard_3"), tex("dark_wizard_4")};

    private static ResourceLocation pick(ResourceLocation[] arr, int i) {
        return arr[Math.floorMod(i, arr.length)];
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers e) {
        ResourceLocation darkSkeleton = tex("dark_skeleton");
        ResourceLocation skeletonMage = tex("skeleton_mage");
        ResourceLocation frozenZombie = tex("frozen_zombie");

        e.registerEntityRenderer(ModEntities.WIZARD.get(), ctx -> new NpcRenderer<WizardEntity>(ctx, en -> pick(WIZARDS, en.getSkin())));
        e.registerEntityRenderer(ModEntities.ROYAL_KNIGHT.get(), ctx -> new NpcRenderer<RoyalKnightEntity>(ctx, en -> pick(KNIGHTS, en.getSkin())));
        e.registerEntityRenderer(ModEntities.DARK_KNIGHT.get(), ctx -> new NpcRenderer<DarkKnightEntity>(ctx, en -> pick(DARK_KNIGHTS, en.getSkin())));
        // Mago Oscuro 3 tiene brazos finos (slim)
        e.registerEntityRenderer(ModEntities.DARK_WIZARD.get(), ctx -> new NpcRenderer<DarkWizardEntity>(ctx,
                en -> pick(DARK_WIZARDS, en.getSkin()), en -> Math.floorMod(en.getSkin(), DARK_WIZARDS.length) == 2, DarkHumanoidModel.Style.CASTER));
        // Reina y princesas tienen brazos finos (slim)
        e.registerEntityRenderer(ModEntities.ROYAL_NPC.get(), ctx -> new NpcRenderer<RoyalNpcEntity>(ctx,
                en -> pick(ROYALS[en.getVariant()], en.getSkin()), en -> en.getVariant() == 1 || en.getVariant() == 2, DarkHumanoidModel.Style.NORMAL));
        e.registerEntityRenderer(ModEntities.DARK_SKELETON.get(), ctx -> new NpcRenderer<DarkSkeletonEntity>(ctx,
                en -> darkSkeleton, en -> false, DarkHumanoidModel.Style.ARCHER));
        e.registerEntityRenderer(ModEntities.SKELETON_MAGE.get(), ctx -> new NpcRenderer<SkeletonMageEntity>(ctx,
                en -> skeletonMage, en -> false, DarkHumanoidModel.Style.CASTER));
        e.registerEntityRenderer(ModEntities.FROZEN_ZOMBIE.get(), ctx -> new NpcRenderer<FrozenZombieEntity>(ctx,
                en -> frozenZombie, en -> false, DarkHumanoidModel.Style.ZOMBIE));
        e.registerEntityRenderer(ModEntities.FROST_KING.get(), FrostKingRenderer::new);
    }

    /** Sustituye los efectos del Overworld para poder teñir de rojo la iluminación durante la luna de sangre. */
    @SubscribeEvent
    public static void registerDimensionEffects(RegisterDimensionSpecialEffectsEvent e) {
        e.register(BuiltinDimensionTypes.OVERWORLD_EFFECTS, new BloodMoonSkyEffects());
    }
}
