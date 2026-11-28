package noobanidus.mods.lootr.tests;

import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import com.google.gson.GsonBuilder;
import net.minecraft.commands.Commands;
import net.minecraft.core.*;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import noobanidus.mods.lootr.common.api.BuiltInLootrTypes;
import noobanidus.mods.lootr.common.api.data.*;
import noobanidus.mods.lootr.common.api.data.base.BaseLootrData;
import noobanidus.mods.lootr.common.data.*;

/** Disposable loopback-only regression fixture. */
@Mod("lootr_snapshot_test")
public class SnapshotNativeTests {
    static boolean fixed=Boolean.getBoolean("lootr.snapshot.expected");
    static void check(boolean ok,String label,List<String> checks){if(!ok)throw new AssertionError(label);checks.add(label);}
    static BaseLootrData info(UUID id,String name,int x,long seed){return new BaseLootrData(BuiltInLootrTypes.CHEST,id,Identifier.parse("lootr:0/00"),new BlockPos(x,64,0),Component.literal(name),net.minecraft.world.level.Level.OVERWORLD,27,null,null,seed);}
    static void lootr(ServerLevel level,List<String> checks,Map<String,Object> out)throws Exception{
        UUID container=UUID.randomUUID();BaseLootrData[] data={info(container,"old",0,1)};
        ILootrData provider=(ILootrData)Proxy.newProxyInstance(ILootrData.class.getClassLoader(),new Class<?>[]{ILootrData.class},(p,m,args)->m.invoke(data[0],args));
        LootrInventoryStore store=new LootrInventoryStore(provider);int[] dirty={0};store.setSection(()->dirty[0]++);
        for(int i=0;i<1000;i++)store.update(provider);
        check(dirty[0]==0,"unchanged-metadata-does-not-dirty",checks);
        data[0]=info(container,"renamed",0,1);store.update(provider);
        check(dirty[0]==1,"real-metadata-change-dirties-once",checks);
        for(int i=0;i<1000;i++)store.update(provider);
        out.put("dirty_marks_after_change_and_1000_reads",dirty[0]);
        check(dirty[0]==(fixed?1:1001),fixed?"unchanged-live-provider-keeps-section-clean":"baseline-reproduces-repeated-dirty",checks);
        if(fixed)check(store.getData() instanceof BaseLootrData,"stored-data-is-canonical-snapshot",checks);
        data[0]=info(container,"renamed",12,73);store.update(provider);
        check(store.getData().getDataPos().getX()==12&&store.getData().getDataLootSeed()==73,"position-and-seed-updates-preserved",checks);
        UUID player=UUID.randomUUID();var contents=NonNullList.withSize(27,ItemStack.EMPTY);ItemStack diamonds=new ItemStack(Items.DIAMOND,17);diamonds.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.literal("Synthetic loot"));contents.set(0,diamonds);
        var inv=new LootrInventory(contents);Field f=LootrInventoryStore.class.getDeclaredField("inventories");f.setAccessible(true);((Map<UUID,LootrInventory>)f.get(store)).put(player,inv);
        f=LootrInventoryStore.class.getDeclaredField("hasInventories");f.setAccessible(true);f.setBoolean(store,true);
        store.getVisualOpeners().add(player);store.getActualOpeners().add(player);
        var ops=level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var encoded=LootrInventoryStore.CODEC.encodeStart(ops,store).getOrThrow();
        var loaded=LootrInventoryStore.CODEC.parse(ops,encoded).getOrThrow();
        check(loaded.getData().getDataId().equals(container)&&loaded.getData().getDataPos().getX()==12,"native-codec-preserves-container-identity-location",checks);
        check(loaded.hasInventories()&&loaded.getVisualOpeners().contains(player)&&loaded.getActualOpeners().contains(player),"native-codec-preserves-openers-and-inventory-state",checks);
        check(ItemStack.matches(loaded.getInventory(player).getItem(0),diamonds),"native-codec-preserves-player-loot-components",checks);
        int[] after={0};loaded.setSection(()->after[0]++);loaded.update(provider);int first=after[0];loaded.update(provider);
        if(fixed)check(after[0]==first,"reloaded-store-stays-clean-on-identical-access",checks);
        out.put("codec_roundtrip",true);
    }
    public SnapshotNativeTests(){if(!Boolean.getBoolean("lootr.snapshot.fixture"))throw new IllegalStateException("Local QA flag required");NeoForge.EVENT_BUS.addListener(this::commands);}
    void commands(RegisterCommandsEvent e){e.getDispatcher().register(Commands.literal("lootrsnapshotqa").requires(s->s.getEntity()==null&&s.getServer().getLocalIp().equals("127.0.0.1")).executes(ctx->{
        Map<String,Object> out=new LinkedHashMap<>();List<String> checks=new ArrayList<>();out.put("checks",checks);out.put("fixed",fixed);
        try{check(ctx.getSource().getServer().getPlayerCount()==0,"no-real-players",checks);lootr(ctx.getSource().getServer().overworld(),checks,out);out.put("phase","passed");}
        catch(Throwable ex){out.put("phase","failed");out.put("error",ex.toString());ex.printStackTrace();}
        try{Files.writeString(Path.of("lootr-snapshot-test.json"),new GsonBuilder().setPrettyPrinting().create().toJson(out));}catch(Exception ex){throw new RuntimeException(ex);}
        ctx.getSource().sendSuccess(()->Component.literal("LAG_FIX_QA "+out.get("phase")),false);return 1;
    }));}
}
