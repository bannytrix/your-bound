package com.yourbound;

import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Pequeno agendador: roda uma tarefa daqui a N ticks do servidor (usado nos poderes das katanas). */
@Mod.EventBusSubscriber(modid = YourBound.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TaskScheduler {
    private static final class Task {
        final ServerLevel level;
        int left;
        final Runnable run;

        Task(ServerLevel level, int left, Runnable run) {
            this.level = level;
            this.left = left;
            this.run = run;
        }
    }

    private static final List<Task> TASKS = new ArrayList<>();
    private static final List<Task> PENDING = new ArrayList<>();

    private TaskScheduler() {}

    public static void later(ServerLevel level, int delayTicks, Runnable run) {
        PENDING.add(new Task(level, Math.max(1, delayTicks), run));
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        TASKS.addAll(PENDING);
        PENDING.clear();
        Iterator<Task> it = TASKS.iterator();
        while (it.hasNext()) {
            Task t = it.next();
            if (--t.left <= 0) {
                it.remove();
                try {
                    t.run.run();
                } catch (RuntimeException ignored) {
                    // um poder com erro nao pode derrubar o servidor
                }
            }
        }
    }

    @SubscribeEvent
    public static void onStop(ServerStoppingEvent event) {
        TASKS.clear();
        PENDING.clear();
    }
}
