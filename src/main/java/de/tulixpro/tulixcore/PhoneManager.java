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
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Random;
import java.util.UUID;

public final class PhoneManager implements Listener {
    private final TulixCore plugin;
    private final NamespacedKey phoneKey;
    private final Map<UUID, GameState> games = new HashMap<>();
    private final Map<UUID, Integer> highScores = new HashMap<>();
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
        PhoneHolder holder = new PhoneHolder();
        Inventory menu = Bukkit.createInventory(holder, 27, MENU_TITLE);
        holder.inventory = menu;
        menu.setItem(10, button(Material.EMERALD, "§a§lMein Kontostand",
                "§7Aktuell: §e" + String.format(java.util.Locale.GERMANY, "%.2f", plugin.balance(player.getUniqueId())) + " Coins"));
        menu.setItem(12, button(Material.PLAYER_HEAD, "§b§lSpieler online",
                "§7Gerade online: §f" + Bukkit.getOnlinePlayers().size(), "§eKlicken für die Spielerliste"));
        menu.setItem(14, button(Material.CLOCK, "§d§lServerinfo",
                "§7Welt: §f" + player.getWorld().getName(), "§7Spieler: §f" + player.getName()));
        menu.setItem(16, button(Material.FILLED_MAP, "§e§lFotos / Galerie",
                "§7Zeigt Bildkarten aus deinem Inventar"));
        menu.setItem(22, button(Material.FEATHER, "§6§lFlappy Tulix",
                "§7Ein kleines Geschicklichkeitsspiel", "§eKlicken zum Spielen",
                "§7Dein Rekord: §f" + highScores.getOrDefault(player.getUniqueId(), 0)));
        menu.setItem(26, button(Material.BARRIER, "§cSchließen", "§7Handy-Menü schließen"));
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

    private void openGallery(Player player) {
        GalleryHolder holder = new GalleryHolder();
        Inventory gallery = Bukkit.createInventory(holder, 54, "§8§lTulix Galerie");
        holder.inventory = gallery;
        int slot = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == Material.FILLED_MAP && slot < gallery.getSize()) {
                gallery.setItem(slot++, item.clone());
            }
        }
        if (slot == 0) {
            gallery.setItem(22, button(Material.MAP, "§7Noch keine Bilder",
                    "§7Lege gefüllte Karten in dein Inventar,",
                    "§7damit sie hier in der Galerie erscheinen."));
        }
        gallery.setItem(49, button(Material.ARROW, "§eZurück", "§7Zurück zum Handy"));
        player.openInventory(gallery);
    }

    private void startGame(Player player) {
        stopGame(player.getUniqueId());
        GameHolder holder = new GameHolder();
        Inventory board = Bukkit.createInventory(holder, 45, "§0Flappy Tulix");
        holder.inventory = board;
        GameState state = new GameState(player.getUniqueId(), board);
        games.put(player.getUniqueId(), state);
        player.openInventory(board);
        renderGame(state);
        state.task = Bukkit.getScheduler().runTaskTimer(plugin, () -> gameTick(state), 4L, 4L);
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.5f);
    }

    private void gameTick(GameState state) {
        Player player = Bukkit.getPlayer(state.playerId);
        if (player == null || !player.isOnline() || games.get(state.playerId) != state
                || !player.getOpenInventory().getTopInventory().equals(state.inventory)) {
            stopGame(state.playerId);
            return;
        }
        state.gravityCounter++;
        if (state.gravityCounter >= 2) {
            state.gravityCounter = 0;
            state.birdRow++;
        }
        state.pipeCounter++;
        if (state.pipeCounter >= 2) {
            state.pipeCounter = 0;
            state.pipeX--;
            if (state.pipeX < 0) {
                state.pipeX = 8;
                state.gapRow = new Random().nextInt(3) + 1;
            }
        }
        if (state.pipeX == 2 && (state.birdRow < state.gapRow - 1 || state.birdRow > state.gapRow + 1)) {
            finishGame(player, state);
            return;
        }
        if (state.pipeX == 1 && !state.scoredThisPipe) {
            state.score++;
            state.scoredThisPipe = true;
        }
        if (state.pipeX == 8) state.scoredThisPipe = false;
        if (state.birdRow < 0 || state.birdRow >= 5) {
            finishGame(player, state);
            return;
        }
        renderGame(state);
    }

    private void renderGame(GameState state) {
        Inventory inv = state.inventory;
        inv.clear();
        for (int col = 0; col < 9; col++) {
            if (col == state.pipeX) {
                for (int row = 0; row < 5; row++) {
                    if (row < state.gapRow - 1 || row > state.gapRow + 1) {
                        inv.setItem(row * 9 + col, button(Material.GREEN_STAINED_GLASS_PANE, "§2 "));
                    }
                }
            }
        }
        inv.setItem(state.birdRow * 9 + 2, button(Material.YELLOW_WOOL, "§e§l● DU"));
        inv.setItem(40, button(Material.PAPER, "§bPunkte: §f" + state.score,
                "§7Klicke irgendwo ins Spielfeld,",
                "§7um nach oben zu flattern."));
        inv.setItem(44, button(Material.BARRIER, "§cBeenden", "§7Spiel verlassen"));
    }

    private void finishGame(Player player, GameState state) {
        stopGame(state.playerId);
        int best = Math.max(highScores.getOrDefault(state.playerId, 0), state.score);
        highScores.put(state.playerId, best);
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.8f, 0.7f);
        player.sendMessage("§6Flappy Tulix: §f" + state.score + " Punkte §7| Rekord: §e" + best);
        open(player);
    }

    private void stopGame(UUID id) {
        GameState state = games.remove(id);
        if (state != null && state.task != null) state.task.cancel();
    }

    @EventHandler
    public void onMenuClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (top.getHolder() instanceof GameHolder) {
            event.setCancelled(true);
            if (!(event.getWhoClicked() instanceof Player player)) return;
            if (event.getClickedInventory() == null || event.getClickedInventory() != top) return;
            if (event.getSlot() == 44) {
                stopGame(player.getUniqueId());
                player.closeInventory();
                open(player);
            } else {
                GameState state = games.get(player.getUniqueId());
                if (state != null) {
                    state.birdRow = Math.max(0, state.birdRow - 1);
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.4f, 1.8f);
                    renderGame(state);
                }
            }
            return;
        }
        if (top.getHolder() instanceof GalleryHolder) {
            event.setCancelled(true);
            if (event.getWhoClicked() instanceof Player player && event.getSlot() == 49
                    && event.getClickedInventory() == top) open(player);
            return;
        }
        if (!(top.getHolder() instanceof PhoneHolder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() == null || event.getClickedInventory() != top) return;
        switch (event.getSlot()) {
            case 12 -> {
                player.closeInventory();
                player.sendMessage("§b§lTulixPhone §7- §fSpieler online:");
                for (Player online : Bukkit.getOnlinePlayers()) player.sendMessage("§8• §f" + online.getName());
            }
            case 16 -> openGallery(player);
            case 22 -> startGame(player);
            case 26 -> player.closeInventory();
            default -> { }
        }
    }

    @EventHandler
    public void onMenuDrag(InventoryDragEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (holder instanceof PhoneHolder || holder instanceof GalleryHolder || holder instanceof GameHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof GameHolder) {
            stopGame(event.getPlayer().getUniqueId());
        }
    }

    private static final class PhoneHolder implements InventoryHolder {
        private Inventory inventory;
        @Override public Inventory getInventory() { return inventory; }
    }

    private static final class GalleryHolder implements InventoryHolder {
        private Inventory inventory;
        @Override public Inventory getInventory() { return inventory; }
    }

    private static final class GameHolder implements InventoryHolder {
        private Inventory inventory;
        @Override public Inventory getInventory() { return inventory; }
    }

    private static final class GameState {
        private final UUID playerId;
        private final Inventory inventory;
        private int birdRow = 2;
        private int pipeX = 8;
        private int gapRow = 2;
        private int score;
        private int gravityCounter;
        private int pipeCounter;
        private boolean scoredThisPipe;
        private BukkitTask task;
        private GameState(UUID playerId, Inventory inventory) {
            this.playerId = playerId;
            this.inventory = inventory;
        }
    }
}
