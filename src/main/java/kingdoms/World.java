package kingdoms;

import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;

public class World extends PersistentState {
    public final List<Kingdom> list = new ArrayList<>();
    public final Map<String, Integer> relations = new HashMap<>();
    public final List<String> chronicle = new ArrayList<>();

    public static World get(ServerWorld w) {
        return w.getPersistentStateManager().getOrCreate(World::load, World::new, "kingdoms");
    }

    public Kingdom near(BlockPos p, int radius) {
        for (Kingdom k : list)
            if (k.center.getSquaredDistance(p) < (double) radius * radius) return k;
        return null;
    }

    public void log(String s) {
        chronicle.add(s);
        if (chronicle.size() > 20) chronicle.remove(0);
    }

    @Override
    public NbtCompound writeNbt(NbtCompound n) {
        NbtList ks = new NbtList();
        for (Kingdom k : list) ks.add(k.save());
        n.put("kingdoms", ks);
        NbtCompound r = new NbtCompound();
        relations.forEach(r::putInt);
        n.put("relations", r);
        NbtList c = new NbtList();
        for (String s : chronicle) c.add(NbtString.of(s));
        n.put("chronicle", c);
        return n;
    }

    static World load(NbtCompound n) {
        World w = new World();
        NbtList ks = n.getList("kingdoms", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < ks.size(); i++) w.list.add(Kingdom.load(ks.getCompound(i)));
        NbtCompound r = n.getCompound("relations");
        for (String key : r.getKeys()) w.relations.put(key, r.getInt(key));
        NbtList c = n.getList("chronicle", NbtElement.STRING_TYPE);
        for (int i = 0; i < c.size(); i++) w.chronicle.add(c.getString(i));
        return w;
    }
}
