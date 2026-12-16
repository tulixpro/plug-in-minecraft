package de.tulixpro.tulixcore;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.entity.Minecart;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class TulixCore extends JavaPlugin {
    private final Map<UUID, Double> balances = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> vanished = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> frozen = new ConcurrentHashMap<>();
    private WingManager wingManager;
    private PhoneManager phoneManager;
    private HorrorManager horrorManager;
    private File economyFile;
    private YamlConfiguration economy;

    @Override
    public void onEnable() {
        if (!getDataFolder().exists() && !getDataFolder().mkdirs()) {
            getLogger().severe("Datenordner konnte nicht erstellt werden.");
        }
        economyFile = new File(getDataFolder(), "economy.yml");
        economy = YamlConfiguration.loadConfiguration(economyFile);
        for (String key : economy.getKeys(false)) {
            try {
                double loaded = economy.getDouble(key);
                balances.put(UUID.fromString(key), Double.isFinite(loaded) ? Math.max(0.0, loaded) : 0.0);
            } catch (IllegalArgumentException ignored) {
                getLogger().warning("Ungültige UUID in economy.yml: " + key);
            }
        }
        getServer().getPluginManager().registerEvents(new AdminListener(this), this);
        wingManager = new WingManager(this);
        phoneManager = new PhoneManager(this);
        horrorManager = new HorrorManager(this);
        getServer().getPluginManager().registerEvents(phoneManager, this);
        wingManager.start();
        getServer().getScheduler().runTaskTimer(this, this::saveEconomy, 6000L, 6000L);
        getLogger().info("TulixCore wurde aktiviert.");
    }

    @Override
    public void onDisable() {
        if (wingManager != null) wingManager.stop();
        if (horrorManager != null) horrorManager.stopAll();
        saveEconomy();
    }

    public double balance(UUID uuid) {
        return balances.getOrDefault(uuid, 100.0);
    }

    public void setBalance(UUID uuid, double amount) {
        balances.put(uuid, Math.max(0.0, amount));
        saveEconomy();
    }

    private void saveEconomy() {
        if (economy == null || economyFile == null) return;
        for (Map.Entry<UUID, Double> entry : balances.entrySet()) {
            economy.set(entry.getKey().toString(), entry.getValue());
        }
        try {
            economy.save(economyFile);
        } catch (IOException exception) {
            getLogger().severe("Geld konnte nicht gespeichert werden: " + exception.getMessage());
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        return switch (command.getName().toLowerCase(Locale.ROOT)) {
            case "money" -> money(sender, args);
            case "pay" -> pay(sender, args);
            case "baltop" -> baltop(sender);
            case "tadmin" -> admin(sender, args);
            case "phone" -> givePhone(sender);
            case "tnews" -> publishNews(sender, args);
            case "car" -> car(sender, args);
            case "horror" -> horror(sender);
            default -> false;
        };
    }

    private boolean givePhone(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cDiesen Befehl musst du im Spiel nutzen.");
            return true;
        }
        player.getInventory().addItem(phoneManager.createPhone()).values().forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
        player.sendMessage("§bTulixPhone §7wurde dir gegeben. Rechtsklick zum Öffnen!");
        return true;
    }


    private boolean publishNews(CommandSender sender, String[] args) {
        if (!sender.hasPermission("tulixcore.admin")) {
            sender.sendMessage("§cDafür hast du keine Berechtigung.");
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage("§c/tnews <Nachricht>");
            return true;
        }
        String message = String.join(" ", args);
        phoneManager.addNews(message);
        Bukkit.broadcastMessage("§8§m--------------------------------");
        Bukkit.broadcastMessage("§b§l✦ TULIX ANKÜNDIGUNG ✦");
        Bukkit.broadcastMessage("§f" + message);
        Bukkit.broadcastMessage("§8§m--------------------------------");
        for (Player online : Bukkit.getOnlinePlayers()) {
            online.sendTitle("§b§lTULIX NEWS", "§f" + message, 10, 70, 20);
            online.playSound(online.getLocation(), org.bukkit.Sound.BLOCK_NOTE_BLOCK_CHIME, 0.8f, 1.25f);
        }
        return true;
    }

    private boolean horror(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cDiesen Befehl musst du im Spiel nutzen.");
            return true;
        }
        boolean enabled = horrorManager.toggle(player);
        player.sendMessage(enabled ? "§5Horror-Modus aktiviert. §7/horror zum Beenden."
                : "§7Horror-Modus beendet.");
        return true;
    }

    private boolean car(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cDiesen Befehl musst du im Spiel nutzen.");
            return true;
        }
        if (args.length > 0 && args[0].equalsIgnoreCase("remove")) {
            if (player.getVehicle() instanceof Minecart cart && "§bTulix Auto".equals(cart.getCustomName())) {
                cart.remove();
                sender.sendMessage("§7Dein Auto wurde entfernt.");
            } else {
                sender.sendMessage("§cDu sitzt gerade in keinem Tulix Auto.");
            }
            return true;
        }
        var loc = player.getLocation();
        var spawn = loc.clone().add(loc.getDirection().multiply(2));
        if (!spawn.getBlock().getType().name().endsWith("RAIL")) {
            sender.sendMessage("§eFür die erste Auto-Version brauchst du Schienen vor dir.");
            return true;
        }
        Minecart cart = (Minecart) player.getWorld().spawnEntity(spawn, EntityType.MINECART);
        cart.setCustomName("§bTulix Auto");
        cart.setCustomNameVisible(true);
        cart.setMaxSpeed(0.6);
        cart.setSlowWhenEmpty(false);
        cart.addPassenger(player);
        player.sendMessage("§aTulix Auto bereit! §7Steuere es auf Schienen wie eine Lore. /car remove zum Entfernen.");
        return true;
    }

    private boolean money(CommandSender sender, String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("§cKonsole: /money <Spieler>");
                return true;
            }
            sender.sendMessage("§6Guthaben: §e" + format(balance(player.getUniqueId())) + " Coins");
            return true;
        }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        sender.sendMessage("§6Guthaben von " + target.getName() + ": §e" + format(balance(target.getUniqueId())) + " Coins");
        return true;
    }

    private boolean pay(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cNur Spieler können Geld überweisen.");
            return true;
        }
        if (args.length != 2) return false;
        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            sender.sendMessage("§cDieser Spieler ist nicht online.");
            return true;
        }
        if (target.equals(player)) {
            sender.sendMessage("§cDu kannst dir selbst kein Geld überweisen.");
            return true;
        }
        double amount;
        try {
            amount = Double.parseDouble(args[1].replace(',', '.'));
        } catch (NumberFormatException exception) {
            sender.sendMessage("§cBitte gib einen gültigen Betrag ein.");
            return true;
        }
        if (!Double.isFinite(amount) || amount <= 0 || amount > 1_000_000_000) {
            sender.sendMessage("§cDer Betrag muss zwischen 0 und 1.000.000.000 liegen.");
            return true;
        }
        double current = balance(player.getUniqueId());
        if (current < amount) {
            sender.sendMessage("§cDafür hast du nicht genug Geld.");
            return true;
        }
        balances.put(player.getUniqueId(), current - amount);
        balances.put(target.getUniqueId(), balance(target.getUniqueId()) + amount);
        saveEconomy();
        player.sendMessage("§aDu hast " + target.getName() + " §e" + format(amount) + " Coins §aüberwiesen.");
        target.sendMessage("§aDu hast §e" + format(amount) + " Coins §avon " + player.getName() + " erhalten.");
        return true;
    }

    private boolean baltop(CommandSender sender) {
        List<Map.Entry<UUID, Double>> top = new ArrayList<>(balances.entrySet());
        top = top.stream().sorted(Map.Entry.<UUID, Double>comparingByValue(Comparator.reverseOrder())).limit(10).toList();
        sender.sendMessage("§6§l--- TulixCore Geld-Rangliste ---");
        int rank = 1;
        for (Map.Entry<UUID, Double> entry : top) {
            OfflinePlayer player = Bukkit.getOfflinePlayer(entry.getKey());
            sender.sendMessage("§e" + rank++ + ". §f" + (player.getName() == null ? "Unbekannt" : player.getName()) + " §7- §6" + format(entry.getValue()) + " Coins");
        }
        if (top.isEmpty()) sender.sendMessage("§7Noch keine Konten vorhanden.");
        return true;
    }

    private boolean admin(CommandSender sender, String[] args) {
        if (!sender.hasPermission("tulixcore.admin")) {
            sender.sendMessage("§cDafür hast du keine Berechtigung.");
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage("§6TulixCore Admin: heal, feed, fly, vanish, freeze, invsee, endersee, tp, speed, gm, wings, nightvision, repair, hat, workbench, broadcast, clearchat");
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        Player self = sender instanceof Player p ? p : null;
        switch (sub) {
            case "heal", "feed", "fly", "vanish", "speed", "gm" -> {
                Player target = args.length >= 2 ? Bukkit.getPlayerExact(args[1]) : self;
                if (target == null) { sender.sendMessage("§cSpieler nicht gefunden oder Ziel angeben."); return true; }
                switch (sub) {
                    case "heal" -> { target.setHealth(target.getMaxHealth()); target.setFireTicks(0); target.sendMessage("§aDu wurdest geheilt."); }
                    case "feed" -> { target.setFoodLevel(20); target.setSaturation(20); target.sendMessage("§aDein Hunger wurde aufgefüllt."); }
                    case "fly" -> { target.setAllowFlight(!target.getAllowFlight()); target.sendMessage("§aFliegen: " + (target.getAllowFlight() ? "an" : "aus")); }
                    case "vanish" -> {
                        boolean hide = !vanished.getOrDefault(target.getUniqueId(), false);
                        vanished.put(target.getUniqueId(), hide);
                        for (Player online : Bukkit.getOnlinePlayers()) if (!online.equals(target)) {
                            if (hide) online.hidePlayer(this, target); else online.showPlayer(this, target);
                        }
                        target.sendMessage("§aVanish: " + (hide ? "an" : "aus"));
                    }
                    case "speed" -> {
                        if (args.length < 3) { sender.sendMessage("§c/tadmin speed <Spieler> <1-10>"); return true; }
                        try {
                            float speed = Math.max(1, Math.min(10, Integer.parseInt(args[2]))) / 10.0f;
                            if (target.isFlying()) target.setFlySpeed(speed); else target.setWalkSpeed(speed);
                            sender.sendMessage("§aGeschwindigkeit gesetzt.");
                        } catch (NumberFormatException ex) { sender.sendMessage("§cZahl von 1 bis 10 angeben."); }
                    }
                    case "gm" -> {
                        if (args.length < 3) { sender.sendMessage("§c/tadmin gm <Spieler> <survival|creative|adventure|spectator>"); return true; }
                        try { target.setGameMode(GameMode.valueOf(args[2].toUpperCase(Locale.ROOT))); sender.sendMessage("§aSpielmodus geändert."); }
                        catch (IllegalArgumentException ex) { sender.sendMessage("§cUngültiger Spielmodus."); }
                    }
                }
                return true;
            }
            case "nightvision" -> {
                Player target = args.length >= 2 ? Bukkit.getPlayerExact(args[1]) : self;
                if (target == null) { sender.sendMessage("§c/tadmin nightvision [Spieler]"); return true; }
                if (target.hasPotionEffect(PotionEffectType.NIGHT_VISION)) {
                    target.removePotionEffect(PotionEffectType.NIGHT_VISION);
                    target.sendMessage("§7Nachtsicht deaktiviert.");
                } else {
                    target.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 20 * 60 * 60, 0, true, false, true));
                    target.sendMessage("§bNachtsicht aktiviert.");
                }
                return true;
            }
            case "repair" -> {
                if (self == null) { sender.sendMessage("§cDiesen Befehl musst du im Spiel nutzen."); return true; }
                ItemStack held = self.getInventory().getItemInMainHand();
                if (held.getType().isAir()) { sender.sendMessage("§cHalte zuerst einen Gegenstand in der Hand."); return true; }
                ItemMeta meta = held.getItemMeta();
                if (!(meta instanceof Damageable damageable) || damageable.getDamage() <= 0) {
                    sender.sendMessage("§7Dieser Gegenstand muss nicht repariert werden.");
                    return true;
                }
                damageable.setDamage(0);
                held.setItemMeta(meta);
                sender.sendMessage("§aGegenstand repariert.");
                return true;
            }
            case "hat" -> {
                if (self == null) { sender.sendMessage("§cDiesen Befehl musst du im Spiel nutzen."); return true; }
                ItemStack held = self.getInventory().getItemInMainHand();
                if (held.getType().isAir()) { sender.sendMessage("§cHalte zuerst einen Gegenstand in der Hand."); return true; }
                ItemStack oldHelmet = self.getInventory().getHelmet();
                self.getInventory().setHelmet(held);
                self.getInventory().setItemInMainHand(oldHelmet == null ? new ItemStack(org.bukkit.Material.AIR) : oldHelmet);
                sender.sendMessage("§aKopfslot getauscht.");
                return true;
            }
            case "workbench" -> {
                if (self == null) { sender.sendMessage("§cDiesen Befehl musst du im Spiel nutzen."); return true; }
                self.openWorkbench(self.getLocation(), true);
                return true;
            }
            case "freeze" -> {
                if (args.length < 2) { sender.sendMessage("§c/tadmin freeze <Spieler>"); return true; }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) { sender.sendMessage("§cSpieler nicht gefunden."); return true; }
                if (frozen.remove(target.getUniqueId()) == null) frozen.put(target.getUniqueId(), target.getUniqueId());
                sender.sendMessage("§aFreeze für " + target.getName() + ": " + (frozen.containsKey(target.getUniqueId()) ? "an" : "aus"));
                return true;
            }
            case "invsee", "endersee" -> {
                if (self == null || args.length < 2) { sender.sendMessage("§c/tadmin " + sub + " <Spieler> (im Spiel)"); return true; }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) { sender.sendMessage("§cSpieler nicht gefunden."); return true; }
                self.openInventory(sub.equals("invsee") ? target.getInventory() : target.getEnderChest());
                return true;
            }
            case "tp" -> {
                if (self == null || args.length < 2) { sender.sendMessage("§c/tadmin tp <Spieler>"); return true; }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) { sender.sendMessage("§cSpieler nicht gefunden."); return true; }
                self.teleport(target.getLocation()); sender.sendMessage("§aTeleportiert."); return true;
            }
            case "wings" -> {
                Player target = args.length >= 2 ? Bukkit.getPlayerExact(args[1]) : self;
                if (target == null) { sender.sendMessage("§c/tadmin wings [Spieler]"); return true; }
                boolean enabled = wingManager.toggle(target);
                target.sendMessage(enabled ? "§b✦ Animierte Tulix-Flügel aktiviert!" : "§7Animierte Tulix-Flügel deaktiviert.");
                if (!target.equals(sender)) sender.sendMessage("§aFlügel für " + target.getName() + ": " + (enabled ? "an" : "aus"));
                return true;
            }
            case "broadcast" -> {
                if (args.length < 2) { sender.sendMessage("§c/tadmin broadcast <Nachricht>"); return true; }
                Bukkit.broadcastMessage("§6[Admin] §f" + String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length)));
                return true;
            }
            case "clearchat" -> {
                for (Player online : Bukkit.getOnlinePlayers()) for (int i = 0; i < 100; i++) online.sendMessage(" ");
                Bukkit.broadcastMessage("§aDer Chat wurde von einem Admin geleert."); return true;
            }
            default -> { sender.sendMessage("§cUnbekannter Befehl. /tadmin für Hilfe."); return true; }
        }
    }

    private String format(double amount) {
        return String.format(Locale.GERMANY, "%.2f", amount);
    }

    public boolean isFrozen(UUID uuid) { return frozen.containsKey(uuid); }
}
