package br.aldoria.forge.combat;

import br.aldoria.forge.AldoriaMod;
import java.util.ArrayList;
import java.util.List;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Ações atrasadas no servidor (meteoros, constelação). */
@Mod.EventBusSubscriber(modid = AldoriaMod.MODID)
public final class Scheduler {
    private static final class Task {
        int ticks;
        final Runnable action;
        Task(int ticks, Runnable action) { this.ticks = ticks; this.action = action; }
    }

    private static final List<Task> TASKS = new ArrayList<>();

    public static void later(int ticks, Runnable action) {
        TASKS.add(new Task(ticks, action));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || TASKS.isEmpty()) return;
        List<Task> due = new ArrayList<>();
        TASKS.removeIf(t -> --t.ticks <= 0 && due.add(t));
        due.forEach(t -> t.action.run());
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        TASKS.clear();
    }
}
