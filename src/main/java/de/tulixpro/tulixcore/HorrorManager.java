package de.tulixpro.tulixcore;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Enderman;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/** Spooky, non-damaging ambience for the server horror mode. */
public final class HorrorManager {
    private final TulixCore plugin;
    private final Map<UUID, BukkitTask> sessions = new HashMap<>();
    private final Random random = new Random();

    public HorrorManager(TulixCore plugin) {
        this.plugin = plugin;
    }

    public boolean toggle(Player player) {
        UUID id = player.getUniqueId();
        BukkitTask old = sessions.remove(id);
        if (old != null) {
            old.cancel();
            player.removePotionEffect(PotionEffectType.DARKNESS);
            player.sendMessage("§7Horror-Modus §causgeschaltet§7.");
            return false;
        }
        player.sendMessage("§5§lHORROR-MODUS §8» §dDu hörst seltsame Geräusche ...");
        player.playSound(player.getLocation(), Sound.AMBIENT_CAVE, 0.9f, 0.65f);
        BukkitTask task = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> haunt(player), 60L, 120L);
        sessions.put(id, task);
        return true;
    }

    private void haunt(Player player) {
        if (!player.isOnline() || !sessions.containsKey(player.getUniqueId())) {
            stop(player.getUniqueId());
            return;
        }
        player.playSound(player.getLocation(), Sound.AMBIENT_CAVE, 0.65f, 0.55f + random.nextFloat() * 0.35f);
        if (random.nextInt(4) == 0) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 24, 0, true, false, false));
            player.playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_STARE, 0.7f, 0.7f);
            player.spawnParticle(Particle.SOUL, player.getLocation().add(0, 1, 0), 16, 0.45, 0.5, 0.45, 0.02);
        }
        if (random.nextInt(3) == 0) spawnIllusion(player);
    }

    private void spawnIllusion(Player player) {
        Location at = player.getLocation().add(player.getLocation().getDirection().setY(0).normalize().multiply(5));
        at.setY(player.getLocation().getY());
        if (!at.getBlock().isPassable() || !at.clone().add(0, 1, 0).getBlock().isPassable()) return;
        Enderman shadow = player.getWorld().spawn(at, Enderman.class, mob -> {
            mob.setAI(false);
            mob.setSilent(true);
            mob.setInvulnerable(true);
            mob.setPersistent(false);
            mob.setCustomName("§5§lSchatten");
            mob.setCustomNameVisible(false);
        });
        player.playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_STARE, 0.8f, 0.6f);
        player.spawnParticle(Particle.PORTAL, at.clone().add(0, 1, 0), 28, 0.5, 0.8, 0.5, 0.1);
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (shadow.isValid()) shadow.remove();
        }, 50L);
    }

    private void stop(UUID id) {
        BukkitTask task = sessions.remove(id);
        if (task != null) task.cancel();
    }

    public void stopAll() {
        for (BukkitTask task : sessions.values()) task.cancel();
        sessions.clear();
    }
}
