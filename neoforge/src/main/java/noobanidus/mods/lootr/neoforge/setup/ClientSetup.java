package noobanidus.mods.lootr.neoforge.setup;

import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import noobanidus.mods.lootr.common.api.LootrAPI;
import noobanidus.mods.lootr.common.client.block.LootrDecoratedPotRenderer;
import noobanidus.mods.lootr.common.client.entity.LootrBlockStateDefinitions;

@EventBusSubscriber(modid = LootrAPI.MODID, value = Dist.CLIENT)
public class ClientSetup {
  public static final StandaloneModelKey<BlockStateModel> ITEM_FRAME = new StandaloneModelKey<>(LootrBlockStateDefinitions.LOOTR_ITEM_FRAME_LOCATION::toString);
  public static final StandaloneModelKey<BlockStateModel> ITEM_FRAME_OPEN = new StandaloneModelKey<>(LootrBlockStateDefinitions.LOOTR_OPEN_ITEM_FRAME_LOCATION::toString);

  @SubscribeEvent
  public static void modelAdditional(ModelEvent.RegisterStandalone event) {
    event.register(ITEM_FRAME, SimpleUnbakedStandaloneModel.blockStateModel(LootrBlockStateDefinitions.LOOTR_ITEM_FRAME_LOCATION.withPrefix("block/")));
    event.register(ITEM_FRAME_OPEN, SimpleUnbakedStandaloneModel.blockStateModel(LootrBlockStateDefinitions.LOOTR_OPEN_ITEM_FRAME_LOCATION.withPrefix("block/")));
  }

  @SubscribeEvent
  public static void registerLayersEvent(EntityRenderersEvent.RegisterLayerDefinitions event) {
    event.registerLayerDefinition(LootrDecoratedPotRenderer.OPEN_POT_LAYER, LootrDecoratedPotRenderer::createBodyLayer);
  }
}
