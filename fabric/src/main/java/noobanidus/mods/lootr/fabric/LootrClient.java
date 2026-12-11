package noobanidus.mods.lootr.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.model.loading.v1.CustomUnbakedBlockStateModel;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import noobanidus.mods.lootr.common.api.LootrAPI;
import noobanidus.mods.lootr.common.client.block.LootrBrushableBlockRenderer;
import noobanidus.mods.lootr.common.client.block.LootrChestBlockRenderer;
import noobanidus.mods.lootr.common.client.block.LootrDecoratedPotRenderer;
import noobanidus.mods.lootr.common.client.block.LootrShulkerBoxRenderer;
import noobanidus.mods.lootr.common.client.entity.LootrChestCartRenderer;
import noobanidus.mods.lootr.common.client.entity.LootrItemFrameRenderer;
import noobanidus.mods.lootr.common.client.particle.RefreshParticle;
import noobanidus.mods.lootr.common.client.particle.UnopenedParticle;
import noobanidus.mods.lootr.common.client.select.SelectConfigType;
import noobanidus.mods.lootr.common.client.special.LootrChestSpecialRenderer;
import noobanidus.mods.lootr.common.client.special.LootrDecoratedPotSpecialRenderer;
import noobanidus.mods.lootr.common.client.special.LootrShulkerSpecialRenderer;
import noobanidus.mods.lootr.fabric.client.block.UnbakedBrushableModel;
import noobanidus.mods.lootr.fabric.client.block.UnbakedCustomModel;
import noobanidus.mods.lootr.fabric.init.ModBlockEntities;
import noobanidus.mods.lootr.fabric.init.ModEntities;
import noobanidus.mods.lootr.fabric.init.ModParticles;
import noobanidus.mods.lootr.fabric.network.LootrClientNetworkingInit;

@Environment(EnvType.CLIENT)
public class LootrClient implements ClientModInitializer {
  @Override
  public void onInitializeClient() {
    LootrClientNetworkingInit.register();

    var registry = (WritableRegistry<BlockEntityRendererProvider<?, ?>>) BuiltInClientRegistries.BLOCK_ENTITY_RENDERER;

    BlockEntityRenderers.register(registry, ModBlockEntities.CHEST, LootrChestBlockRenderer::new);
    BlockEntityRenderers.register(registry, ModBlockEntities.TRAPPED_CHEST, LootrChestBlockRenderer::new);
    BlockEntityRenderers.register(registry, ModBlockEntities.SHULKER_BOX, LootrShulkerBoxRenderer::new);
    BlockEntityRenderers.register(registry, ModBlockEntities.BRUSHABLE_BLOCK, LootrBrushableBlockRenderer::new);
    BlockEntityRenderers.register(registry, ModBlockEntities.DECORATED_POT, LootrDecoratedPotRenderer::new);

    Registry.register(BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, LootrAPI.rl("chest"), LootrChestSpecialRenderer.Unbaked.MAP_CODEC);
    Registry.register(BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, LootrAPI.rl("shulker_box"), LootrShulkerSpecialRenderer.Unbaked.MAP_CODEC);
    Registry.register(BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, LootrAPI.rl("decorated_pot"), LootrDecoratedPotSpecialRenderer.Unbaked.MAP_CODEC);

    // TODO: Check these
    CustomUnbakedBlockStateModel.register(UnbakedCustomModel.IDENTIFIER, UnbakedCustomModel.CODEC);
    CustomUnbakedBlockStateModel.register(UnbakedBrushableModel.IDENTIFIER, UnbakedBrushableModel.CODEC);

    var registry2 = (WritableRegistry<EntityRendererProvider<?>>) BuiltInClientRegistries.ENTITY_RENDERER;

    EntityRenderers.register(registry2, ModEntities.MINECART_WITH_CHEST, (context) -> new LootrChestCartRenderer<>(context, ModelLayers.CHEST_MINECART));
    EntityRenderers.register(registry2, ModEntities.ITEM_FRAME, LootrItemFrameRenderer::new);

    ModelLayerRegistry.registerModelLayer(LootrDecoratedPotRenderer.OPEN_POT_LAYER, LootrDecoratedPotRenderer::createBodyLayer);

    ParticleProviderRegistry.getInstance().register(ModParticles.UNOPENED_PARTICLE, UnopenedParticle.Provider::new);
    ParticleProviderRegistry.getInstance().register(ModParticles.REFRESH_PARTICLE, RefreshParticle.Provider::new);

    Registry.register(BuiltInClientRegistries.SELECT_ITEM_MODEL_PROPERTY_TYPE, SelectConfigType.IDENTIFIER, SelectConfigType.TYPE);

    ClientPlayConnectionEvents.DISCONNECT.register((phase, minecraft) -> {
      LootrAPI.SYNCED_CONFIG = null;
    });
  }
}
