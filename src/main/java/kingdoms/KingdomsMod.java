package kingdoms;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.poi.PointOfInterestStorage;
import net.minecraft.world.poi.PointOfInterestTypes;
import static net.minecraft.server.command.CommandManager.literal;

public class KingdomsMod implements ModInitializer {
    private static final String[] NAMES = {"Дубрава", "Каменец", "Ясень", "Вереск", "Зарница", "Медовар", "Орлов", "Тихий Брод"};

    @Override
    public void onInitialize() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            ServerWorld sw = server.getOverworld();
            if (server.getTicks() % 200 == 0) discover(sw);
            if (server.getTicks() % 1200 == 0) Simulation.step(sw, World.get(sw));
        });

        // нападение на жителей: государство запоминает, големы атакуют
        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((sw, killer, victim) -> {
            if (!(killer instanceof ServerPlayerEntity player) || !(victim instanceof VillagerEntity)) return;
            World w = World.get(sw);
            Kingdom k = w.near(victim.getBlockPos(), 96);
            if (k == null) return;
            k.reputation -= 20;
            k.people = Math.max(1, k.people - 1);
            w.log(k.name + ": чужак напал на жителя");
            w.markDirty();
            for (IronGolemEntity g : sw.getEntitiesByClass(IronGolemEntity.class, victim.getBoundingBox().expand(48), e -> true))
                g.setTarget(player);
        });

        CommandRegistrationCallback.EVENT.register((d, access, env) -> d.register(literal("kingdoms")
            .executes(c -> info(c.getSource()))
            .then(literal("help").executes(c -> gift(c.getSource())))));
    }

    /** Колокол рядом с игроком становится центром нового государства. */
    private void discover(ServerWorld sw) {
        World w = World.get(sw);
        for (ServerPlayerEntity p : sw.getPlayers()) {
            sw.getPointOfInterestStorage().getNearestPosition(
                    t -> t.matchesKey(PointOfInterestTypes.MEETING), p.getBlockPos(), 64,
                    PointOfInterestStorage.OccupationStatus.ANY)
                .ifPresent(bell -> {
                    if (w.near(bell, 96) != null) return;
                    int n = w.list.size();
                    String name = NAMES[n % NAMES.length] + (n >= NAMES.length ? " " + (n / NAMES.length + 1) : "");
                    w.list.add(new Kingdom(name, bell));
                    w.log("Основано государство " + name);
                    w.markDirty();
                    p.sendMessage(Text.literal("Вы нашли государство " + name), false);
                });
        }
    }

    private static void say(ServerCommandSource s, String text) {
        s.sendFeedback(() -> Text.literal(text), false);
    }

    private int info(ServerCommandSource s) {
        World w = World.get(s.getServer().getOverworld());
        if (w.list.isEmpty()) say(s, "Государств пока нет. Найдите деревню с колоколом.");
        for (Kingdom k : w.list)
            say(s, k.name + " [" + k.center.toShortString() + "] люди " + k.people + ", воины " + k.soldiers
                + ", пленные " + k.captives + ", дома " + k.houses + ", отношение к вам " + k.reputation);
        for (String line : w.chronicle) say(s, "• " + line);
        return 1;
    }

    /** Отдать брёвна из руки ближайшему государству. */
    private int gift(ServerCommandSource s) {
        ServerPlayerEntity p = s.getPlayer();
        if (p == null) return 0;
        ServerWorld sw = s.getServer().getOverworld();
        World w = World.get(sw);
        Kingdom k = p.getServerWorld() == sw ? w.near(p.getBlockPos(), 96) : null;
        ItemStack held = p.getMainHandStack();
        if (k == null || !held.isIn(ItemTags.LOGS)) {
            say(s, "Встаньте рядом с деревней и возьмите в руку брёвна.");
            return 0;
        }
        int count = held.getCount();
        held.setCount(0);
        k.wood += count * 4;
        k.reputation += Math.max(1, count / 8);
        w.markDirty();
        say(s, k.name + " благодарит вас за помощь.");
        return 1;
    }
}
