package kingdoms;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;

public class Kingdom {
    public String name;
    public BlockPos center;
    public int wood, stone, people = 5, soldiers = 1, captives, houses, reputation;

    public Kingdom(String name, BlockPos center) { this.name = name; this.center = center; }

    public NbtCompound save() {
        NbtCompound n = new NbtCompound();
        n.putString("name", name);
        n.putLong("center", center.asLong());
        n.putIntArray("v", new int[]{wood, stone, people, soldiers, captives, houses, reputation});
        return n;
    }

    public static Kingdom load(NbtCompound n) {
        Kingdom k = new Kingdom(n.getString("name"), BlockPos.fromLong(n.getLong("center")));
        int[] v = n.getIntArray("v");
        k.wood = v[0]; k.stone = v[1]; k.people = v[2]; k.soldiers = v[3];
        k.captives = v[4]; k.houses = v[5]; k.reputation = v[6];
        return k;
    }
}
