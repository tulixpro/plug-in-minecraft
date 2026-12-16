package de.tulixpro.tulixcore;

import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class AdminListener implements Listener {
    private final TulixCore plugin;

    public AdminListener(TulixCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (!plugin.isFrozen(event.getPlayer().getUniqueId())) return;
        Location from = event.getFrom();
        Location to = event.getTo();
        if (to != null && (from.getX() != to.getX() || from.getY() != to.getY() || from.getZ() != to.getZ())) {
            event.setTo(from);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        // Freeze state is intentionally not persisted across reconnects.
    }
}
