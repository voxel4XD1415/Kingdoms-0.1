package kingdoms;

import net.minecraft.block.*;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;

public class Simulation {
    public static void step(ServerWorld sw, World w) {
        Random r = sw.getRandom();
        for (Kingdom k : w.list) {
            int workers = k.people + k.captives / 2;
            k.wood += workers;
            k.stone += workers / 2;
            if (k.people < 5 + k.houses * 3 && r.nextInt(3) == 0) k.people++;
            if (k.stone >= 20 && k.soldiers < k.people / 2) { k.stone -= 20; k.soldiers++; }
            if (k.wood >= 60 && build(sw, k)) {
                k.wood -= 60;
                k.houses++;
                w.log(k.name + ": построен новый дом");
            }
            // восстание: пленных слишком много, а охраны мало
            if (k.captives > k.soldiers * 2 && r.nextInt(5) == 0) {
                w.log(k.name + ": пленные восстали и бежали");
                k.captives = 0;
                k.soldiers /= 2;
            }
        }
        for (int i = 0; i < w.list.size(); i++)
            for (int j = i + 1; j < w.list.size(); j++)
                diplomacy(w, w.list.get(i), w.list.get(j), r);
        w.markDirty();
    }

    private static void diplomacy(World w, Kingdom a, Kingdom b, Random r) {
        if (a.center.getSquaredDistance(b.center) > 1000 * 1000) return;
        String key = a.name + "|" + b.name;
        int old = w.relations.getOrDefault(key, 0);
        int now = Math.max(-100, Math.min(100, old + r.nextBetween(-10, 9)));
        if (old < 60 && now >= 60) w.log("Союз: " + a.name + " и " + b.name);
        if (now <= -50 && r.nextInt(4) == 0) {
            Kingdom win = a.soldiers + r.nextInt(4) >= b.soldiers + r.nextInt(4) ? a : b;
            Kingdom lose = win == a ? b : a;
            int taken = Math.min(lose.people - 2, 1 + r.nextInt(3));
            if (taken > 0) { lose.people -= taken; win.captives += taken; }
            win.wood += lose.wood / 3;
            lose.wood -= lose.wood / 3;
            lose.soldiers /= 2;
            w.log(win.name + " совершает набег на " + lose.name + ", пленных: " + Math.max(taken, 0));
            now += 20;
        }
        w.relations.put(key, now);
    }

    /** Ставит домик 5x5 только на свободном ровном месте, чужие постройки не ломает. */
    private static boolean build(ServerWorld sw, Kingdom k) {
        Random r = sw.getRandom();
        int x = k.center.getX() + r.nextBetween(-32, 32);
        int z = k.center.getZ() + r.nextBetween(-32, 32);
        if (!sw.isChunkLoaded(new BlockPos(x - 2, 64, z - 2)) || !sw.isChunkLoaded(new BlockPos(x + 2, 64, z + 2)))
            return false;
        int y = sw.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos base = new BlockPos(x - 2, y, z - 2);
        for (BlockPos p : BlockPos.iterate(base, base.add(4, 3, 4)))
            if (!sw.getBlockState(p).isReplaceable() || !sw.getFluidState(p).isEmpty()) return false;
        for (int dx = 0; dx < 5; dx++)
            for (int dz = 0; dz < 5; dz++) {
                if (!sw.getBlockState(base.add(dx, -1, dz)).isSolidBlock(sw, base.add(dx, -1, dz))) return false;
            }
        for (int dx = 0; dx < 5; dx++)
            for (int dz = 0; dz < 5; dz++) {
                sw.setBlockState(base.add(dx, 3, dz), Blocks.SPRUCE_PLANKS.getDefaultState());
                boolean wall = dx == 0 || dx == 4 || dz == 0 || dz == 4;
                boolean door = dx == 2 && dz == 0;
                if (wall && !door)
                    for (int dy = 0; dy < 3; dy++)
                        sw.setBlockState(base.add(dx, dy, dz), Blocks.OAK_PLANKS.getDefaultState());
            }
        sw.setBlockState(base.add(2, 0, 2), Blocks.TORCH.getDefaultState());
        return true;
    }
}
