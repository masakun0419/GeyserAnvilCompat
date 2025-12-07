package com.masakun.geyseranvilcompat.gui;

import com.masakun.geyseranvilcompat.GeyserAnvilCompatPlugin;
import com.masakun.geyseranvilcompat.processor.AnvilProcessor;
import com.masakun.geyseranvilcompat.data.ProcessResult;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * カスタム金床GUIを管理するクラス
 * 
 * Inventory GUI（9スロット）を使用して金床UIを実装します。
 * Bedrock/Java両対応です。
 */
public class AnvilGUIManager {

    // プレイヤーごとのGUIデータを保持
    private static final Map<UUID, AnvilGUIData> playerGUIMap = new HashMap<>();

    // GUIスロット定義（9スロットレイアウト）
    public static final int SLOT_LEFT = 0;       // 左アイテムスロット
    public static final int SLOT_PLUS = 1;       // ＋表示（装飾）
    public static final int SLOT_RIGHT = 2;      // 右アイテムスロット
    public static final int SLOT_ARROW = 3;      // →表示（装飾）
    public static final int SLOT_RESULT = 4;     // 結果スロット
    public static final int SLOT_COMBINE = 5;     // 合成ボタン
    public static final int SLOT_RENAME = 6;     // 名前変更ボタン
    public static final int SLOT_EMPTY = 7;      // 空スロット
    public static final int SLOT_CLOSE = 8;      // 閉じるボタン

    /**
     * カスタム金床GUIを開く
     * 
     * @param player GUIを開くプレイヤー
     */
    public static void openCustomAnvilInventory(Player player) {
        // 既に開いているGUIがある場合は、アイテムを返却してから閉じる
        if (player.getOpenInventory().getTopInventory() != null 
                && player.getOpenInventory().getTopInventory().getViewers().contains(player)) {
            Inventory oldGui = player.getOpenInventory().getTopInventory();
            if (oldGui.getViewers().contains(player) && oldGui.getViewers().size() == 1) {
                // 前回のGUI内のアイテムを返却
                returnItemsToPlayer(player, oldGui);
            }
            player.closeInventory();
        }
        
        // GUIデータをリセット（新しいGUIを開くため）
        AnvilGUIData data = getGUIData(player);
        if (data != null) {
            data.itemsReturned = false; // フラグをリセット
        } else {
            // 新しいGUIデータを作成
            data = new AnvilGUIData();
            playerGUIMap.put(player.getUniqueId(), data);
        }
        
        // GUIを作成（9スロット）
        Inventory gui = Bukkit.createInventory(null, 9, "Bedrock Anvil");

        // 装飾アイテムを配置
        setupDecoration(gui);

        // ボタンを配置
        setupButtons(gui);

        // GUIを開く
        player.openInventory(gui);

        GeyserAnvilCompatPlugin.getInstance().getLogger()
                .info("[DEBUG] Opened custom anvil GUI for Bedrock player: " + player.getName());
    }

    /**
     * 装飾アイテムを配置
     * 
     * @param gui インベントリ
     */
    private static void setupDecoration(Inventory gui) {
        // ＋アイテムを作成
        ItemStack plus = new ItemStack(Material.PAPER);
        ItemMeta plusMeta = plus.getItemMeta();
        if (plusMeta != null) {
            plusMeta.setDisplayName("§7＋");
            plus.setItemMeta(plusMeta);
        }
        gui.setItem(SLOT_PLUS, plus);

        // 矢印アイテムを作成
        ItemStack arrow = new ItemStack(Material.ARROW);
        ItemMeta arrowMeta = arrow.getItemMeta();
        if (arrowMeta != null) {
            arrowMeta.setDisplayName("§7→");
            arrow.setItemMeta(arrowMeta);
        }
        gui.setItem(SLOT_ARROW, arrow);
    }

    /**
     * ボタンを配置
     * 
     * @param gui インベントリ
     */
    private static void setupButtons(Inventory gui) {
        // 名前変更ボタン（無効化）
        /*
        ItemStack renameButton = new ItemStack(Material.NAME_TAG);
        ItemMeta renameMeta = renameButton.getItemMeta();
        if (renameMeta != null) {
            renameMeta.setDisplayName("§e名前変更");
            renameMeta.setLore(java.util.Arrays.asList("§7クリックして名前を変更"));
            renameButton.setItemMeta(renameMeta);
        }
        gui.setItem(SLOT_RENAME, renameButton);
        */

        // 合成ボタン
        ItemStack combineButton = new ItemStack(Material.ANVIL);
        ItemMeta combineMeta = combineButton.getItemMeta();
        if (combineMeta != null) {
            combineMeta.setDisplayName("§a合成");
            combineMeta.setLore(java.util.Arrays.asList("§7クリックして合成を実行"));
            combineButton.setItemMeta(combineMeta);
        }
        gui.setItem(SLOT_COMBINE, combineButton);

        // 閉じるボタン
        ItemStack closeButton = new ItemStack(Material.BARRIER);
        ItemMeta closeMeta = closeButton.getItemMeta();
        if (closeMeta != null) {
            closeMeta.setDisplayName("§c閉じる");
            closeMeta.setLore(java.util.Arrays.asList("§7クリックしてGUIを閉じる"));
            closeButton.setItemMeta(closeMeta);
        }
        gui.setItem(SLOT_CLOSE, closeButton);
    }

    /**
     * GUIデータを取得
     * 
     * @param player プレイヤー
     * @return GUIデータ（存在しない場合はnull）
     */
    public static AnvilGUIData getGUIData(Player player) {
        return playerGUIMap.get(player.getUniqueId());
    }

    /**
     * GUIデータを削除
     * 
     * @param player プレイヤー
     */
    public static void removeGUIData(Player player) {
        playerGUIMap.remove(player.getUniqueId());
    }

    /**
     * GUI内のアイテムをプレイヤーに返却
     * GUIを閉じたときにアイテムが消えるのを防ぐ
     * 
     * @param player プレイヤー
     * @param inventory GUIインベントリ
     */
    public static void returnItemsToPlayer(Player player, org.bukkit.inventory.Inventory inventory) {
        if (inventory == null) {
            return;
        }

        // GUIデータを取得
        AnvilGUIData data = getGUIData(player);
        if (data != null && data.itemsReturned) {
            // 既に返却済みの場合は何もしない（無限増殖を防ぐ）
            return;
        }

        // 左・右スロットのみ返却（結果スロットは返却しない）
        // 結果スロットは表示専用（ダミーアイテム）なので、返却するとduplicationが起きる
        
        // 左スロットのアイテムを返却
        ItemStack left = inventory.getItem(SLOT_LEFT);
        if (left != null && !left.getType().isAir()) {
            returnItemToPlayer(player, left.clone()); // cloneして参照共有を防止
        }

        // 右スロットのアイテムを返却
        ItemStack right = inventory.getItem(SLOT_RIGHT);
        if (right != null && !right.getType().isAir()) {
            returnItemToPlayer(player, right.clone()); // cloneして参照共有を防止
        }

        // 結果スロットのアイテムは返却しない（表示専用のダミーアイテムのため）
        // 実際の結果アイテムは、プレイヤーが結果スロットをクリックした時だけ取得できる
        
        // 注意: 他のチェストスロット（SLOT_PLUS, SLOT_ARROW, SLOT_COMBINE, SLOT_RENAME, SLOT_EMPTY, SLOT_CLOSEなど）
        // は返却しない（装飾アイテムやボタンのため）

        // 返却済みフラグを設定
        if (data != null) {
            data.itemsReturned = true;
        }
    }

    /**
     * アイテムをプレイヤーに返却
     * インベントリが満杯の場合はドロップ
     * 
     * @param player プレイヤー
     * @param item 返却するアイテム（既にcloneされていることを前提）
     */
    private static void returnItemToPlayer(Player player, ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return;
        }

        // アイテムは既にcloneされているので、そのまま使用
        // プレイヤーのインベントリに追加
        HashMap<Integer, ItemStack> leftover = player.getInventory().addItem(item);
        
        // インベントリが満杯の場合はドロップ
        if (!leftover.isEmpty()) {
            for (ItemStack leftoverItem : leftover.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), leftoverItem);
            }
        }
    }

    /**
     * 結果スロットを更新
     * 条件が揃うまで結果スロットは空にする（duplicationバグを防ぐ）
     * 
     * @param player プレイヤー
     * @param result 処理結果
     */
    public static void updateResultSlot(Player player, ProcessResult result) {
        AnvilGUIData data = getGUIData(player);
        if (data == null) {
            return;
        }

        Inventory gui = player.getOpenInventory().getTopInventory();
        if (gui == null) {
            return;
        }

        // 左スロットと右スロットの状態を確認
        ItemStack left = gui.getItem(SLOT_LEFT);
        ItemStack right = gui.getItem(SLOT_RIGHT);
        
        // 条件が揃わない場合は結果スロットを空にする
        if (left == null || left.getType().isAir() || !result.success || result.resultItem == null) {
            gui.setItem(SLOT_RESULT, null);
            return;
        }

        // 条件が揃った場合のみ、表示用のダミーアイテム（clone）を置く
        // これは表示専用で、実際のアイテムではない
        ItemStack displayItem = result.resultItem.clone();
        gui.setItem(SLOT_RESULT, displayItem);
        
        // 合成ボタンにコスト情報を追加
        ItemStack combineButton = gui.getItem(SLOT_COMBINE);
        if (combineButton != null) {
            ItemMeta meta = combineButton.getItemMeta();
            if (meta != null) {
                meta.setLore(java.util.Arrays.asList(
                        "§7クリックして合成を実行",
                        "§eコスト: " + result.xpCost + "レベル"
                ));
                combineButton.setItemMeta(meta);
                gui.setItem(SLOT_COMBINE, combineButton);
            }
        }
    }

    /**
     * 合成処理を実行
     * 
     * @param player プレイヤー
     */
    public static void executeCombine(Player player) {
        AnvilGUIData data = getGUIData(player);
        if (data == null) {
            return;
        }

        Inventory gui = player.getOpenInventory().getTopInventory();
        if (gui == null) {
            return;
        }

        // アイテムを取得（必ずcloneして参照共有を防止）
        ItemStack leftRaw = gui.getItem(SLOT_LEFT);
        ItemStack rightRaw = gui.getItem(SLOT_RIGHT);
        ItemStack left = (leftRaw != null && !leftRaw.getType().isAir()) ? leftRaw.clone() : null;
        ItemStack right = (rightRaw != null && !rightRaw.getType().isAir()) ? rightRaw.clone() : null;

        // エラーチェック
        if (left == null || left.getType().isAir()) {
            // 左スロットが空の場合は結果スロットを空にする
            gui.setItem(SLOT_RESULT, null);
            return;
        }

        // 金床処理を実行（名前変更は無効化）
        ProcessResult result = AnvilProcessor.combine(player, left, right, null); // data.rename を null に変更

        // 結果を更新（条件が揃うまで結果スロットは空）
        updateResultSlot(player, result);

        // エラーメッセージを表示
        if (!result.success) {
            player.sendMessage("§c" + result.message);
        }
    }

    /**
     * 結果アイテムを取得（クリック時）
     * 
     * @param player プレイヤー
     * @return 取得できた場合true
     */
    public static boolean takeResult(Player player) {
        AnvilGUIData data = getGUIData(player);
        if (data == null) {
            return false;
        }

        Inventory gui = player.getOpenInventory().getTopInventory();
        if (gui == null) {
            return false;
        }

        // 結果スロットの表示用ダミーアイテムを確認
        ItemStack resultDisplay = gui.getItem(SLOT_RESULT);
        if (resultDisplay == null || resultDisplay.getType().isAir()) {
            return false;
        }

        // アイテムを取得（必ずcloneして参照共有を防止）
        ItemStack leftRaw = gui.getItem(SLOT_LEFT);
        ItemStack rightRaw = gui.getItem(SLOT_RIGHT);
        ItemStack left = (leftRaw != null && !leftRaw.getType().isAir()) ? leftRaw.clone() : null;
        ItemStack right = (rightRaw != null && !rightRaw.getType().isAir()) ? rightRaw.clone() : null;

        // 金床処理を再実行して実際の結果アイテムを取得（名前変更は無効化）
        // 結果スロットのダミーアイテムではなく、実際に計算した結果を使用
        ProcessResult processResult = AnvilProcessor.combine(player, left, right, null); // data.rename を null に変更
        if (!processResult.success) {
            player.sendMessage("§c" + processResult.message);
            return false;
        }

        // 経験値レベルを消費
        if (player.getLevel() < processResult.xpCost) {
            player.sendMessage("§cレベルが足りません。必要レベル: " + processResult.xpCost);
            // 経験値不足の場合はGUIを閉じる
            player.closeInventory();
            removeGUIData(player);
            return false;
        }

        player.setLevel(player.getLevel() - processResult.xpCost);

        // 実際の結果アイテムをインベントリに追加（結果スロットのダミーアイテムではなく、計算結果を使用）
        ItemStack actualResult = processResult.resultItem.clone();
        HashMap<Integer, ItemStack> leftover = player.getInventory().addItem(actualResult);
        if (!leftover.isEmpty()) {
            // インベントリが満杯の場合はドロップ
            for (ItemStack item : leftover.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), item);
            }
        }

        // 材料を消費（GUIから直接取得してclone）
        ItemStack leftRawForConsume = gui.getItem(SLOT_LEFT);
        if (leftRawForConsume != null && !leftRawForConsume.getType().isAir()) {
            ItemStack newLeft = leftRawForConsume.clone();
            newLeft.setAmount(leftRawForConsume.getAmount() - 1);
            gui.setItem(SLOT_LEFT, (newLeft.getAmount() > 0) ? newLeft : null);
        }
        ItemStack rightRawForConsume = gui.getItem(SLOT_RIGHT);
        if (rightRawForConsume != null && !rightRawForConsume.getType().isAir()) {
            ItemStack newRight = rightRawForConsume.clone();
            newRight.setAmount(rightRawForConsume.getAmount() - 1);
            gui.setItem(SLOT_RIGHT, (newRight.getAmount() > 0) ? newRight : null);
        }

        // 結果スロットをクリア
        gui.setItem(SLOT_RESULT, null);

        // 合成ボタンをリセット
        ItemStack combineButton = new ItemStack(Material.ANVIL);
        ItemMeta combineMeta = combineButton.getItemMeta();
        if (combineMeta != null) {
            combineMeta.setDisplayName("§a合成");
            combineMeta.setLore(java.util.Arrays.asList("§7クリックして合成を実行"));
            combineButton.setItemMeta(combineMeta);
        }
        gui.setItem(SLOT_COMBINE, combineButton);

        player.sendMessage("§a合成が完了しました！");

        return true;
    }

    /**
     * GUIデータクラス
     */
    public static class AnvilGUIData {
        // 名前変更（無効化）
        // public String rename = null;  // 名前変更（nullの場合は名前変更なし）
        
        /** アイテムが既に返却済みかどうか（無限増殖を防ぐ） */
        public boolean itemsReturned = false;
    }
}

