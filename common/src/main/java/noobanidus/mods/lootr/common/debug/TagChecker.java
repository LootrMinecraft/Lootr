package noobanidus.mods.lootr.common.debug;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import noobanidus.mods.lootr.common.api.LootrAPI;
import noobanidus.mods.lootr.common.api.LootrTags;
import noobanidus.mods.lootr.common.impl.LootrServiceRegistry;

import java.util.List;

/**
 * Provides server log warnings when conversion tags are empty or missing.
 * <br />
 * This generally happens when another data pack or mod is broken.
 */
public class TagChecker {
  private static void standardError() {
    LootrAPI.LOG.error("[Lootr Tag Error] Please check your server logs for more information. If you are using additional data packs, please ensure they don't reference blocks from mods that aren't loaded in this world.");
  }

  public static boolean isPackEnabled(List<String> packList, ResourceLocation packName) {
    var neoforgeName = String.format("mod/%s:datapacks/%s", packName.getNamespace(), packName.getPath());
    var fabricName = packName.toString();
    return packList.contains(neoforgeName) || packList.contains(fabricName);
  }

  // TODO: Move to API
  private static final ResourceLocation NO_SUSPICIOUS_BLOCKS = LootrAPI.rl("lootr_no_suspicious_blocks");
  private static final ResourceLocation NO_ADVANCEMENTS = LootrAPI.rl("lootr_no_advancements");
  private static final ResourceLocation NO_DECORATED_POTS = LootrAPI.rl("lootr_no_decorated_pots");

  public static void checkTags() {
    boolean noSuspiciousEnabled;
    boolean noDecoratedPotsEnabled;
    var server = LootrAPI.getServer();

    if (server != null) {
      var packs = server.getWorldData().getDataConfiguration().dataPacks().getEnabled();
      noSuspiciousEnabled = isPackEnabled(packs, NO_SUSPICIOUS_BLOCKS);
      noDecoratedPotsEnabled = isPackEnabled(packs, NO_DECORATED_POTS);
    } else {
      // If there's no server this is being fired on the client thread and we don't care about the tags here
      return;
    }

    LootrServiceRegistry.clearReplacements();
    BuiltInRegistries.BLOCK.getTag(LootrTags.Blocks.CONVERT_BARRELS).ifPresentOrElse(tag -> {
      if (tag.size() == 0) {
        LootrAPI.LOG.error("[Lootr Tag Error] Block tag `lootr:convert/barrels` is empty. Barrels will not be converted to Lootr barrels. If this is intentional, you can disregard this message.");
        standardError();
      }
    }, () -> {
      LootrAPI.LOG.error("[Lootr Tag Error] Block tag `lootr:convert/barrels` is missing. Barrels will not be converted to Lootr barrels.");
      standardError();
    });
    BuiltInRegistries.BLOCK.getTag(LootrTags.Blocks.CONVERT_CHESTS).ifPresentOrElse(tag -> {
      if (tag.size() == 0) {
        LootrAPI.LOG.error("[Lootr Tag Error] Block tag `lootr:convert/chests` is empty. Chests will not be converted to Lootr chests. If this is intentional, you can disregard this message.");
        standardError();
      }
    }, () -> {
      LootrAPI.LOG.error("[Lootr Tag Error] Block tag `lootr:convert/chests` is missing. Chests will not be converted to Lootr chests.");
      standardError();
    });
    BuiltInRegistries.BLOCK.getTag(LootrTags.Blocks.CONVERT_SHULKERS).ifPresentOrElse(tag -> {
      if (tag.size() == 0) {
        LootrAPI.LOG.error("[Lootr Tag Error] Block tag `lootr:convert/shulkers` is empty. Shulkers will not be converted to Lootr shulkers. If this is intentional, you can disregard this message.");
        standardError();
      }
    }, () -> {
      LootrAPI.LOG.error("[Lootr Tag Error] Block tag `lootr:convert/shulkers` is missing. Shulkers will not be converted to Lootr shulkers.");
      standardError();
    });
    BuiltInRegistries.BLOCK.getTag(LootrTags.Blocks.CONVERT_TRAPPED_CHESTS).ifPresentOrElse(tag -> {
      if (tag.size() == 0) {
        LootrAPI.LOG.error("[Lootr Tag Error] Block tag `lootr:convert/trapped_chests` is empty. Trapped chests will not be converted to Lootr trapped chests. If this is intentional, you can disregard this message.");
        standardError();
      }
    }, () -> {
      LootrAPI.LOG.error("[Lootr Tag Error] Block tag `lootr:convert/trapped_chests` is missing. Trapped chests will not be converted to Lootr trapped chests.");
      standardError();
    });
    BuiltInRegistries.BLOCK.getTag(LootrTags.Blocks.CONVERT_BLOCK).ifPresentOrElse(tag -> {
      if (tag.size() == 0) {
        LootrAPI.LOG.error("[Lootr Tag Error] Block tag `lootr:convert/blocks` is empty. This may prevent any block from being converted to a Lootr equivalent. If this is intentional, you may ignore this message.");
        standardError();
      }
    }, () -> {
      LootrAPI.LOG.error("[Lootr Tag Error] Block tag `lootr:convert/blocks` is missing. This may prevent any block from being converted to a Lootr equivalent. If this is intentional, you may ignore this message.");
      standardError();
    });
    BuiltInRegistries.BLOCK.getTag(LootrTags.Blocks.CONVERT_SANDS).ifPresentOrElse(tag -> {
      if (tag.size() == 0 && !noSuspiciousEnabled) {
        LootrAPI.LOG.error("[Lootr Tag Error] Block tag `lootr:convert/sands` is empty. Suspicious sand blocks will not be converted to a Lootr equivalent. If this is intentional, you may ignore this message.");
        standardError();
      }
    }, () -> {
      if (!noSuspiciousEnabled) {
        LootrAPI.LOG.error("[Lootr Tag Error] Block tag `lootr:convert/sands` is missing. Suspicious sand blocks will not be converted to a Lootr equivalent. If this is intentional, you may ignore this message.");
        standardError();
      }
    });
    BuiltInRegistries.BLOCK.getTag(LootrTags.Blocks.CONVERT_GRAVELS).ifPresentOrElse(tag -> {
      if (tag.size() == 0 && !noSuspiciousEnabled) {
        LootrAPI.LOG.error("[Lootr Tag Error] Block tag `lootr:convert/gravels` is empty. Suspicious gravel blocks will not be converted to a Lootr equivalent. If this is intentional, you may ignore this message.");
        standardError();
      }
    }, () -> {
      if (!noSuspiciousEnabled) {
        LootrAPI.LOG.error("[Lootr Tag Error] Block tag `lootr:convert/gravels` is missing. Suspicious gravel blocks will not be converted to a Lootr equivalent. If this is intentional, you may ignore this message.");
        standardError();
      }
    });

    BuiltInRegistries.BLOCK.getTag(LootrTags.Blocks.CONVERT_POTS).ifPresentOrElse(tag -> {
      if (tag.size() == 0 && !noDecoratedPotsEnabled) {
        LootrAPI.LOG.error("[Lootr Tag Error] Block tag `lootr:convert/pots` is empty. Decorated pots will not be converted to a Lootr equivalent. If this is intentional, you may ignore this message.");
        standardError();
      }
    }, () -> {
      if (!noDecoratedPotsEnabled) {
        LootrAPI.LOG.error("[Lootr Tag Error] Block tag `lootr:convert/pots` is missing. Decorated pots will not be converted to a Lootr equivalent. If this is intentional, you may ignore this message.");
        standardError();
      }
    });
  }
}
