package de.tulixpro.tulixcore;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

public final class PhoneManager implements Listener {
    private final TulixCore plugin;
    private final NamespacedKey phoneKey;
    private static final String MENU_TITLE = "§8§lTulixPhone";

    public PhoneManager(TulixCore plugin) {
        this.plugin = plugin;
        this.phoneKey = new NamespacedKey(plugin, "tulix_phone");
    }

    public ItemStack createPhone() {
        ItemStack item = new ItemStack(Material.RECOVERY_COMPASS);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§b§lTulixPhone §7✦");
        meta.setLore(List.of("§7Dein persönliches Server-Handy", "§eRechtsklick zum Öffnen", "§8TulixCore"));
        meta.getPersistentDataContainer().set(phoneKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    private boolean isPhone(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        Byte marker = item.getItemMeta().getPersistentDataContainer().get(phoneKey, PersistentDataType.BYTE);
        return marker != null && marker == (byte) 1;
    }

    @EventHandler
    public void onUse(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (!isPhone(event.getItem())) return;
        event.setCancelled(true);
        open(event.getPlayer());
    }

    public void open(Player player) {
        PhoneMenuHolder holder = new PhoneMenuHolder();
        Inventory menu = Bukkit.createInventory(holder, 27, MENU_TITLE);
        holder.inventory = menu;
        menu.setItem(11, button(Material.EMERALD, "§a§lMein Kontostand",
                "§7Aktuell: §e" + String.format(java.util.Locale.GERMANY, "%.2f", plugin.balance(player.getUniqueId())) + " Coins"));
        menu.setItem(13, button(Material.PLAYER_HEAD, "§b§lSpieler online",
                "§7Gerade online: §f" + Bukkit.getOnlinePlayers().size(),
                "§eKlicken für die Spielerliste"));
        menu.setItem(15, button(Material.CLOCK, "§d§lServerinfo",
                "§7Welt: §f" + player.getWorld().getName(),
                "§7Spieler: §f" + player.getName()));
        menu.setItem(22, button(Material.BARRIER, "§cSchließen", "§7Handy-Menü schließen"));
        player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.8f, 1.4f);
        player.spawnParticle(Particle.END_ROD, player.getLocation().add(0, 1.0, 0), 18, 0.35, 0.45, 0.35, 0.015);
        player.openInventory(menu);
    }

    private ItemStack button(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(List.of(lore));
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler
    public void onMenuClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof PhoneMenuHolder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() == null || event.getClickedInventory() != event.getView().getTopInventory()) return;
        if (event.getSlot() == 13) {
            player.closeInventory();
            player.sendMessage("§b§lTulixPhone §7- §fSpieler online:");
            for (Player online : Bukkit.getOnlinePlayers()) player.sendMessage("§8• §f" + online.getName());
        } else if (event.getSlot() == 22) {
            player.closeInventory();
        }
    }

    @EventHandler
    public void onMenuDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof PhoneMenuHolder) event.setCancelled(true);
    }

    private static final class PhoneMenuHolder implements InventoryHolder {
        private Inventory inventory;
        @Override public Inventory getInventory() { return inventory; }
    }
}
