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

    private File kitsFile, dataFile;
    private FileConfiguration kitsConfig, dataConfig;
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
    }

    private void setupFiles() {
        kitsFile = new File(getDataFolder(), "kits.yml");
        if (!kitsFile.exists()) try { kitsFile.createNewFile(); } catch (IOException ignored) {}
        kitsConfig = YamlConfiguration.loadConfiguration(kitsFile);

        dataFile = new File(getDataFolder(), "data.yml");
        if (!dataFile.exists()) try { dataFile.createNewFile(); } catch (IOException ignored) {}
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);
    }

    private void saveKits() { try { kitsConfig.save(kitsFile); } catch (IOException ignored) {} }
    private void saveData() { try { dataConfig.save(dataFile); } catch (IOException ignored) {} }
    private String color(String s) { return ChatColor.translateAlternateColorCodes('&', s); }
    private String prefix() { return color(getConfig().getString("prefix", "&8» &b&lʜᴜʙ&f&lᴄᴏᴅᴇ &8| &7")); }

    private String formatTime(long s) {
        long h = s / 3600, m = (s % 3600) / 60, sec = s % 60;
        if (h > 0) return h + "g " + m + "m " + sec + "s";
        if (m > 0) return m + "m " + sec + "s";
        return sec + "s";
    }

    public void openKitsGUI(Player p) {
        Inventory inv = Bukkit.createInventory(null, 36, color(getConfig().getString("gui-title", "&8» &b&lᴢᴇꜱᴛᴀᴡʏ ɢʀᴀᴄᴢᴀ")));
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
                Material mat = Material.matchMaterial(sec.getString(kitName + ".icon", "CHEST"));
                if (mat == null) mat = Material.CHEST;

                long cd = sec.getLong(kitName + ".cooldown", 3600);
                boolean hasPerm = p.hasPermission("hubcode.kit." + kitName.toLowerCase()) || p.hasPermission("hubcode.kit.*");
                long left = (dataConfig.getLong(p.getUniqueId() + "." + kitName.toLowerCase(), 0) + cd) - (System.currentTimeMillis() / 1000L);

                ItemStack icon = new ItemStack(mat);
                ItemMeta im = icon.getItemMeta();
                im.setDisplayName(color("&b&l📦 ᴢᴇꜱᴛᴀᴡ: &f&l" + kitName.toUpperCase()));
                List<String> lore = new ArrayList<>();
                lore.add(color("&8&m------------------------"));
                lore.add(color("&8» &7ᴄᴢᴀꜱ ᴏᴅɴᴏᴡɪᴇɴɪᴀ: &b" + formatTime(cd)));
                if (!hasPerm) lore.add(color("&8» &7ꜱᴛᴀᴛᴜꜱ: &c✖ ʙʀᴀᴋ ᴜᴘʀᴀᴡɴɪᴇɴ"));
                else if (left > 0) lore.add(color("&8» &7ᴅᴏꜱᴛᴇᴘɴʏ ᴢᴀ: &e&l" + formatTime(left)));
                else lore.add(color("&8» &7ꜱᴛᴀᴛᴜꜱ: &a&l✔ ɢᴏᴛᴏᴡʏ ᴅᴏ ᴏᴅᴇʙʀᴀɴɪᴀ!"));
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
            for (Object obj : items) if (obj instanceof ItemStack item && s < 36) inv.setItem(s++, item.clone());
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
        save.setItemMeta(sm);
        inv.setItem(40, save);

        List<?> items = kitsConfig.getList("kits." + kitName + ".items");
        if (items != null) {
            int s = 0;
            for (Object obj : items) if (obj instanceof ItemStack item && s < 36) inv.setItem(s++, item.clone());
        }
        editingKit.put(p.getUniqueId(), kitName);
        p.openInventory(inv);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) return true;
        List<String> listArgs = Arrays.asList(args);
        if (listArgs.isEmpty()) { openKitsGUI(p); return true; }

        String sub = listArgs.get(0).toLowerCase();
        if (sub.equals("reload")) {
            if (!p.hasPermission("hubcode.kit.admin")) { p.sendMessage(prefix() + color("&cɴɪᴇ ᴍᴀꜱᴢ ᴜᴘʀᴀᴡɴɪᴇɴ!")); return true; }
            reloadConfig(); setupFiles();
            p.sendMessage(prefix() + color("&aᴘʀᴢᴇʟᴀᴅᴏᴡᴀɴᴏ ᴘʟɪᴋɪ &b&lʜᴜʙᴄᴏᴅᴇᴋɪᴛꜱ&a!"));
            return true;
        }
        if (sub.equals("edytuj") || sub.equals("edit")) {
            if (!p.hasPermission("hubcode.kit.admin")) { p.sendMessage(prefix() + color("&cɴɪᴇ ᴍᴀꜱᴢ ᴜᴘʀᴀᴡɴɪᴇɴ!")); return true; }
            if (listArgs.size() < 2) { p.sendMessage(prefix() + color("&cᴜᴢʏᴄɪᴇ: &f/kit edytuj (nazwa)")); return true; }
            String name = listArgs.get(1).toLowerCase();
            if (!kitsConfig.contains("kits." + name)) { p.sendMessage(prefix() + color("&cᴛᴀᴋɪ ᴢᴇꜱᴛᴀᴡ ɴɪᴇ ɪꜱᴛɴɪᴇᴊᴇ!")); return true; }
            openEditGUI(p, name);
            return true;
        }
        if (sub.equals("stworz") || sub.equals("create")) {
            if (!p.hasPermission("hubcode.kit.admin")) { p.sendMessage(prefix() + color("&cɴɪᴇ ᴍᴀꜱᴢ ᴜᴘʀᴀᴡɴɪᴇɴ!")); return true; }
            if (listArgs.size() < 3) { p.sendMessage(prefix() + color("&cᴜᴢʏᴄɪᴇ: &f/kit stworz (nazwa) (sekundy)")); return true; }
            String name = listArgs.get(1).toLowerCase();
            long cd;
            try { cd = Long.parseLong(listArgs.get(2)); } catch (NumberFormatException e) { p.sendMessage(prefix() + color("&cᴘᴏᴅᴀᴊ ᴘᴏᴘʀᴀᴡɴʏ ᴄᴢᴀꜱ!")); return true; }
            List<ItemStack> items = new ArrayList<>();
            for (ItemStack i : p.getInventory().getContents()) if (i != null && i.getType() != Material.AIR) items.add(i.clone());
            if (items.isEmpty()) { p.sendMessage(prefix() + color("&cᴛᴡᴏᴊ ᴇᴋᴡɪᴘᴜɴᴇᴋ ᴊᴇꜱᴛ ᴘᴜꜱᴛʏ!")); return true; }
            String icon = p.getInventory().getItemInMainHand().getType() != Material.AIR ? p.getInventory().getItemInMainHand().getType().name() : "CHEST";
            kitsConfig.set("kits." + name + ".cooldown", cd);
            kitsConfig.set("kits." + name + ".icon", icon);
            kitsConfig.set("kits." + name + ".items", items);
            saveKits();
            p.sendMessage(prefix() + color("&aꜱᴛᴡᴏʀᴢʏʟᴇꜱ ᴢᴇꜱᴛᴀᴡ &f&l" + name.toUpperCase() + "&a!"));
            return true;
        }
        if (sub.equals("usun") || sub.equals("delete")) {
            if (!p.hasPermission("hubcode.kit.admin")) { p.sendMessage(prefix() + color("&cɴɪᴇ ᴍᴀꜱᴢ ᴜᴘʀᴀᴡɴɪᴇɴ!")); return true; }
                        if (listArgs.size() < 2) { p.sendMessage(prefix() + color("&cᴜᴢʏᴄɪᴇ: &f/kit usun (nazwa)")); return true; }
            String name = listArgs.get(1).toLowerCase();
            if (!kitsConfig.contains("kits." + name)) { p.sendMessage(prefix() + color("&cᴛᴀᴋɪ ᴢᴇꜱᴛᴀᴡ ɴɪᴇ ɪꜱᴛɴɪᴇᴊᴇ!")); return true; }
            kitsConfig.set("kits." + name, null);
            saveKits();
            p.sendMessage(prefix() + color("&cᴜꜱᴜɴɪᴇᴛᴏ ᴢᴇꜱᴛᴀᴡ &f" + name.toUpperCase() + "&c!"));
            return true;
        }
        openKitsGUI(p);
        return true;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        String invTitle = ChatColor.stripColor(e.getView().getTitle());
        String cfgTitle = ChatColor.stripColor(color(getConfig().getString("gui-title", "ᴢᴇꜱᴛᴀᴡʏ ɢʀᴀᴄᴢᴀ")));

        if (invTitle.equals(cfgTitle)) {
            e.setCancelled(true);
            if (e.getClickedInventory() == p.getInventory()) return;
            Map<Integer, String> map = slotMap.get(p.getUniqueId());
            if (map == null || !map.containsKey(e.getSlot())) return;

            String kitName = map.get(e.getSlot());
            if (e.getClick() == ClickType.RIGHT || e.getClick() == ClickType.SHIFT_RIGHT) { openPreviewGUI(p, kitName); return; }
            if (!p.hasPermission("hubcode.kit." + kitName.toLowerCase()) && !p.hasPermission("hubcode.kit.*")) {
                p.sendMessage(prefix() + color("&cɴɪᴇ ᴍᴀꜱᴢ ᴜᴘʀᴀᴡɴɪᴇɴ!")); p.closeInventory(); return;
            }
            long cd = kitsConfig.getLong("kits." + kitName + ".cooldown", 3600);
            long now = System.currentTimeMillis() / 1000L;
            long left = (dataConfig.getLong(p.getUniqueId() + "." + kitName.toLowerCase(), 0) + cd) - now;
            if (left > 0 && !p.hasPermission("hubcode.kit.bypass")) {
                p.sendMessage(prefix() + color("&cᴢᴇꜱᴛᴀᴡ ᴅᴏꜱᴛᴇᴘɴʏ ᴢᴀ &e&l" + formatTime(left) + "&c!")); p.closeInventory(); return;
            }
            List<?> items = kitsConfig.getList("kits." + kitName + ".items");
            if (items != null) {
                for (Object obj : items) if (obj instanceof ItemStack item) {
                    for (ItemStack drop : p.getInventory().addItem(item.clone()).values()) p.getWorld().dropItemNaturally(p.getLocation(), drop);
                }
            }
            dataConfig.set(p.getUniqueId() + "." + kitName.toLowerCase(), now);
            saveData();
            p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.9f, 1.2f);
            p.sendMessage(prefix() + color("&aᴏᴅᴇʙʀᴀʟᴇꜱ ᴢᴇꜱᴛᴀᴡ &b&l" + kitName.toUpperCase() + "&a!"));
            p.closeInventory();
        } else if (invTitle.startsWith("» ᴘᴏᴅɢʟᴀᴅ:")) {
            e.setCancelled(true);
            if (e.getSlot() == 40) openKitsGUI(p);
        } else if (invTitle.startsWith("» ᴇᴅʏᴄᴊᴀ ᴢᴇꜱᴛᴀᴡᴜ:")) {
            if (e.getClickedInventory() != p.getInventory() && e.getSlot() >= 36) {
                e.setCancelled(true);
                if (e.getSlot() == 40) p.closeInventory();
            }
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent e) {
        if (!(e.getPlayer() instanceof Player p)) return;
        String kitName = editingKit.remove(p.getUniqueId());
        if (kitName != null) {
            List<ItemStack> updated = new ArrayList<>();
            for (int i = 0; i < 36; i++) {
                ItemStack item = e.getInventory().getItem(i);
                if (item != null && item.getType() != Material.AIR) updated.add(item.clone());
            }
            kitsConfig.set("kits." + kitName + ".items", updated);
            saveKits();
            p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.9f, 1.3f);
            p.sendMessage(prefix() + color("&aᴢᴀᴘɪꜱᴀɴᴏ ᴢᴍɪᴀɴʏ ᴡ ᴢᴇꜱᴛᴀᴡɪᴇ &b&l" + kitName.toUpperCase() + "&a!"));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        List<String> list = new ArrayList<>();
        List<String> listArgs = Arrays.asList(args);
        if (listArgs.size() == 1 && sender.hasPermission("hubcode.kit.admin")) {
            list.addAll(List.of("stworz", "edytuj", "usun", "reload"));
        } else if (listArgs.size() == 2) {
            ConfigurationSection sec = kitsConfig.getConfigurationSection("kits");
            if (sec != null) list.addAll(sec.getKeys(false));
        }
        return list;
    }
}

