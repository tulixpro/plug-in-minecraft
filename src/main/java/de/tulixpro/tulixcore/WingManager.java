package de.tulixpro.tulixcore;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Cosmetic animated wings. They do not deal damage or change flight permissions. */
public final class WingManager {
    private final TulixCore plugin;
    private final Map<UUID, List<BlockDisplay>> wings = new HashMap<>();
    private long tick;
    private BukkitTask task;

    public WingManager(TulixCore plugin) {
        this.plugin = plugin;
    }

    public void start() {
        task = plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L);
    }

    public boolean toggle(Player player) {
        UUID id = player.getUniqueId();
        if (wings.containsKey(id)) {
            remove(id);
            return false;
        }
        List<BlockDisplay> parts = new ArrayList<>();
        Material[] colors = {Material.LIGHT_BLUE_STAINED_GLASS, Material.CYAN_STAINED_GLASS, Material.AMETHYST_BLOCK};
        for (int side : new int[]{-1, 1}) {
            for (int feather = 0; feather < 3; feather++) {
                BlockDisplay display = player.getWorld().spawn(player.getLocation(), BlockDisplay.class);
                display.setBlock(colors[feather].createBlockData());
                display.setGravity(false);
                display.setPersistent(false);
                display.setInvulnerable(true);
                display.setBillboard(Display.Billboard.FIXED);
                display.setInterpolationDuration(2);
                display.setTeleportDuration(2);
                display.setTransformation(new org.bukkit.util.Transformation(
                        new Vector3f(-0.11f, -0.30f, -0.04f),
                        new Quaternionf(),
                        new Vector3f(0.22f, 0.62f, 0.10f),
                        new Quaternionf()));
                parts.add(display);
            }
        }
        wings.put(id, parts);
        return true;
    }

    private void tick() {
        tick++;
        for (Map.Entry<UUID, List<BlockDisplay>> entry : new HashMap<>(wings).entrySet()) {
            Player player = plugin.getServer().getPlayer(entry.getKey());
            if (player == null || !player.isOnline()) {
                remove(entry.getKey());
                continue;
            }
            Location base = player.getLocation();
            Vector forward = base.getDirection().setY(0).normalize();
            if (forward.lengthSquared() < 0.001) forward = new Vector(0, 0, 1);
            Vector right = new Vector(-forward.getZ(), 0, forward.getX());
            float flap = (float) Math.sin(tick * 0.22) * 0.48f;
            int index = 0;
            for (int side : new int[]{-1, 1}) {
                for (int feather = 0; feather < 3; feather++) {
                    BlockDisplay display = entry.getValue().get(index++);
                    double spread = 0.28 + feather * 0.23;
                    double height = 1.28 - feather * 0.13;
                    Location part = base.clone()
                            .add(forward.clone().multiply(-0.34))
                            .add(right.clone().multiply(side * spread))
                            .add(0, height, 0);
                    display.teleport(part);
                    float fan = (feather - 1) * 0.18f;
                    float angle = side * (fan + flap);
                    display.setRotation(base.getYaw(), 0);
                    display.setTransformation(new org.bukkit.util.Transformation(
                            new Vector3f(-0.11f, -0.30f, -0.04f),
                            new Quaternionf(new AxisAngle4f(angle, 0, 0, 1)),
                            new Vector3f(0.22f, 0.62f, 0.10f),
                            new Quaternionf()));
                }
            }
            if (tick % 4 == 0) {
                Location sparkle = base.clone().add(0, 1.45, 0).subtract(forward.clone().multiply(0.42));
                player.getWorld().spawnParticle(Particle.END_ROD, sparkle, 1, 0.18, 0.18, 0.12, 0);
            }
        }
    }

    private void remove(UUID id) {
        List<BlockDisplay> parts = wings.remove(id);
        if (parts != null) parts.forEach(display -> {
            if (display.isValid()) display.remove();
        });
    }

    public void stop() {
        if (task != null) task.cancel();
        for (UUID id : new ArrayList<>(wings.keySet())) remove(id);
    }
}
