package noobanidus.mods.lootr.common.command;

import com.google.common.collect.Lists;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceKeyArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.commands.synchronization.SuggestionProviders;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.GameProfileCache;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.storage.RegionFile;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import noobanidus.mods.lootr.common.api.LootrAPI;
import noobanidus.mods.lootr.common.api.LootrConstants;
import noobanidus.mods.lootr.common.api.LootrTags;
import noobanidus.mods.lootr.common.api.adapter.ILootrDataAdapter;
import noobanidus.mods.lootr.common.api.command.ILootrCommandBlockExtension;
import noobanidus.mods.lootr.common.api.command.ILootrCommandEntityExtension;
import noobanidus.mods.lootr.common.api.data.blockentity.ILootrBlockEntity;
import noobanidus.mods.lootr.common.api.registry.LootrRegistry;
import noobanidus.mods.lootr.common.block.LootrBarrelBlock;
import noobanidus.mods.lootr.common.block.LootrChestBlock;
import noobanidus.mods.lootr.common.block.LootrShulkerBlock;
import noobanidus.mods.lootr.common.block.entity.BlockEntityTicker;
import noobanidus.mods.lootr.common.block.entity.LootrInventoryBlockEntity;
import noobanidus.mods.lootr.common.data.DataStorage;
import noobanidus.mods.lootr.common.data.LootrInventory;
import noobanidus.mods.lootr.common.data.LootrSavedData;
import noobanidus.mods.lootr.common.impl.LootrServiceRegistry;
import noobanidus.mods.lootr.common.mixin.accessor.AccessorMixinBaseContainerBlockEntity;
import noobanidus.mods.lootr.common.mixin.accessor.AccessorMixinChunkMap;
import noobanidus.mods.lootr.common.mixin.accessor.AccessorMixinMinecraftServer;
import org.apache.commons.lang3.NotImplementedException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.FilenameFilter;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@SuppressWarnings("resource")
public class CommandLootr {
  private static List<ResourceKey<LootTable>> tables = null;

  private static final List<String> LOOT_TABLE_INCLUDES = List.of("archaeology/", "chests/", "gameplay/fishing", "pots/");

  private static List<ResourceKey<LootTable>> getTables() {
    if (tables == null) {
      MinecraftServer server = LootrAPI.getServer();
      Predicate<ResourceKey<LootTable>> predicate = (o) -> {
        var path = o.location().getPath();
        for (String start : LOOT_TABLE_INCLUDES) {
          if (path.startsWith(start)) {
            return true;
          }
        }

        return false;
      };
      tables = server.reloadableRegistries().lookup().lookup(Registries.LOOT_TABLE)
          .map(o -> (HolderLookup<LootTable>) o).map(HolderLookup::listElementIds)
          .orElse(Stream.of()).filter(predicate).toList();
    }
    return tables;
  }

  private static List<String> getProfiles() {
    MinecraftServer server = LootrAPI.getServer();
    if (server == null) {
      return Collections.emptyList();
    }

    GameProfileCache cache = server.getProfileCache();
    if (cache == null) {
      return Collections.emptyList();
    }

    // This uses an access widener as the GameProfileInfo class is package-private and thus an accessor mixin is not possible
    return Lists.newArrayList(cache.profilesByName.keySet());
  }

  private static ResourceKey<LootTable> getRandomTable(RandomSource random) {
    var tables = getTables();
    return tables.get(random.nextInt(tables.size()));
  }

  public static void createEntity(CommandSourceStack c, ILootrCommandEntityExtension<?> extension, @Nullable ResourceKey<LootTable> incomingTable) {
    Level world = c.getLevel();
    Vec3 incomingPos = c.getPosition();
    BlockPos pos = new BlockPos((int) incomingPos.x(), (int) incomingPos.y, (int) incomingPos.z());
    ResourceKey<LootTable> table;
    if (incomingTable == null) {
      table = getRandomTable(world.getRandom());
    } else {
      table = incomingTable;
    }

    Entity cart = extension.createEntity(world, pos);
    Entity e = c.getEntity();
    extension.process(cart, e, table, world.getRandom().nextLong());
    world.addFreshEntity(cart);
    c.sendSuccess(() -> Component.translatable("lootr.commands.summon", cart.getName(), ComponentUtils.wrapInSquareBrackets(Component.translatable("lootr.commands.blockpos", pos.getX(), pos.getY(), pos.getZ())
        .setStyle(Style.EMPTY.withColor(TextColor.fromLegacyFormat(ChatFormatting.GREEN))
            .withBold(true))), table.toString()), false);
  }

  public static void createBlock(CommandSourceStack c, @NotNull Block block, @Nullable ResourceKey<LootTable> incomingTable) {
    Level world = c.getLevel();
    Vec3 incomingPos = c.getPosition();
    BlockPos pos = new BlockPos((int) incomingPos.x, (int) incomingPos.y, (int) incomingPos.z);
    ResourceKey<LootTable> table;
    if (incomingTable == null) {
      table = getRandomTable(world.getRandom());
    } else {
      table = incomingTable;
    }
    BlockState placementState = block.defaultBlockState();
    Entity e = c.getEntity();
    if (e != null) {
      EnumProperty<Direction> prop = null;
      Direction dir = Direction.orderedByNearest(e)[0].getOpposite();
      if (placementState.hasProperty(LootrBarrelBlock.FACING)) {
        prop = LootrBarrelBlock.FACING;
      } else if (placementState.hasProperty(LootrChestBlock.FACING)) {
        prop = LootrChestBlock.FACING;
        dir = e.getDirection().getOpposite();
      } else if (placementState.hasProperty(LootrShulkerBlock.FACING)) {
        prop = LootrShulkerBlock.FACING;
      }
      if (prop != null) {
        placementState = placementState.setValue(prop, dir);
      }
    }
    world.setBlock(pos, placementState, 2);
    if (LootrAPI.resolveBlockEntity(world.getBlockEntity(pos)) instanceof ILootrBlockEntity randomizableBe) {
      randomizableBe.setLootTableInternal(table, world.getRandom().nextLong());
    }
    c.sendSuccess(() -> Component.translatable("lootr.commands.create", Component.translatable(block.getDescriptionId()), ComponentUtils.wrapInSquareBrackets(Component.translatable("lootr.commands.blockpos", pos.getX(), pos.getY(), pos.getZ())
        .setStyle(Style.EMPTY.withColor(TextColor.fromLegacyFormat(ChatFormatting.GREEN))
            .withBold(true))), table.toString()), false);

  }

  static NonNullList<ItemStack> copyItemList(NonNullList<ItemStack> reference) {
    NonNullList<ItemStack> contents = NonNullList.withSize(reference.size(), ItemStack.EMPTY);
    for (int i = 0; i < reference.size(); i++) {
      contents.set(i, reference.get(i).copy());
    }
    return contents;
  }

  public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
    dispatcher.register(builder(Commands.literal("lootr").requires(p -> p.hasPermission(2))));
  }

  private static final SuggestionProvider<CommandSourceStack> LOOT_TABLES = SuggestionProviders.register(LootrAPI.rl("loot_tables"), (context, builder) -> SharedSuggestionProvider.suggestResource(
      getTables().stream().map(ResourceKey::location),
      builder));

  private static RequiredArgumentBuilder<CommandSourceStack, ResourceKey<LootTable>> suggestTables() {
    return Commands.argument("table", ResourceKeyArgument.key(Registries.LOOT_TABLE)).suggests(LOOT_TABLES);
  }

  private static RequiredArgumentBuilder<CommandSourceStack, String> suggestProfiles() {
    return Commands.argument("profile", StringArgumentType.string())
        .suggests((c, build) -> SharedSuggestionProvider.suggest(getProfiles(), build));
  }

  public static LiteralArgumentBuilder<CommandSourceStack> builder(LiteralArgumentBuilder<CommandSourceStack> builder) {
    builder.executes(c -> {
      c.getSource()
          .sendSuccess(() -> Component.translatable("lootr.commands.usage", Component.literal(LootrServiceRegistry.getCommandExtensionsString())), false);
      return 1;
    });

    for (ILootrCommandBlockExtension extension : LootrServiceRegistry.getCommandBlockExtensions()) {
      builder.then(Commands.literal(extension.getId()).executes(c -> {
        createBlock(c.getSource(), extension.getBlock(), null);
        return 1;
      }).then(suggestTables().executes(c -> {
        ResourceKey<?> table = c.getArgument("table", ResourceKey.class);
        if (!table.isFor(Registries.LOOT_TABLE)) {
          throw new IllegalStateException("table '" + table + "' is not a ResourceKey<LootTable>!");
        }
        //noinspection unchecked
        createBlock(c.getSource(), extension.getBlock(), (ResourceKey<LootTable>) table);
        return 1;
      })));
    }

    for (ILootrCommandEntityExtension<?> extension : LootrServiceRegistry.getCommandEntityExtensions()) {
      builder.then(Commands.literal(extension.getId()).executes(c -> {
        createEntity(c.getSource(), extension, null);
        return 1;
      }).then(suggestTables().executes(c -> {
        ResourceKey<?> table = c.getArgument("table", ResourceKey.class);
        if (!table.isFor(Registries.LOOT_TABLE)) {
          throw new IllegalStateException("table '" + table + "' is not a ResourceKey<LootTable>!");
        }
        //noinspection unchecked
        createEntity(c.getSource(), extension, (ResourceKey<LootTable>) table);
        return 1;
      })));
    }

    builder.then(Commands.literal("clear").executes(c -> {
      c.getSource().sendSuccess(() -> Component.literal("Must provide player name."), true);
      return 1;
    }).then(suggestProfiles().executes(c -> {
      String playerName = StringArgumentType.getString(c, "profile");
      Optional<GameProfile> opt_profile = Objects.requireNonNull(c.getSource().getServer().getProfileCache())
          .get(playerName);
      if (opt_profile.isEmpty()) {
        c.getSource()
            .sendFailure(Component.literal("Invalid player name: " + playerName + ", profile not found in the cache."));
        return 0;
      }
      GameProfile profile = opt_profile.get();
      // TODO: Handle teams
      c.getSource()
          .sendSuccess(() -> Component.literal(LootrAPI.clearPlayerLoot(profile.getId()) ? "Cleared stored inventories for " + playerName : "No stored inventories for " + playerName + " to clear"), true);
      return 1;
    })));

    builder.then(Commands.literal("custom-chest-old").executes(c -> {
      BlockPos pos = BlockPos.containing(c.getSource().getPosition());
      Level level = c.getSource().getLevel();
      BlockState state = level.getBlockState(pos);
      if (!state.is(LootrTags.Blocks.CUSTOM_ELIGIBLE)) {
        pos = pos.below();
        state = level.getBlockState(pos);
      }
      if (!state.is(LootrTags.Blocks.CUSTOM_ELIGIBLE)) {
        c.getSource().sendSuccess(() -> Component.literal("Please stand on the container you wish to convert."), false);
      } else {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof BaseContainerBlockEntity container)) {
          c.getSource()
              .sendSuccess(() -> Component.literal("Please stand on the container you wish to convert."), false);
          return 0;
        }
        NonNullList<ItemStack> reference = ((AccessorMixinBaseContainerBlockEntity) blockEntity).invokeGetItems();
        BlockState newState = updateBlockState(state, LootrRegistry.getInventoryBlock().defaultBlockState());
        NonNullList<ItemStack> custom = copyItemList(reference);
        level.removeBlockEntity(pos);
        level.setBlockAndUpdate(pos, newState);
        BlockEntity te = level.getBlockEntity(pos);
        if (!(te instanceof LootrInventoryBlockEntity inventory)) {
          c.getSource()
              .sendSuccess(() -> Component.literal("Unable to convert chest, BlockState is not a Lootr Inventory block."), false);
        } else {
          inventory.setInfoReferenceInventory(custom);
          inventory.setChanged();

        }
      }
      return 1;
    }));
    builder.then(Commands.literal("open_as").executes(c -> {
      c.getSource().sendSuccess(() -> Component.literal("Must provide player name."), true);
      return 1;
    }).then(suggestProfiles().executes(c -> {
      String playerName = StringArgumentType.getString(c, "profile");
      Optional<GameProfile> opt_profile = Objects.requireNonNull(c.getSource().getServer().getProfileCache())
          .get(playerName);
      if (opt_profile.isEmpty()) {
        c.getSource()
            .sendFailure(Component.literal("Invalid player name: " + playerName + ", profile not found in the cache."));
        return 0;
      }
      GameProfile profile = opt_profile.get();
      BlockPos pos = BlockPos.containing(c.getSource().getPosition());
      Level level = c.getSource().getLevel();
      BlockEntity te = level.getBlockEntity(pos);
      if (!(LootrAPI.resolveBlockEntity(te) instanceof ILootrBlockEntity)) {
        pos = pos.below();
        te = level.getBlockEntity(pos);
      }
      ILootrBlockEntity ibe = LootrAPI.resolveBlockEntity(te);
      if (ibe == null) {
        c.getSource().sendSuccess(() -> Component.literal("Please stand on a valid Lootr container."), false);
        return 0;
      }

      LootrSavedData data = DataStorage.getData(ibe);
      if (data == null) {
        c.getSource().sendSuccess(() -> Component.literal("No Lootr data found for this container."), false);
        return 0;
      }
      LootrInventory inventory = data.getInventory(profile.getId());
      if (inventory == null) {
        c.getSource().sendSuccess(() -> Component.literal("No stored inventory for " + playerName + " found."), true);
        return 0;
      }

      ServerPlayer player = c.getSource().getPlayer();
      if (player == null) {
        c.getSource().sendSuccess(() -> Component.literal("Command can only be executed by a player"), false);
        return 0;
      }

      player.openMenu(inventory);

      return 1;
    })));
    builder.then(Commands.literal("open_as_uuid").executes(c -> {
      c.getSource().sendSuccess(() -> Component.literal("Must provide player UUID."), true);
      return 1;
    }).then(Commands.argument("uuid", StringArgumentType.string()).executes(c -> {
      String uuid = StringArgumentType.getString(c, "uuid");
      UUID id;
      try {
        id = UUID.fromString(uuid);
      } catch (IllegalArgumentException exception) {
        c.getSource().sendFailure(Component.literal("Invalid UUID: " + uuid));
        return 0;
      }
      BlockPos pos = BlockPos.containing(c.getSource().getPosition());
      Level level = c.getSource().getLevel();
      BlockEntity te = level.getBlockEntity(pos);
      if (!(LootrAPI.resolveBlockEntity(te) instanceof ILootrBlockEntity)) {
        pos = pos.below();
        te = level.getBlockEntity(pos);
      }
      ILootrBlockEntity ibe = LootrAPI.resolveBlockEntity(te);
      if (ibe == null) {
        c.getSource().sendSuccess(() -> Component.literal("Please stand on a valid Lootr container."), false);
        return 0;
      }

      LootrSavedData data = DataStorage.getData(ibe);
      if (data == null) {
        c.getSource().sendSuccess(() -> Component.literal("No Lootr data found for this container."), true);
        return 0;
      }
      LootrInventory inventory = data.getInventory(id);
      if (inventory == null) {
        c.getSource().sendSuccess(() -> Component.literal("No stored inventory for " + id + " found."), true);
        return 0;
      }

      ServerPlayer player = c.getSource().getPlayer();
      if (player == null) {
        c.getSource().sendSuccess(() -> Component.literal("Command can only be executed by a player"), false);
        return 0;
      }

      player.openMenu(inventory);

      return 1;
    })));
    builder.then(Commands.literal("id").executes(c -> {
      BlockPos pos = BlockPos.containing(c.getSource().getPosition());
      Level world = c.getSource().getLevel();
      BlockEntity te = world.getBlockEntity(pos);
      if (!(LootrAPI.resolveBlockEntity(te) instanceof ILootrBlockEntity)) {
        pos = pos.below();
        te = world.getBlockEntity(pos);
      }
      ILootrBlockEntity ibe = LootrAPI.resolveBlockEntity(te);
      if (ibe == null) {
        c.getSource().sendSuccess(() -> Component.literal("Please stand on a valid Lootr container."), false);
      } else {
        c.getSource().sendSuccess(() -> Component.literal("The ID of this inventory is: ")
            .append(ComponentUtils.copyOnClickText(ibe.getInfoUUID().toString())), false);
      }
      return 1;
    }));
    builder.then(Commands.literal("refresh").executes(c -> {
      BlockPos pos = BlockPos.containing(c.getSource().getPosition());
      Level level = c.getSource().getLevel();
      BlockEntity be = level.getBlockEntity(pos);
      if (!(LootrAPI.resolveBlockEntity(be) instanceof ILootrBlockEntity)) {
        pos = pos.below();
        be = level.getBlockEntity(pos);
      }
      ILootrBlockEntity ibe = LootrAPI.resolveBlockEntity(be);
      if (ibe != null) {
        LootrAPI.setRefreshing(ibe);
        c.getSource()
            .sendSuccess(() -> Component.literal("Container with ID " + (ibe).getInfoUUID() + " has been set to refresh with a delay of " + LootrAPI.getRefreshValue()), false);
      } else {
        c.getSource().sendSuccess(() -> Component.literal("Please stand on a valid Lootr container."), false);
      }
      return 1;
    }));
    builder.then(Commands.literal("decay").executes(c -> {
      BlockPos pos = BlockPos.containing(c.getSource().getPosition());
      Level level = c.getSource().getLevel();
      BlockEntity be = level.getBlockEntity(pos);

      if (!(LootrAPI.resolveBlockEntity(be) instanceof ILootrBlockEntity)) {
        pos = pos.below();
        be = level.getBlockEntity(pos);
      }
      ILootrBlockEntity ibe = LootrAPI.resolveBlockEntity(be);
      if (ibe != null) {
        LootrAPI.setDecaying(ibe);
        c.getSource()
            .sendSuccess(() -> Component.literal("Container with ID " + (ibe).getInfoUUID() + " has been set to decay with a delay of " + LootrAPI.getDecayValue()), false);
      } else {
        c.getSource().sendSuccess(() -> Component.literal("Please stand on a valid Lootr container."), false);
      }
      return 1;
    }));
    builder.then(Commands.literal("openers").then(Commands.argument("location", Vec3Argument.vec3()).executes(c -> {
      BlockPos position = Vec3Argument.getCoordinates(c, "location").getBlockPos(c.getSource());
      Level world = c.getSource().getLevel();
      BlockEntity blockEntity = world.getBlockEntity(position);
      ILootrBlockEntity ibe = LootrAPI.resolveBlockEntity(blockEntity);
      if (ibe != null) {
        Set<UUID> openers = ibe.getActualOpeners();
        if (openers != null) {
          c.getSource()
              .sendSuccess(() -> Component.literal("BlockEntity at location " + position + " has " + openers.size() + " openers. UUIDs as follows:"), true);
          for (UUID uuid : openers) {
            Optional<GameProfile> prof = Objects.requireNonNull(c.getSource().getServer().getProfileCache()).get(uuid);
            c.getSource()
                .sendSuccess(() -> Component.literal("UUID: " + uuid + ", user profile: " + (prof.isPresent() ? prof.get()
                    .getName() : "null")), true);
          }
        }
      } else {
        c.getSource()
            .sendSuccess(() -> Component.literal("No Lootr block entity exists at location: " + position), false);
      }
      return 1;
    })));
    builder.then(Commands.literal("custom-map")
        .then(Commands.argument("level", DimensionArgument.dimension()).executes(c -> {
          ServerLevel levelKey = DimensionArgument.getDimension(c, "level");

          CustomConvertJob.start(c.getSource().getServer(), levelKey, getAllChunkPositions(levelKey), c.getSource());
          return 1;
        })));


    builder.then(Commands.literal("custom-chest")
        .then(Commands.argument("target", BlockPosArgument.blockPos()).executes(c -> {
              BlockPos pos = BlockPosArgument.getLoadedBlockPos(c, "target");
              ServerLevel level = c.getSource().getLevel();
              Consumer<String> consumer = message -> c.getSource().sendSuccess(() -> Component.literal(message), true);
              if (convertToCustom(pos, level, consumer, c.getSource().registryAccess())) {
                return 1;
              }

              return 0;
            }
        )));

    builder.then(Commands.literal("custom-area").then(Commands.argument("from", BlockPosArgument.blockPos())
        .then(Commands.argument("to", BlockPosArgument.blockPos()).executes(context -> {
          BoundingBox bounds = BoundingBox.fromCorners(BlockPosArgument.getLoadedBlockPos(context, "from"), BlockPosArgument.getLoadedBlockPos(context, "to"));
          ChunkPos start = new ChunkPos(new BlockPos(bounds.minX(), bounds.minY(), bounds.minZ()));
          ChunkPos stop = new ChunkPos(new BlockPos(bounds.maxX(), bounds.maxY(), bounds.maxZ()));
          List<ChunkPos> positions = new ArrayList<>();
          for (int x = start.x; x <= stop.x; x++) {
            for (int z = start.z; z <= stop.z; z++) {
              positions.add(new ChunkPos(x, z));
            }
          }
          ServerLevel level = context.getSource().getLevel();
          Consumer<String> consumer = message -> context.getSource()
              .sendSuccess(() -> Component.literal(message), true);
          for (ChunkPos chunkPos : positions) {
            LevelChunk chunk = level.getChunk(chunkPos.x, chunkPos.z);
            List<BlockPos> convertableBlocks = new ArrayList<>();
            for (BlockPos pos : chunk.getBlockEntitiesPos()) {
              if (!bounds.isInside(pos)) {
                continue;
              }
              convertableBlocks.add(pos);
            }
            if (convertableBlocks.isEmpty()) {
              continue;
            }
            for (BlockPos pos : convertableBlocks) {
              convertToCustom(pos, level, consumer, context.getSource().registryAccess());
            }
          }

          return 1;
        }))));

    builder.then(Commands.literal("cclear")
        .then(Commands.argument("entities", EntityArgument.entities()).executes(c -> {
          Collection<? extends Entity> entities = EntityArgument.getEntities(c, "entities");
          for (Entity e : entities) {
            if (e instanceof Player player) {
              String name = player.getScoreboardName();
              c.getSource()
                  .sendSuccess(() -> Component.literal(DataStorage.clearInventories(LootrAPI.resolveServerPlayerTeam(player)) ? "Cleared stored inventories for " + name : "No stored inventories for " + name + " to clear"), true);
            }
          }

          return 1;
        })));
    builder.then(Commands.literal("cull").executes(c -> {
      c.getSource()
          .sendSuccess(() -> Component.literal("Going to asynchronously cull " + DataStorage.cullInventories() + " inventories."), true);
      return 1;
    }));
    builder.then(Commands.literal("force_chunk")
        .executes(c -> {
          ChunkPos pos = new ChunkPos(BlockPos.containing(c.getSource().getPosition()));
          ServerLevel level = c.getSource().getLevel();
          var source = level.getChunkSource().getChunk(pos.x, pos.z, ChunkStatus.FULL, false);
          if (source instanceof LevelChunk levelChunk) {
            for (BlockEntity be : levelChunk.getBlockEntities().values()) {
              c.getSource()
                  .sendSuccess(() -> Component.literal("Forcing BlockEntity[" + be + "] at " + be.getBlockPos() + " to be added to the queue."), false);
              BlockEntityTicker.addEntity(be, level, pos);
            }
          } else {
            c.getSource()
                .sendFailure(Component.literal("Chunk at " + pos.x + ", " + pos.z + " is not loaded somehow!"));
            return 0;
          }
          return 1;
        }));
    builder.then(Commands.literal("force_radius")
        .then(Commands.argument("radius", IntegerArgumentType.integer(1)).executes(c -> {
          int radius;
          try {
            radius = IntegerArgumentType.getInteger(c, "radius");
          } catch (NumberFormatException e) {
            c.getSource()
                .sendFailure(Component.literal("Radius must be an integer."));
            return 0;
          }
          ServerLevel level = c.getSource().getLevel();
          ChunkPos center = new ChunkPos(BlockPos.containing(c.getSource().getPosition()));
          for (int x = center.x - radius; x <= center.x + radius; x++) {
            for (int z = center.z - radius; z <= center.z + radius; z++) {
              ChunkPos pos = new ChunkPos(x, z);
              var source = level.getChunkSource().getChunk(pos.x, pos.z, ChunkStatus.FULL, false);
              if (source instanceof LevelChunk levelChunk) {
                for (BlockEntity be : levelChunk.getBlockEntities().values()) {
                  c.getSource()
                      .sendSuccess(() -> Component.literal("Forcing BlockEntity[" + be + "] at " + be.getBlockPos() + " to be added to the queue."), false);
                  BlockEntityTicker.addEntity(be, level, pos);
                }
              }
            }
          }
          return 1;
        })));
    builder.then(Commands.literal("force_all")
        .executes(c -> {
          ServerLevel level = c.getSource().getLevel();
          for (ChunkHolder holder : ((AccessorMixinChunkMap) level.getChunkSource().chunkMap).lootr$getChunks()) {
            if (!holder.wasAccessibleSinceLastSave()) {
              continue;
            }
            holder.refreshAccessibility();
            var chunk = holder.getLatestChunk();
            if (chunk instanceof LevelChunk levelChunk) {
              ChunkPos pos = levelChunk.getPos();
              for (BlockEntity be : levelChunk.getBlockEntities().values()) {
                c.getSource()
                    .sendSuccess(() -> Component.literal("Forcing BlockEntity[" + be + "] at " + be.getBlockPos() + " to be added to the queue."), false);
                BlockEntityTicker.addEntity(be, level, pos);
              }
            }
          }
          return 1;
        }));
    builder.then(Commands.literal("custom-area-old").then(Commands.argument("from", BlockPosArgument.blockPos())
        .then(Commands.argument("to", BlockPosArgument.blockPos()).executes(context -> {
          BoundingBox bounds = BoundingBox.fromCorners(BlockPosArgument.getLoadedBlockPos(context, "from"), BlockPosArgument.getLoadedBlockPos(context, "to"));
          ChunkPos start = new ChunkPos(new BlockPos(bounds.minX(), bounds.minY(), bounds.minZ()));
          ChunkPos stop = new ChunkPos(new BlockPos(bounds.maxX(), bounds.maxY(), bounds.maxZ()));
          List<ChunkPos> positions = new ArrayList<>();
          for (int x = start.x; x <= stop.x; x++) {
            for (int z = start.z; z <= stop.z; z++) {
              positions.add(new ChunkPos(x, z));
            }
          }
          ServerLevel level = context.getSource().getLevel();
          for (ChunkPos chunkPos : positions) {
            LevelChunk chunk = level.getChunk(chunkPos.x, chunkPos.z);
            List<BlockPos> convertableBlocks = new ArrayList<>();
            for (BlockPos pos : chunk.getBlockEntitiesPos()) {
              if (!bounds.isInside(pos)) {
                continue;
              }
              convertableBlocks.add(pos);
            }
            if (convertableBlocks.isEmpty()) {
              continue;
            }
            for (BlockPos pos : convertableBlocks) {
              BlockEntity blockEntity = chunk.getBlockEntity(pos, LevelChunk.EntityCreationType.IMMEDIATE);
              if (!(blockEntity instanceof BaseContainerBlockEntity)) {
                continue;
              }
              if (blockEntity instanceof RandomizableContainerBlockEntity lootContainer) {
                if (lootContainer.getLootTable() != null) {
                  continue;
                }
              }
              BlockState state = blockEntity.getBlockState();
              //noinspection DataFlowIssue
              if (!state.is(LootrTags.Blocks.CUSTOM_ELIGIBLE) && !blockEntity.getType().builtInRegistryHolder()
                  .is(LootrTags.BlockEntity.CUSTOM_INELIGIBLE)) {
                NonNullList<ItemStack> reference = ((AccessorMixinBaseContainerBlockEntity) blockEntity).invokeGetItems();
                BlockState newState = updateBlockState(state, LootrRegistry.getInventoryBlock().defaultBlockState());
                NonNullList<ItemStack> custom = copyItemList(reference);
                level.removeBlockEntity(pos);
                level.setBlockAndUpdate(pos, newState);
                BlockEntity te = level.getBlockEntity(pos);
                if (!(te instanceof LootrInventoryBlockEntity inventory)) {
                  context.getSource()
                      .sendFailure(Component.literal("Unable to convert chest at '" + pos + "', BlockState is not a Lootr Inventory block."));
                } else {
                  inventory.setInfoReferenceInventory(custom);
                  inventory.setChanged();
                }
              }
            }
          }

          return 1;
        }))));
    return builder;
  }

  private static final Pattern REGEX = Pattern.compile("^r\\.(-?[0-9]+)\\.(-?[0-9]+)\\.mca$");

  private static final FilenameFilter MCA_FILTER = (file, fileName) -> fileName.endsWith(LootrConstants.MCA_FILE_EXTENSION);

  private static List<ChunkPos> getAllChunkPositions(ServerLevel level) {
    var storage = ((AccessorMixinMinecraftServer) level.getServer()).Lootr$getStorageSource();
    RegionStorageInfo regionstorageinfo = new RegionStorageInfo(storage.getLevelId(), level.dimension(), LootrConstants.LOOTR_DATA_DIRECTORY);
    Path path = storage.getDimensionPath(level.dimension()).resolve(LootrConstants.REGION_DIRECTORY);

    File[] directoryListing = path.toFile().listFiles(MCA_FILTER);

    if (directoryListing == null) {
      return List.of();
    } else {
      List<ChunkPos> allGeneratedChunkPositions = new ArrayList<>();
      for (File potentialRegionFile : directoryListing) {
        Matcher matcher = REGEX.matcher(potentialRegionFile.getName());
        if (matcher.matches()) {
          int i = Integer.parseInt(matcher.group(1)) << 5;
          int j = Integer.parseInt(matcher.group(2)) << 5;
          List<ChunkPos> regionChunks = Lists.newArrayList();

          try (RegionFile regionfile = new RegionFile(regionstorageinfo, potentialRegionFile.toPath(), path, true)) {
            for (int k = 0; k < 32; k++) {
              for (int l = 0; l < 32; l++) {
                ChunkPos chunkpos = new ChunkPos(k + i, l + j);
                if (regionfile.doesChunkExist(chunkpos)) {
                  regionChunks.add(chunkpos);
                }
              }
            }

            if (!regionChunks.isEmpty()) {
              allGeneratedChunkPositions.addAll(regionChunks);
            }
          } catch (Throwable throwable) {
            LootrAPI.LOG.error("Failed to read chunks from region file {}", potentialRegionFile.toPath(), throwable);
          }
        }
      }

      return allGeneratedChunkPositions;
    }
  }

  static BlockState updateBlockState(BlockState oldState, BlockState newState) {
    if (oldState.hasProperty(BlockStateProperties.FACING) && newState.hasProperty(BlockStateProperties.FACING)) {
      newState = newState.setValue(BlockStateProperties.FACING, oldState.getValue(BlockStateProperties.FACING));
    }
    if (oldState.hasProperty(HorizontalDirectionalBlock.FACING) && newState.hasProperty(HorizontalDirectionalBlock.FACING)) {
      newState = newState.setValue(HorizontalDirectionalBlock.FACING, oldState.getValue(HorizontalDirectionalBlock.FACING));
    }
    if (oldState.hasProperty(BlockStateProperties.WATERLOGGED) && newState.hasProperty(BlockStateProperties.WATERLOGGED)) {
      newState = newState.setValue(BlockStateProperties.WATERLOGGED, oldState.getValue(BlockStateProperties.WATERLOGGED));
    }
    return newState;
  }

  public static boolean convertToCustom(BlockPos pos, ServerLevel level, Consumer<String> c, HolderLookup.Provider provider) {

    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (LootrAPI.resolveBlockEntity(blockEntity) instanceof ILootrBlockEntity) {
      c.accept("The block at " + pos + " is already a Lootr container.");
      return false;
    } else if (blockEntity == null) {
      c.accept("The block at " + pos + " doesn't have a block entity.");
      return false;
    }

    ILootrDataAdapter<BlockEntity> adapter = LootrAPI.getAdapter(blockEntity);
    if (adapter != null) {
      ResourceKey<LootTable> table = adapter.getLootTable(blockEntity);
      if (table != null) {
        c.accept("The block at " + pos + " has a loot table.");
        return false;
      }

      // Guaranteed copy
      NonNullList<ItemStack> custom = adapter.getInventoryCopy(blockEntity);
      if (custom == null) {
        c.accept("Could not obtain inventory of block at " + pos + ".");
        return false;
      }

      boolean empty = true;
      for (ItemStack item : custom) {
        if (!item.isEmpty()) {
          empty = false;
          break;
        }
      }

      if (empty) {
        c.accept("The block at " + pos + " has an empty inventory, cannot convert.");
        return false;
      }

      BlockState state = level.getBlockState(pos);
      BlockState newState = LootrAPI.replacementBlockState(state);

      if (newState == null) {
        c.accept("The block at " + pos + " has no eligible replacement block state.");
        return false;
      }

      // Prevents dropping custom contents on the ground
      adapter.clear(blockEntity);

      level.setBlock(pos, newState, 3);

      BlockEntity newBlockEntity = level.getBlockEntity(pos);
      if (LootrAPI.resolveBlockEntity(newBlockEntity) instanceof ILootrBlockEntity newInventory) {
        try {
          newInventory.setInfoReferenceInventory(custom);
          newInventory.markChanged();
        } catch (NotImplementedException exception) {
          c.accept("The block at " + pos + " was converted, but the inventory could not be transferred.");
          return false;
        }
      } else {
        c.accept("The block at " + pos + " did not successfully convert.");
        return false;
      }
    }
    return true;
  }
}

