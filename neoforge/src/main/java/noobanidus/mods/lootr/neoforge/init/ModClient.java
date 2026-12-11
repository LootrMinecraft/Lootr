package noobanidus.mods.lootr.neoforge.init;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.client.registries.NeoForgeClientRegistries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import noobanidus.mods.lootr.common.api.LootrAPI;
import noobanidus.mods.lootr.common.api.config.ConfigDisplayType;
import noobanidus.mods.lootr.common.api.particle.ParticleColorOption;
import noobanidus.mods.lootr.common.block.entity.*;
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
import noobanidus.mods.lootr.common.client.state.LootrBrushableBlockRenderState;
import noobanidus.mods.lootr.common.client.state.LootrChestBlockRenderState;
import noobanidus.mods.lootr.common.client.state.LootrDecoratedPotBlockRenderState;
import noobanidus.mods.lootr.common.client.state.LootrShulkerBoxRenderState;
import noobanidus.mods.lootr.common.entity.LootrChestMinecartEntity;
import noobanidus.mods.lootr.common.entity.LootrItemFrame;
import noobanidus.mods.lootr.neoforge.client.block.UnbakedBrushableModel;
import noobanidus.mods.lootr.neoforge.client.block.UnbakedCustomModel;

public class ModClient {
  private static final DeferredRegister<MapCodec<? extends SpecialModelRenderer.Unbaked<?>>> SPECIAL_MODEL_REGISTER = DeferredRegister.create(ClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, LootrAPI.MODID);
  private static final DeferredRegister<MapCodec<? extends CustomUnbakedBlockStateModel>> BLOCK_STATE_MODEL_REGISTER = DeferredRegister.create(NeoForgeClientRegistries.Keys.BLOCK_STATE_MODEL_TYPE, LootrAPI.MODID);
  private static final DependentDeferredRegister.EntityRenderers ENTITY_REGISTER = DependentDeferredRegister.createEntityRenderers(LootrAPI.MODID);
  private static final DependentDeferredRegister.BlockEntityRenderers BLOCK_REGISTER = DependentDeferredRegister.createBlockEntityRenderers(LootrAPI.MODID);
  private static final DeferredRegister<SelectItemModelProperty.Type<?, ?>> SELECT_REGISTER = DeferredRegister.create(ClientRegistries.SELECT_ITEM_MODEL_PROPERTY_TYPE, LootrAPI.MODID);
  private static final DependentDeferredRegister.ParticleProviders PARTICLE_REGISTER = DependentDeferredRegister.createParticleProviders(LootrAPI.MODID);

  public static final DeferredHolder<MapCodec<? extends SpecialModelRenderer.Unbaked<?>>, MapCodec<LootrChestSpecialRenderer.Unbaked>> CHEST_SPECIAL_RENDERER = SPECIAL_MODEL_REGISTER.register("chest", () -> LootrChestSpecialRenderer.Unbaked.MAP_CODEC);
  public static final DeferredHolder<MapCodec<? extends SpecialModelRenderer.Unbaked<?>>, MapCodec<LootrShulkerSpecialRenderer.Unbaked>> SHULKER_SPECIAL_RENDERER = SPECIAL_MODEL_REGISTER.register("shulker_box", () -> LootrShulkerSpecialRenderer.Unbaked.MAP_CODEC);
  public static final DeferredHolder<MapCodec<? extends SpecialModelRenderer.Unbaked<?>>, MapCodec<LootrDecoratedPotSpecialRenderer.Unbaked>> DECORATED_POT_SPECIAL_RENDERER = SPECIAL_MODEL_REGISTER.register("decorated_pot", () -> LootrDecoratedPotSpecialRenderer.Unbaked.MAP_CODEC);

  public static final DeferredHolder<MapCodec<? extends CustomUnbakedBlockStateModel>, MapCodec<UnbakedCustomModel>> UNBAKED_CUSTOM_MODEL = BLOCK_STATE_MODEL_REGISTER.register(UnbakedCustomModel.IDENTIFIER.getPath(), () -> UnbakedCustomModel.CODEC);
  public static final DeferredHolder<MapCodec<? extends CustomUnbakedBlockStateModel>, MapCodec<UnbakedBrushableModel>> UNBAKED_BRUSHABLE_MODEL = BLOCK_STATE_MODEL_REGISTER.register(UnbakedBrushableModel.IDENTIFIER.getPath(), () -> UnbakedBrushableModel.CODEC);

  public static final DeferredHolder<EntityRendererProvider<?>, EntityRendererProvider<LootrChestMinecartEntity>> CART_RENDERER = ENTITY_REGISTER.register(ModEntities.MINECART_WITH_CHEST, () -> context -> new LootrChestCartRenderer<>(context, ModelLayers.CHEST_MINECART));
  public static final DeferredHolder<EntityRendererProvider<?>, EntityRendererProvider<LootrItemFrame>> ITEM_FRAME_RENDERER = ENTITY_REGISTER.register(ModEntities.ITEM_FRAME, () -> LootrItemFrameRenderer::new);

  public static final DeferredHolder<BlockEntityRendererProvider<?, ?>, BlockEntityRendererProvider<LootrChestBlockEntity, LootrChestBlockRenderState>> CHEST_RENDERER = BLOCK_REGISTER.register(ModBlockEntities.CHEST, () -> LootrChestBlockRenderer::new);
  public static final DeferredHolder<BlockEntityRendererProvider<?, ?>, BlockEntityRendererProvider<LootrTrappedChestBlockEntity, LootrChestBlockRenderState>> TRAPPED_CHEST_RENDERER = BLOCK_REGISTER.register(ModBlockEntities.TRAPPED_CHEST, () -> LootrChestBlockRenderer::new);
  public static final DeferredHolder<BlockEntityRendererProvider<?, ?>, BlockEntityRendererProvider<LootrShulkerBoxBlockEntity, LootrShulkerBoxRenderState>> SHULKER_BOX_RENDERER = BLOCK_REGISTER.register(ModBlockEntities.SHULKER_BOX, () -> LootrShulkerBoxRenderer::new);
  public static final DeferredHolder<BlockEntityRendererProvider<?, ?>, BlockEntityRendererProvider<LootrBrushableBlockEntity, LootrBrushableBlockRenderState>> BRUSHABLE_BLOCK_RENDERER = BLOCK_REGISTER.register(ModBlockEntities.LOOTR_BRUSHABLE_BLOCK, () -> LootrBrushableBlockRenderer::new);
  public static final DeferredHolder<BlockEntityRendererProvider<?, ?>, BlockEntityRendererProvider<LootrDecoratedPotBlockEntity, LootrDecoratedPotBlockRenderState>> DECORATED_POT_RENDERER = BLOCK_REGISTER.register(ModBlockEntities.LOOTR_DECORATED_POT, () -> LootrDecoratedPotRenderer::new);

  public static final DeferredHolder<ParticleProvider<?>, ParticleProvider<ParticleColorOption>> UNOPENED_PARTICLE = PARTICLE_REGISTER.registerSpriteRegistration(ModParticles.UNOPENED_PARTICLE, UnopenedParticle.Provider::new);
  public static final DeferredHolder<ParticleProvider<?>, ParticleProvider<ParticleColorOption>> REFRESH_PARTICLE = PARTICLE_REGISTER.registerSpriteRegistration(ModParticles.REFRESH_PARTICLE, RefreshParticle.Provider::new);

  public static final DeferredHolder<SelectItemModelProperty.Type<?, ?>, SelectItemModelProperty.Type<SelectConfigType, ConfigDisplayType>> SELECT_CONFIG = SELECT_REGISTER.register(SelectConfigType.IDENTIFIER.getPath(), () -> SelectConfigType.TYPE);

  public static void register(IEventBus bus) {
    BLOCK_REGISTER.register(bus);
    ENTITY_REGISTER.register(bus);
    SPECIAL_MODEL_REGISTER.register(bus);
    BLOCK_STATE_MODEL_REGISTER.register(bus);
    SELECT_REGISTER.register(bus);
    PARTICLE_REGISTER.register(bus);
  }
}
