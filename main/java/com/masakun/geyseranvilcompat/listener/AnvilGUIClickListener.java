package com.masakun.geyseranvilcompat.listener;

import com.masakun.geyseranvilcompat.GeyserAnvilCompatPlugin;
import com.masakun.geyseranvilcompat.gui.AnvilGUIManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;

/**
 * カスタム金床GUIのクリックイベントを処理するリスナー
 */
public class AnvilGUIClickListener implements Listener {

    /**
     * インベントリクリックイベントのハンドラ
     * 
     * @param event インベントリクリックイベント
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryClick(InventoryClickEvent event) {
        // クリックしたのがプレイヤーでない場合は無視
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        // カスタム金床GUIでない場合は無視
        if (!event.getView().getTitle().equals("Bedrock Anvil")) {
            return;
        }

        // Bedrockプレイヤーでない場合は無視
        if (!isBedrockPlayer(player)) {
            return;
        }

        int rawSlot = event.getRawSlot();
        int slot = event.getSlot();
        int topInventorySize = event.getView().getTopInventory().getSize();
        
        // プレイヤーインベントリ（下部）のクリックは許可
        if (rawSlot >= topInventorySize) {
            return; // プレイヤーインベントリのクリックは許可
        }

        // 右側GUIの「使用禁止ブロック」（slot 30〜53）はすべてキャンセル
        if (rawSlot >= 30 && rawSlot <= 53) {
            event.setCancelled(true);
            return;
        }

        // カスタム金床GUIのスロット番号を確定（rawSlotを使用）
        // Bedrockでは右側GUIとして表示される場合、rawSlotが27-35になる可能性がある
        // しかし、slotは上部インベントリ内の相対スロット番号（0-8）なので、slotを使用
        
        // 左・右・結果スロットのみ許可、それ以外はすべてキャンセル
        if (slot == AnvilGUIManager.SLOT_LEFT || slot == AnvilGUIManager.SLOT_RIGHT) {
            // 左スロットまたは右スロット
            // アイテムが変更されたら結果を再計算
            GeyserAnvilCompatPlugin.getInstance().getServer().getScheduler()
                    .runTask(GeyserAnvilCompatPlugin.getInstance(), () -> {
                        AnvilGUIManager.executeCombine(player);
                    });
        } else if (slot == AnvilGUIManager.SLOT_RESULT) {
            // 結果スロット
            event.setCancelled(true);
            AnvilGUIManager.takeResult(player);
        } else if (slot == AnvilGUIManager.SLOT_COMBINE) {
            // 合成ボタン
            event.setCancelled(true);
            AnvilGUIManager.executeCombine(player);
        } else if (slot == AnvilGUIManager.SLOT_CLOSE) {
            // 閉じるボタン
            event.setCancelled(true);
            player.closeInventory();
        } else {
            // 左・右・結果スロット以外はすべてキャンセル（BedrockのChestInventoryとして扱われるため）
            event.setCancelled(true);
        }
    }

    /**
     * 名前変更をリクエスト（無効化）
     * 
     * @param player プレイヤー
     */
    /*
    private void requestRename(Player player) {
        // チャット入力モードに設定
        com.masakun.geyseranvilcompat.listener.ChatInputListener.setRenameMode(player);
        
        // プレイヤーにメッセージを送信
        player.sendMessage("§e新しい名前を入力してください（チャット欄に記入）");
        player.sendMessage("§7「cancel」と入力するとキャンセルできます");
        
        // GUIを一時的に閉じる（チャット入力のため）
        player.closeInventory();
    }
    */

    /**
     * プレイヤーがBedrockプレイヤー（Floodgate経由）かどうかを判定
     * 
     * @param player 判定するプレイヤー
     * @return Bedrockプレイヤーの場合true、そうでない場合false
     */
    private boolean isBedrockPlayer(Player player) {
        // 方法1: UUID先頭チェック
        if (player.getUniqueId().toString().startsWith("00000000-0000-0000-0009")) {
            return true;
        }

        // 方法2: Floodgate APIを使用
        try {
            Class<?> apiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
            Object api = apiClass.getMethod("getInstance").invoke(null);
            if (api != null) {
                Object resultObj = apiClass
                        .getMethod("isFloodgatePlayer", java.util.UUID.class)
                        .invoke(api, player.getUniqueId());
                return (resultObj instanceof Boolean b) && b;
            }
        } catch (Exception e) {
            // エラーは無視
        }

        return false;
    }
}

