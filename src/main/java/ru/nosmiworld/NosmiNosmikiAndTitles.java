package ru.nosmiworld;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class NosmiNosmikiAndTitles extends JavaPlugin implements Listener, TabCompleter {

    private File dataFile;
    private FileConfiguration dataConfig;
    private NamespacedKey caseBlockKey;
    private final Set<UUID> spinning = ConcurrentHashMap.newKeySet();
    private static final Pattern HEX_PATTERN = Pattern.compile("&#([A-Fa-f0-9]{6})");

    private static final String TITLE_MAIN = "§8Донат-Магазин | Nosmiworld";
    private static final String TITLE_KITS = "§8Магазин Китов | Nosmiworld";
    private static final String TITLE_CAT_PREFIX = "§8Категория: ";
    private static final String TITLE_TSHOP = "§8Титулы | Nosmiworld";
    private static final String TITLE_CASES = "§8Донат-Кейсы | Nosmiworld";
    private static final String TITLE_SPIN = "§8Открытие кейса...";

    @Override
    public void onEnable() {
        saveDefaultConfig();
        caseBlockKey = new NamespacedKey(this, "nosmi_case_block");
        loadData();
        Bukkit.getPluginManager().registerEvents(this, this);
        if (getCommand("nosmiki") != null) getCommand("nosmiki").setTabCompleter(this);
        if (getCommand("case") != null) getCommand("case").setTabCompleter(this);
        getLogger().info("NosmiNosmikiAndTitles v1.0 успешно запущен!");
    }

    private void loadData() {
        dataFile = new File(getDataFolder(), "players.yml");
        if (!dataFile.exists()) {
            try {
                dataFile.getParentFile().mkdirs();
                dataFile.createNewFile();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);
    }

    private void saveData() {
        try {
            dataConfig.save(dataFile);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public long getNosmiki(UUID uuid) {
        return dataConfig.getLong("players." + uuid + ".balance", 0L);
    }

    public void setNosmiki(UUID uuid, long amount) {
        dataConfig.set("players." + uuid + ".balance", Math.max(0L, amount));
        saveData();
    }

    public void addNosmiki(UUID uuid, long amount) {
        setNosmiki(uuid, getNosmiki(uuid) + amount);
    }

    public int getKeys(UUID uuid, String caseId) {
        return dataConfig.getInt("players." + uuid + ".keys." + caseId, 0);
    }

    public void setKeys(UUID uuid, String caseId, int amount) {
        dataConfig.set("players." + uuid + ".keys." + caseId, Math.max(0, amount));
        saveData();
    }
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String cmd = command.getName().toLowerCase();

        if (cmd.equals("nosmiki")) {
            if (args.length == 0) {
                if (sender instanceof Player p) {
                    p.sendMessage(color("&#FFD700[Носмики] &fВаш баланс: &#00FF80" + getNosmiki(p.getUniqueId()) + " носмиков &8(100 шт. = 1₽)"));
                } else {
                    sender.sendMessage(color("&cИспользуйте: /nosmiki <give|set|clear> <игрок> [сумма]"));
                }
                return true;
            }
            if (!sender.isOp() && !sender.hasPermission("nosmiki.admin")) {
                sender.sendMessage(color("&#FF0055[Носмики] &cУ вас нет прав управлять валютой!"));
                return true;
            }
            String sub = args[0].toLowerCase();
            if (sub.equals("reload")) {
                reloadConfig();
                loadData();
                sender.sendMessage(color("&#00FF80[Носмики] &fКонфигурация перезагружена!"));
                return true;
            }
            if (args.length < 2) {
                sender.sendMessage(color("&#FF0055[Носмики] &cИспользование: /nosmiki <give|set|clear> <игрок> [сумма]"));
                return true;
            }
            Player target = Bukkit.getPlayer(args[1]);
            if (target == null) {
                sender.sendMessage(color("&#FF0055[Носмики] &cИгрок не найден в сети!"));
                return true;
            }
            if (sub.equals("clear")) {
                setNosmiki(target.getUniqueId(), 0);
                sender.sendMessage(color("&#00FF80[Носмики] &fБаланс игрока &#FFAA00" + target.getName() + " &fобнулён."));
                return true;
            }
            if (args.length < 3) {
                sender.sendMessage(color("&#FF0055[Носмики] &cУкажите сумму носмиков!"));
                return true;
            }
            long amount;
            try { amount = Long.parseLong(args[2]); } catch (NumberFormatException e) {
                sender.sendMessage(color("&#FF0055[Носмики] &cНекорректное число!"));
                return true;
            }
            if (sub.equals("give")) {
                addNosmiki(target.getUniqueId(), amount);
                sender.sendMessage(color("&#00FF80[Носмики] &fВы выдали &#FFD700" + amount + " носмиков &fигроку &#FFAA00" + target.getName()));
                target.sendMessage(color("&#FFD700[Носмики] &fВам зачислено &#00FF80+" + amount + " носмиков&f! Магазин: &#FFAA00/nshop"));
            } else if (sub.equals("set")) {
                setNosmiki(target.getUniqueId(), amount);
                sender.sendMessage(color("&#00FF80[Носмики] &fВы установили баланс &#FFD700" + amount + " носмиков &fигроку &#FFAA00" + target.getName()));
            }
            return true;
        }

        if (cmd.equals("case")) {
            if (args.length == 0) {
                if (sender instanceof Player p) openCasesMenu(p);
                return true;
            }
            if (!sender.isOp() && !sender.hasPermission("nosmiki.admin")) {
                sender.sendMessage(color("&#FF0055[Кейсы] &cУ вас нет прав!"));
                return true;
            }
            String sub = args[0].toLowerCase();
            if (sub.equals("give")) {
                if (args.length < 4) {
                    sender.sendMessage(color("&#FF0055[Кейсы] &cИспользование: /case give <игрок> <super|free> <кол-во>"));
                    return true;
                }
                Player target = Bukkit.getPlayer(args[1]);
                String cId = args[2].toLowerCase();
                if (target == null || !getConfig().contains("cases." + cId)) {
                    sender.sendMessage(color("&#FF0055[Кейсы] &cИгрок не в сети или неверный кейс (super / free)!"));
                    return true;
                }
                int cnt;
                try { cnt = Math.max(1, Integer.parseInt(args[3])); } catch (NumberFormatException e) {
                    sender.sendMessage(color("&#FF0055[Кейсы] &cНекорректное число!"));
                    return true;
                }
                setKeys(target.getUniqueId(), cId, getKeys(target.getUniqueId(), cId) + cnt);
                String cName = getConfig().getString("cases." + cId + ".name", cId);
                sender.sendMessage(color("&#00FF80[Кейсы] &fВы выдали &e" + cnt + " шт. &fключей от " + cName + " &fигроку &#FFAA00" + target.getName()));
                target.sendMessage(color("&#FFD700[Кейсы] &fВы получили &e" + cnt + " шт. &fключей от " + cName + "&f! Открыть: &#FFAA00/case"));
                return true;
            }
            if (sub.equals("get")) {
                if (!(sender instanceof Player p)) return true;
                if (args.length < 2 || !getConfig().contains("cases." + args[1].toLowerCase())) {
                    p.sendMessage(color("&#FF0055[Кейсы] &cИспользование: /case get <super|free>"));
                    return true;
                }
                String cId = args[1].toLowerCase();
                String cName = getConfig().getString("cases." + cId + ".name", cId);
                Material mat = Material.matchMaterial(getConfig().getString("cases." + cId + ".material", "ENDER_CHEST"));
                if (mat == null) mat = Material.ENDER_CHEST;

                ItemStack blockItem = makeItem(mat, "&fБлок кейса: " + cName,
                        Arrays.asList("&7Поставьте этот блок на землю,", "&7чтобы превратить его в кейс!", "&8(Shift + ЛКМ админом — убрать)"));
                ItemMeta meta = blockItem.getItemMeta();
                if (meta != null) {
                    meta.getPersistentDataContainer().set(caseBlockKey, PersistentDataType.STRING, cId);
                    blockItem.setItemMeta(meta);
                }
                p.getInventory().addItem(blockItem);
                p.sendMessage(color("&#00FF80[Кейсы] &fВы получили блок кейса " + cName + "&f! Поставьте его в нужное место."));
                return true;
            }
            return true;
        }

        if (!(sender instanceof Player player)) return true;

        if (cmd.equals("nshop")) { openMainShop(player); return true; }
        if (cmd.equals("tshop")) { openTitleShop(player); return true; }

        if (cmd.equals("kit")) {
            if (args.length == 0) { openKitsMenu(player); return true; }
            String kitId = args[0].toLowerCase();
            if (!getConfig().contains("kits." + kitId)) {
                player.sendMessage(color("&#FF0055[Киты] &cДоступные киты: &ekiller&c, &ekiborg&c, &ebog"));
                return true;
            }
            String perm = getConfig().getString("kits." + kitId + ".permission", "nosmiki.kit." + kitId);
            boolean bought = dataConfig.getBoolean("players." + player.getUniqueId() + ".kits." + kitId, false);
            if (!player.isOp() && !bought && !player.hasPermission(perm)) {
                String kitName = getConfig().getString("kits." + kitId + ".name", kitId);
                player.sendMessage(color("&#FF0055[Киты] &cВы не купили кит " + kitName + "&c! Купить можно в &#FFAA00/nshop"));
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
                return true;
            }
            long lastClaim = dataConfig.getLong("players." + player.getUniqueId() + ".kit_cd." + kitId, 0L);
            long cdMillis = getConfig().getLong("kit-cooldown", 86400L) * 1000L;
            long left = (lastClaim + cdMillis) - System.currentTimeMillis();
            if (!player.isOp() && left > 0) {
                player.sendMessage(color("&#FF0055[Киты] &cКит перезаряжается! Осталось: &#FFAA00" + (left / 3600000L) + "ч. " + ((left % 3600000L) / 60000L) + "м."));
                return true;
            }
            dataConfig.set("players." + player.getUniqueId() + ".kit_cd." + kitId, System.currentTimeMillis());
            saveData();
            for (String c : getConfig().getStringList("kits." + kitId + ".commands")) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), c.replace("%player%", player.getName()));
            }
            player.sendMessage(color("&#00FF80[Киты] &fВы получили набор " + getConfig().getString("kits." + kitId + ".name", kitId) + "&f!"));
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);
            return true;
        }
        return true;
    }
    @EventHandler
    public void onCaseBlockPlace(BlockPlaceEvent event) {
        ItemMeta meta = event.getItemInHand().getItemMeta();
        if (meta == null) return;
        String cId = meta.getPersistentDataContainer().get(caseBlockKey, PersistentDataType.STRING);
        if (cId == null) return;

        Player p = event.getPlayer();
        if (!p.isOp() && !p.hasPermission("nosmiki.admin")) {
            event.setCancelled(true);
            return;
        }
        Block b = event.getBlockPlaced();
        String locKey = b.getWorld().getName() + "_" + b.getX() + "_" + b.getY() + "_" + b.getZ();
        dataConfig.set("placed_cases." + locKey, cId);
        saveData();

        String cName = getConfig().getString("cases." + cId + ".name", cId);
        p.sendMessage(color("&#00FF80[Кейсы] &fБлок кейса " + cName + " &fуспешно установлен!"));
        b.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, b.getLocation().add(0.5, 1.0, 0.5), 35, 0.4, 0.4, 0.4, 0.1);
        b.getWorld().playSound(b.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1f, 1.3f);
    }

    @EventHandler
    public void onCaseBlockInteract(PlayerInteractEvent event) {
        if (event.getClickedBlock() == null) return;
        Block b = event.getClickedBlock();
        String locKey = b.getWorld().getName() + "_" + b.getX() + "_" + b.getY() + "_" + b.getZ();
        String cId = dataConfig.getString("placed_cases." + locKey);
        if (cId == null) return;

        Player p = event.getPlayer();
        if (event.getAction() == Action.LEFT_CLICK_BLOCK && p.isSneaking() && (p.isOp() || p.hasPermission("nosmiki.admin"))) {
            dataConfig.set("placed_cases." + locKey, null);
            saveData();
            b.setType(Material.AIR);
            p.sendMessage(color("&#FFAA00[Кейсы] &fБлок кейса удалён."));
            event.setCancelled(true);
            return;
        }

        if (event.getAction() == Action.RIGHT_CLICK_BLOCK || event.getAction() == Action.LEFT_CLICK_BLOCK) {
            event.setCancelled(true);
            openCasesMenu(p);
        }
    }

    @EventHandler
    public void onCaseBlockBreak(BlockBreakEvent event) {
        Block b = event.getBlock();
        String locKey = b.getWorld().getName() + "_" + b.getX() + "_" + b.getY() + "_" + b.getZ();
        if (dataConfig.contains("placed_cases." + locKey)) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(color("&#FF0055[Кейсы] &cНельзя сломать кейс! Админ может убрать его через Shift + ЛКМ."));
        }
    }

    private void openCasesMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, TITLE_CASES);
        fillBorder(inv, Material.BLACK_STAINED_GLASS_PANE, Material.PURPLE_STAINED_GLASS_PANE);

        addCaseIcon(inv, player, "super", 11);
        addCaseIcon(inv, player, "free", 15);

        inv.setItem(22, makeItem(Material.SUNFLOWER, "&#FFD700&lМагазин носмиков (/nshop)",
                Collections.singletonList("&7Купить ключи от Фри ДК за 8,000 носмиков")));
        player.openInventory(inv);
    }

    private void addCaseIcon(Inventory inv, Player player, String cId, int slot) {
        String name = getConfig().getString("cases." + cId + ".name", cId);
        Material mat = Material.matchMaterial(getConfig().getString("cases." + cId + ".material", "CHEST"));
        if (mat == null) mat = Material.CHEST;
        int keys = getKeys(player.getUniqueId(), cId);
        boolean buyable = getConfig().getBoolean("cases." + cId + ".buyable", false);
        long price = getConfig().getLong("cases." + cId + ".price", 8000L);

        List<String> lore = new ArrayList<>(getConfig().getStringList("cases." + cId + ".lore"));
        lore.add("");
        lore.add("&fВаших ключей: &#00FF80" + keys + " шт.");
        if (keys > 0) {
            lore.add("&aЛКМ &7— открыть кейс!");
        } else if (buyable) {
            lore.add("&eПКМ &7— купить 1 ключ за &#FFD700" + price + " носмиков");
        } else {
            lore.add("&cЭтот кейс нельзя купить за носмики!");
        }
        inv.setItem(slot, makeItem(mat, name, lore));
    }

    private void startCaseSpin(Player player, String cId) {
        if (spinning.contains(player.getUniqueId())) return;
        ConfigurationSection rewardsSec = getConfig().getConfigurationSection("cases." + cId + ".rewards");
        if (rewardsSec == null) return;

        List<String> pool = new ArrayList<>();
        for (String rKey : rewardsSec.getKeys(false)) {
            int chance = Math.max(1, rewardsSec.getInt(rKey + ".chance", 10));
            for (int i = 0; i < chance; i++) pool.add(rKey);
        }
        if (pool.isEmpty()) return;

        Random rnd = new Random();
        String winKey = pool.get(rnd.nextInt(pool.size()));

        spinning.add(player.getUniqueId());
        Inventory spinInv = Bukkit.createInventory(null, 27, TITLE_SPIN);
        fillBorder(spinInv, Material.GRAY_STAINED_GLASS_PANE, Material.YELLOW_STAINED_GLASS_PANE);
        spinInv.setItem(4, makeItem(Material.HOPPER, "&#FFD700▼ ВАШ ПРИЗ ▼", Collections.emptyList()));
        spinInv.setItem(22, makeItem(Material.HOPPER, "&#FFD700▲ ВАШ ПРИЗ ▲", Collections.emptyList()));
        player.openInventory(spinInv);

        List<String> keysList = new ArrayList<>(rewardsSec.getKeys(false));

        new BukkitRunnable() {
            int step = 0;
            final int totalSteps = 22;

            @Override
            public void run() {
                if (!player.isOnline()) {
                    spinning.remove(player.getUniqueId());
                    cancel();
                    return;
                }
                for (int slot = 10; slot <= 16; slot++) {
                    String rKey = (step >= totalSteps && slot == 13) ? winKey : keysList.get(rnd.nextInt(keysList.size()));
                    String rName = rewardsSec.getString(rKey + ".name", rKey);
                    Material rMat = Material.matchMaterial(rewardsSec.getString(rKey + ".material", "NETHER_STAR"));
                    if (rMat == null) rMat = Material.NETHER_STAR;
                    spinInv.setItem(slot, makeItem(rMat, rName, Collections.emptyList()));
                }
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.4f);

                if (step >= totalSteps) {
                    spinning.remove(player.getUniqueId());
                    cancel();
                    String winName = rewardsSec.getString(winKey + ".name", winKey);
                    String caseName = getConfig().getString("cases." + cId + ".name", cId);
                    for (String cmd : rewardsSec.getStringList(winKey + ".commands")) {
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd.replace("%player%", player.getName()));
                    }
                    player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1.1f);
                    Bukkit.broadcast(color("&#FFD700&l[Кейсы] &fИгрок &#FFAA00" + player.getName() + " &fоткрыл " + caseName + " &fи выбил " + winName + "&f!"));

                    Firework fw = player.getWorld().spawn(player.getLocation().add(0, 1, 0), Firework.class);
                    FireworkMeta fwm = fw.getFireworkMeta();
                    fwm.addEffect(FireworkEffect.builder().withColor(Color.ORANGE, Color.YELLOW).withFade(Color.RED).with(FireworkEffect.Type.BALL_LARGE).build());
                    fwm.setPower(1);
                    fw.setFireworkMeta(fwm);
                }
                step++;
            }
        }.runTaskTimer(this, 0L, 3L);
    }
    private void openMainShop(Player player) {
        Inventory inv = Bukkit.createInventory(null, 45, TITLE_MAIN);
        fillBorder(inv, Material.BLACK_STAINED_GLASS_PANE, Material.ORANGE_STAINED_GLASS_PANE);

        long bal = getNosmiki(player.getUniqueId());
        inv.setItem(4, makeItem(Material.SUNFLOWER, "&#FFD700&lВаш баланс: &#00FF80" + bal + " носмиков",
                Arrays.asList("&7Курс сервера: &#FFAA00100 носмиков = 1₽", "", "&eВыберите нужную категорию ниже:")));

        inv.setItem(20, makeItem(Material.NETHERITE_CHESTPLATE, "&#FF3333&lДонат-Киты",
                Arrays.asList("&7Уникальные наборы экипировки:", "&8▪ &#FF3333Убийца &7(30,000 носмиков)", "&8▪ &#00E5FFКиборг &7(50,000 носмиков)", "&8▪ &#FFD700БОГ &7(70,000 носмиков)", "", "&aНажмите, чтобы открыть")));

        inv.setItem(21, makeItem(Material.NETHERITE_SCRAP, "&#FF0055&lТрапки и Скины",
                Arrays.asList("&7Редкие ловушки и свитки скинов", "&7(Трапка WOW, Смерти, Богская)", "", "&aНажмите, чтобы открыть")));

        inv.setItem(22, makeItem(Material.TOTEM_OF_UNDYING, "&#FFD700&lТалисманы и Руны",
                Arrays.asList("&7Мощные артефакты для PvP", "", "&aНажмите, чтобы открыть")));

        inv.setItem(23, makeItem(Material.ENDER_CHEST, "&#AA00FF&lДонат-Кейсы",
                Arrays.asList("&7Купить ключи от Фри ДК (8,000 носмиков)", "&7Открыть кейсы: &#FFAA00/case", "", "&aНажмите, чтобы открыть")));

        inv.setItem(24, makeItem(Material.GOLD_INGOT, "&#00FF80&lУслуги и Валюта",
                Arrays.asList("&7Игровая валюта и полезные услуги", "", "&aНажмите, чтобы открыть")));

        inv.setItem(40, makeItem(Material.NAME_TAG, "&#00E5FF&lМагазин Титулов (/tshop)",
                Arrays.asList("&7Купить и надеть красивый титул в чат", "", "&eНажмите, чтобы перейти")));

        player.openInventory(inv);
    }

    private void openKitsMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, TITLE_KITS);
        fillBorder(inv, Material.GRAY_STAINED_GLASS_PANE, Material.RED_STAINED_GLASS_PANE);

        addKitIcon(inv, player, "killer", 11, Material.DIAMOND_SWORD);
        addKitIcon(inv, player, "kiborg", 13, Material.NETHERITE_SWORD);
        addKitIcon(inv, player, "bog", 15, Material.TOTEM_OF_UNDYING);

        inv.setItem(22, makeItem(Material.ARROW, "&#FFAA00← Назад в меню", Collections.emptyList()));
        player.openInventory(inv);
    }

    private void addKitIcon(Inventory inv, Player player, String id, int slot, Material mat) {
        String name = getConfig().getString("kits." + id + ".name", id);
        long price = getConfig().getLong("kits." + id + ".price", 30000L);
        boolean bought = dataConfig.getBoolean("players." + player.getUniqueId() + ".kits." + id, false) || player.isOp();

        List<String> lore = new ArrayList<>();
        lore.add("&7Эксклюзивный донат-набор");
        lore.add("");
        lore.add("&fЦена: &#FFD700" + price + " носмиков");
        lore.add("&fКоманда: &#FFAA00/kit " + id);
        lore.add("");
        if (bought) lore.add("&a✔ КУПЛЕНО &7(Нажмите, чтобы получить)");
        else lore.add("&eНажмите ЛКМ, чтобы купить!");
        inv.setItem(slot, makeItem(mat, "&fКит " + name, lore));
    }

    private void openCategoryMenu(Player player, String catKey, String catTitle) {
        Inventory inv = Bukkit.createInventory(null, 36, TITLE_CAT_PREFIX + catTitle);
        fillBorder(inv, Material.BLACK_STAINED_GLASS_PANE, Material.YELLOW_STAINED_GLASS_PANE);

        ConfigurationSection sec = getConfig().getConfigurationSection("shop-items." + catKey);
        if (sec != null) {
            int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25};
            int i = 0;
            for (String itemKey : sec.getKeys(false)) {
                if (i >= slots.length) break;
                Material mat = Material.matchMaterial(sec.getString(itemKey + ".material", "PAPER"));
                if (mat == null) mat = Material.PAPER;
                String name = sec.getString(itemKey + ".name", itemKey);
                long price = sec.getLong(itemKey + ".price", 1000L);
                List<String> lore = new ArrayList<>(sec.getStringList(itemKey + ".lore"));
                lore.add("");
                lore.add("&fЦена: &#FFD700" + price + " носмиков");
                lore.add("&aНажмите, чтобы купить!");
                lore.add("&8ID:" + catKey + "." + itemKey);
                inv.setItem(slots[i++], makeItem(mat, name, lore));
            }
        }
        inv.setItem(31, makeItem(Material.ARROW, "&#FFAA00← Назад в магазин", Collections.emptyList()));
        player.openInventory(inv);
    }

    private void openTitleShop(Player player) {
        Inventory inv = Bukkit.createInventory(null, 45, TITLE_TSHOP);
        fillBorder(inv, Material.BLACK_STAINED_GLASS_PANE, Material.CYAN_STAINED_GLASS_PANE);

        String activeTitle = dataConfig.getString("players." + player.getUniqueId() + ".active_title", "");
        ConfigurationSection sec = getConfig().getConfigurationSection("titles");
        if (sec != null) {
            int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25};
            int i = 0;
            for (String tKey : sec.getKeys(false)) {
                if (i >= slots.length) break;
                String disp = sec.getString(tKey + ".display", tKey);
                long price = sec.getLong(tKey + ".price", 2000L);
                boolean owned = dataConfig.getBoolean("players." + player.getUniqueId() + ".titles." + tKey, false) || player.isOp();
                boolean isEquipped = activeTitle.equals(tKey);

                List<String> lore = new ArrayList<>();
                lore.add("&7Вид в чате: " + disp + " &f" + player.getName());
                lore.add("");
                if (isEquipped) {
                    lore.add("&a✔ СЕЙЧАС НАДЕТ");
                    lore.add("&cПКМ &7- снять титул");
                } else if (owned) {
                    lore.add("&e● КУПЛЕНО");
                    lore.add("&aЛКМ &7- надеть титул");
                } else {
                    lore.add("&fЦена: &#FFD700" + price + " носмиков");
                    lore.add("&eЛКМ &7- купить титул");
                }
                lore.add("&8TID:" + tKey);
                inv.setItem(slots[i++], makeItem(Material.NAME_TAG, disp, lore));
            }
        }
        inv.setItem(40, makeItem(Material.BARRIER, "&#FF5555Снять текущий титул", Collections.emptyList()));
        player.openInventory(inv);
    }
    @EventHandler
    public void onMenuClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String title = event.getView().getTitle();
        if (!title.equals(TITLE_MAIN) && !title.equals(TITLE_KITS)
                && !title.startsWith(TITLE_CAT_PREFIX) && !title.equals(TITLE_TSHOP)
                && !title.equals(TITLE_CASES) && !title.equals(TITLE_SPIN)) return;

        event.setCancelled(true);
        if (title.equals(TITLE_SPIN)) return;

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;
        int slot = event.getRawSlot();

        if (title.equals(TITLE_CASES)) {
            if (slot == 22) { openMainShop(player); return; }
            String cId = (slot == 11) ? "super" : (slot == 15 ? "free" : null);
            if (cId == null) return;

            int keys = getKeys(player.getUniqueId(), cId);
            if (event.isLeftClick() && keys > 0) {
                setKeys(player.getUniqueId(), cId, keys - 1);
                startCaseSpin(player, cId);
                return;
            }
            if (event.isRightClick() && getConfig().getBoolean("cases." + cId + ".buyable", false)) {
                long price = getConfig().getLong("cases." + cId + ".price", 8000L);
                long bal = getNosmiki(player.getUniqueId());
                if (bal < price) {
                    player.sendMessage(color("&#FF0055[Кейсы] &cНедостаточно носмиков! Нужно: &#FFD700" + price + " шт."));
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
                    return;
                }
                setNosmiki(player.getUniqueId(), bal - price);
                setKeys(player.getUniqueId(), cId, keys + 1);
                player.sendMessage(color("&#00FF80[Кейсы] &fВы купили 1 ключ от " + getConfig().getString("cases." + cId + ".name", cId) + "&f!"));
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);
                openCasesMenu(player);
            } else {
                player.sendMessage(color("&#FF0055[Кейсы] &cУ вас нет ключей от этого кейса!"));
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
            }
            return;
        }

        if (title.equals(TITLE_MAIN)) {
            if (slot == 20) openKitsMenu(player);
            else if (slot == 21) openCategoryMenu(player, "traps", "Трапки и Скины");
            else if (slot == 22) openCategoryMenu(player, "talismans", "Талисманы и Руны");
            else if (slot == 23) openCategoryMenu(player, "cases", "Донат-Кейсы");
            else if (slot == 24) openCategoryMenu(player, "services", "Услуги и Валюта");
            else if (slot == 40) openTitleShop(player);
            return;
        }

        if (title.equals(TITLE_KITS)) {
            if (slot == 22) { openMainShop(player); return; }
            String kitId = switch (slot) { case 11 -> "killer"; case 13 -> "kiborg"; case 15 -> "bog"; default -> null; };
            if (kitId == null) return;

            boolean bought = dataConfig.getBoolean("players." + player.getUniqueId() + ".kits." + kitId, false) || player.isOp();
            if (bought) { player.closeInventory(); player.performCommand("kit " + kitId); return; }

            long price = getConfig().getLong("kits." + kitId + ".price", 30000L);
            long bal = getNosmiki(player.getUniqueId());
            if (bal < price) {
                player.sendMessage(color("&#FF0055[Магазин] &cНедостаточно носмиков! Нужно: &#FFD700" + price + " шт."));
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
                return;
            }
            setNosmiki(player.getUniqueId(), bal - price);
            dataConfig.set("players." + player.getUniqueId() + ".kits." + kitId, true);
            saveData();
            player.sendMessage(color("&#00FF80[Магазин] &fВы купили кит " + getConfig().getString("kits." + kitId + ".name", kitId) + "&f!"));
            player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1.2f);
            openKitsMenu(player);
            return;
        }

        if (title.startsWith(TITLE_CAT_PREFIX)) {
            if (slot == 31) { openMainShop(player); return; }
            ItemMeta meta = clicked.getItemMeta();
            if (meta == null || meta.getLore() == null) return;
            for (String line : meta.getLore()) {
                if (line.contains("ID:")) {
                    String path = line.substring(line.indexOf("ID:") + 3).trim();
                    long price = getConfig().getLong("shop-items." + path + ".price", 1000L);
                    long bal = getNosmiki(player.getUniqueId());
                    if (bal < price) {
                        player.sendMessage(color("&#FF0055[Магазин] &cНедостаточно носмиков! Нужно: &#FFD700" + price + " шт."));
                        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
                        return;
                    }
                    setNosmiki(player.getUniqueId(), bal - price);
                    for (String cmd : getConfig().getStringList("shop-items." + path + ".commands")) {
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd.replace("%player%", player.getName()));
                    }
                    player.sendMessage(color("&#00FF80[Магазин] &fВы купили " + getConfig().getString("shop-items." + path + ".name", path) + "&f!"));
                    player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);
                    return;
                }
            }
        }

        if (title.equals(TITLE_TSHOP)) {
            if (slot == 40) {
                dataConfig.set("players." + player.getUniqueId() + ".active_title", "");
                saveData();
                player.sendMessage(color("&#FFAA00[Титулы] &fВы сняли активный титул."));
                openTitleShop(player);
                return;
            }
            ItemMeta meta = clicked.getItemMeta();
            if (meta == null || meta.getLore() == null) return;
            for (String line : meta.getLore()) {
                if (line.contains("TID:")) {
                    String tKey = line.substring(line.indexOf("TID:") + 4).trim();
                    boolean owned = dataConfig.getBoolean("players." + player.getUniqueId() + ".titles." + tKey, false) || player.isOp();
                    if (owned) {
                        if (event.isRightClick()) {
                            dataConfig.set("players." + player.getUniqueId() + ".active_title", "");
                            saveData();
                            player.sendMessage(color("&#FFAA00[Титулы] &fТитул снят."));
                        } else {
                            dataConfig.set("players." + player.getUniqueId() + ".active_title", tKey);
                            saveData();
                            player.sendMessage(color("&#00FF80[Титулы] &fВы надели титул " + getConfig().getString("titles." + tKey + ".display", tKey) + "&f!"));
                        }
                        openTitleShop(player);
                        return;
                    }
                    long price = getConfig().getLong("titles." + tKey + ".price", 2000L);
                    long bal = getNosmiki(player.getUniqueId());
                    if (bal < price) {
                        player.sendMessage(color("&#FF0055[Титулы] &cНедостаточно носмиков! Нужно: &#FFD700" + price + " шт."));
                        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
                        return;
                    }
                    setNosmiki(player.getUniqueId(), bal - price);
                    dataConfig.set("players." + player.getUniqueId() + ".titles." + tKey, true);
                    dataConfig.set("players." + player.getUniqueId() + ".active_title", tKey);
                    saveData();
                    player.sendMessage(color("&#00FF80[Титулы] &fВы купили и надели титул " + getConfig().getString("titles." + tKey + ".display", tKey) + "&f!"));
                    player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1.2f);
                    openTitleShop(player);
                    return;
                }
            }
        }
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        Player p = event.getPlayer();
        String active = dataConfig.getString("players." + p.getUniqueId() + ".active_title", "");
        if (!active.isEmpty() && getConfig().contains("titles." + active)) {
            String disp = getConfig().getString("titles." + active + ".display", "");
            String coloredTitle = LegacyComponentSerializer.legacySection().serialize(color(disp));
            event.setFormat(coloredTitle + " §r" + event.getFormat());
        }
    }

    private void fillBorder(Inventory inv, Material fill, Material corner) {
        int size = inv.getSize();
        ItemStack fillItem = makeItem(fill, " ", Collections.emptyList());
        ItemStack cornerItem = makeItem(corner, "&#FFAA00✦ Nosmiworld ✦", Collections.emptyList());
        for (int i = 0; i < size; i++) {
            if (i < 9 || i >= size - 9 || i % 9 == 0 || i % 9 == 8) {
                inv.setItem(i, (i == 0 || i == 8 || i == size - 9 || i == size - 1) ? cornerItem : fillItem);
            }
        }
    }

    private ItemStack makeItem(Material mat, String name, List<String> loreLines) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(color(name));
            List<Component> lore = new ArrayList<>();
            for (String l : loreLines) lore.add(color(l));
            meta.lore(lore);
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
            if (mat == Material.TOTEM_OF_UNDYING || mat == Material.NETHERITE_CHESTPLATE || mat == Material.ENDER_CHEST) {
                meta.addEnchant(Enchantment.UNBREAKING, 1, true);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.isOp() && !sender.hasPermission("nosmiki.admin")) return Collections.emptyList();
        String cmd = command.getName().toLowerCase();
        if (cmd.equals("nosmiki")) {
            if (args.length == 1) return Arrays.asList("give", "set", "clear", "reload");
            if (args.length == 2 && !args[0].equalsIgnoreCase("reload")) return null;
            if (args.length == 3 && (args[0].equalsIgnoreCase("give") || args[0].equalsIgnoreCase("set"))) {
                return Arrays.asList("100", "1000", "8000", "30000", "50000", "70000");
            }
        }
        if (cmd.equals("case")) {
            if (args.length == 1) return Arrays.asList("give", "get");
            if (args.length == 2 && args[0].equalsIgnoreCase("get")) return Arrays.asList("super", "free");
            if (args.length == 2 && args[0].equalsIgnoreCase("give")) return null;
            if (args.length == 3 && args[0].equalsIgnoreCase("give")) return Arrays.asList("super", "free");
            if (args.length == 4 && args[0].equalsIgnoreCase("give")) return Arrays.asList("1", "3", "5", "10");
        }
        return Collections.emptyList();
    }

    private Component color(String text) {
        if (text == null || text.isEmpty()) return Component.empty();
        Matcher matcher = HEX_PATTERN.matcher(text);
        StringBuilder buffer = new StringBuilder();
        while (matcher.find()) {
            String hex = matcher.group(1);
            StringBuilder replacement = new StringBuilder("§x");
            for (char c : hex.toCharArray()) {
                replacement.append('§').append(c);
            }
            matcher.appendReplacement(buffer, replacement.toString());
        }
        matcher.appendTail(buffer);
        return LegacyComponentSerializer.legacySection().deserialize(buffer.toString().replace('&', '§'));
    }
}
