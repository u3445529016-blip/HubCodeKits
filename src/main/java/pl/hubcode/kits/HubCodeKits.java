package pl.hubcode.kits;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class HubCodeKits extends JavaPlugin implements Listener, CommandExecutor, TabCompleter {

    private File kitsFile;
    private FileConfiguration kitsConfig;
    private File dataFile;
    private FileConfiguration dataConfig;
    private final Map<UUID, Map<Integer, String>> slotMap = new HashMap<>();
    private final Map<UUID, String> editingKit = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        setupFiles();
        if (getCommand("kit") != null) {
            getCommand("kit").setExecutor(this);
            getCommand("kit").setTabCompleter(this);
        }
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("HubCodeKits v1.1.0 wlaczony pomyslnie! (.gg/HubCode)");
    }

    private void setupFiles() {
        kitsFile = new File(getDataFolder(), "kits.yml");
        if (!kitsFile.exists()) {
            try { kitsFile.createNewFile(); } catch (IOException e) { e.printStackTrace(); }
        }
        kitsConfig = YamlConfiguration.loadConfiguration(kitsFile);

        dataFile = new File(getDataFolder(), "data.yml");
        if (!dataFile.exists()) {
            try { dataFile.createNewFile(); } catch (IOException e) { e.printStackTrace(); }
        }
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);
    }

    private void saveKits() {
        try { kitsConfig.save(kitsFile); } catch (IOException e) { e.printStackTrace(); }
    }

    private void saveData() {
        try { dataConfig.save(dataFile); } catch (IOException e) { e.printStackTrace(); }
    }

    private String color(String s) {
        return ChatColor.translateAlternateColorCodes('&', s);
    }

    private String prefix() {
        return color(getConfig().getString("prefix", "&8» &b&lʜᴜʙ&f&lᴄᴏᴅᴇ &8| &7"));
    }

    private String formatTime(long seconds) {
        long h = seconds / 3600;
        long m = (seconds % 3600) / 60;
        long s = seconds % 60;
        if (h > 0) return h + "g " + m + "m " + s + "s";
        if (m > 0) return m + "m " + s + "s";
        return s + "s";
    }

    public void openKitsGUI(Player p) {
        String title = color(getConfig().getString("gui-title", "&8» &b&lᴢᴇꜱᴛᴀᴡʏ ɢʀᴀᴄᴢᴀ"));
        Inventory inv = Bukkit.createInventory(null, 36, title);

        ItemStack glass = new ItemStack(Material.BLUE_STAINED_GLASS_PANE);
        ItemMeta gm = glass.getItemMeta();
        gm.setDisplayName(color("&8 "));
        glass.setItemMeta(gm);
        for (int i = 0; i < 36; i++) inv.setItem(i, glass);

        Map<Integer, String> map = new HashMap<>();
        ConfigurationSection sec = kitsConfig.getConfigurationSection("kits");
        int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25};
        int idx = 0;

        if (sec != null) {
            for (String kitName : sec.getKeys(false)) {
                if (idx >= slots.length) break;
                int slot = slots[idx++];
                String matName = sec.getString(kitName + ".icon", "CHEST");
                Material mat = Material.matchMaterial(matName);
                if (mat == null) mat = Material.CHEST;

                long cooldown = sec.getLong(kitName + ".cooldown", 3600);
                String perm = "hubcode.kit." + kitName.toLowerCase();
                boolean hasPerm = p.hasPermission(perm) || p.hasPermission("hubcode.kit.*");

                long lastUsed = dataConfig.getLong(p.getUniqueId() + "." + kitName.toLowerCase(), 0);
                long now = System.currentTimeMillis() / 1000L;
                long left = (lastUsed + cooldown) - now;

                ItemStack icon = new ItemStack(mat);
                ItemMeta im = icon.getItemMeta();
                im.setDisplayName(color("&b&l📦 ᴢᴇꜱᴛᴀᴡ: &f&l" + kitName.toUpperCase()));
                List<String> lore = new ArrayList<>();
                lore.add(color("&8&m------------------------"));
                lore.add(color("&8» &7ᴄᴢᴀꜱ ᴏᴅɴᴏᴡɪᴇɴɪᴀ: &b" + formatTime(cooldown)));
                if (!hasPerm) {
                    lore.add(color("&8» &7ꜱᴛᴀᴛᴜꜱ: &c✖ ʙʀᴀᴋ ᴜᴘʀᴀᴡɴɪᴇɴ"));
                } else if (left > 0) {
                    lore.add(color("&8» &7ᴅᴏꜱᴛᴇᴘɴʏ ᴢᴀ: &e&l" + formatTime(left)));
                } else {
                    lore.add(color("&8» &7ꜱᴛᴀᴛᴜꜱ: &a&l✔ ɢᴏᴛᴏᴡʏ ᴅᴏ ᴏᴅᴇʙʀᴀɴɪᴀ!"));
                }
                lore.add("");
                lore.add(color("&8» &aʟᴘᴍ &8- &7ᴏᴅʙɪᴇʀᴢ ᴢᴇꜱᴛᴀᴡ"));
                lore.add(color("&8» &bᴘᴘᴍ &8- &7ᴘᴏᴅɢʟᴀᴅ ɪᴛᴇᴍᴏᴡ"));
                lore.add(color("&8&m------------------------"));
                im.setLore(lore);
                icon.setItemMeta(im);

                inv.setItem(slot, icon);
                map.put(slot, kitName);
            }
        }
        slotMap.put(p.getUniqueId(), map);
        p.openInventory(inv);
    }

    public void openPreviewGUI(Player p, String kitName) {
        Inventory inv = Bukkit.createInventory(null, 45, color("&8» &3&lᴘᴏᴅɢʟᴀᴅ: &f" + kitName.toUpperCase()));
        ItemStack glass = new ItemStack(Material.LIGHT_BLUE_STAINED_GLASS_PANE);
        ItemMeta gm = glass.getItemMeta();
        gm.setDisplayName(color("&8 "));
        glass.setItemMeta(gm);
        for (int i = 36; i < 45; i++) inv.setItem(i, glass);

        ItemStack back = new ItemStack(Material.ARROW);
        ItemMeta bm = back.getItemMeta();
        bm.setDisplayName(color("&c&l⬅ ᴘᴏᴡʀᴏᴛ ᴅᴏ ᴢᴇꜱᴛᴀᴡᴏᴡ"));
        back.setItemMeta(bm);
        inv.setItem(40, back);

        List<?> items = kitsConfig.getList("kits." + kitName + ".items");
        if (items != null) {
            int s = 0;
            for (Object obj : items) {
                if (obj instanceof ItemStack item && s < 36) {
                    inv.setItem(s++, item.clone());
                }
            }
        }
        p.openInventory(inv);
    }

    public void openEditGUI(Player p, String kitName) {
        Inventory inv = Bukkit.createInventory(null, 45, color("&8» &b&lᴇᴅʏᴄᴊᴀ ᴢᴇꜱᴛᴀᴡᴜ: &f" + kitName.toUpperCase()));
        ItemStack glass = new ItemStack(Material.BLUE_STAINED_GLASS_PANE);
        ItemMeta gm = glass.getItemMeta();
        gm.setDisplayName(color("&8 "));
        glass.setItemMeta(gm);
        for (int i = 36; i < 45; i++) inv.setItem(i, glass);

        ItemStack save = new ItemStack(Material.EMERALD);
        ItemMeta sm = save.getItemMeta();
        sm.setDisplayName(color("&a&l✔ ᴢᴀᴘɪꜱᴢ ᴢᴍɪᴀɴʏ"));
        sm.setLore(List.of(color("&8» &7ᴋʟɪᴋɴɪᴊ ʟᴜʙ ᴢᴀᴍᴋɴɪᴊ ᴏᴋɴᴏ,"), color("&8» &7ᴀʙʏ ᴢᴀᴘɪꜱᴀᴄ ɪᴛᴇᴍʏ ᴡ ᴢᴇꜱᴛᴀᴡɪᴇ!")));
        save.setItemMeta(sm);
        inv.setItem(40, save);

        List<?> items = kitsConfig.getList("kits." + kitName + ".items");
        if (items != null) {
            int s = 0;
            for (Object obj : items) {
                if (obj instanceof ItemStack item && s < 36) {
                    inv.setItem(s++, item.clone());
                }
            }
        }
        editingKit.put(p.getUniqueId(), kitName);
        p.openInventory(inv);
    }

    private void saveEditedInventory(Player p, Inventory inv, String kitName) {
        List<ItemStack> updated = new ArrayList<>();
        for (int i = 0; i < 36; i++) {
            ItemStack item = inv.getItem(i);
            if (item != null && item.getType() != Material.AIR) {
                updated.add(item.clone());
            }
        }
        kitsConfig.set("kits." + kitName + ".items", updated);
        saveKits();
        p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.9f, 1.3f);
        p.sendMessage(prefix() + color("&aᴢᴀᴘɪꜱᴀɴᴏ ᴢᴍɪᴀɴʏ ᴡ ᴢᴇꜱᴛᴀᴡɪᴇ &b&l" + kitName.toUpperCase() + " &8(&7ɪᴛᴇᴍᴏᴡ: &f" + updated.size() + "&8)!"));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) return true;

        if (args.length == 0) {
            openKitsGUI(p);
            return true;
        }

        String sub = args[0].toLowerCase();

        if (sub.equals("reload") || sub.equals("przeladuj")) {
            if (!p.hasPermission("hubcode.kit.admin")) {
                p.sendMessage(prefix() + color("&cɴɪᴇ ᴍᴀꜱᴢ ᴜᴘʀᴀᴡɴɪᴇɴ!"));
                return true;
            }
            reloadConfig();
            setupFiles();
            p.sendMessage(prefix() + color("&aᴘʀᴢᴇʟᴀᴅᴏᴡᴀɴᴏ ᴘʟɪᴋɪ ᴋᴏɴꜰɪɢᴜʀᴀᴄʏᴊɴᴇ &b&lʜᴜʙᴄᴏᴅᴇᴋɪᴛꜱ&a!"));
            return true;
        }

        if (sub.equals("edytuj") || sub.equals("edit")) {
            if (!p.hasPermission("hubcode.kit.admin")) {
                p.sendMessage(prefix() + color("&cɴɪᴇ ᴍᴀꜱᴢ ᴜᴘʀᴀᴡɴɪᴇɴ!"));
                return true;
            }
            if (args.length < 2) {
                p.sendMessage(prefix() + color("&cᴜᴢʏᴄɪᴇ: &f/kit edytuj (nazwa)"));
                return true;
            }
            String name = args[1].toLowerCase();
            if (!kitsConfig.contains("kits." + name)) {
                p.sendMessage(prefix() + color("&cᴛᴀᴋɪ ᴢᴇꜱᴛᴀᴡ ɴɪᴇ ɪꜱᴛɴɪᴇᴊᴇ!"));
