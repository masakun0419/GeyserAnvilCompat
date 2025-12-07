package com.masakun.geyseranvilcompat.listener;

import com.masakun.geyseranvilcompat.GeyserAnvilCompatPlugin;
import com.masakun.geyseranvilcompat.gui.AnvilGUIManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;

/**
 * カスタム金床GUIが閉じられたときのイベントを処理するリスナー
 */
public class AnvilGUICloseListener implements Listener {

    /**
     * インベントリクローズイベントのハンドラ
     * 
     * @param event インベントリクローズイベント
     */
    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        // プレイヤーでない場合は無視
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }

        // カスタム金床GUIでない場合は無視
        if (!event.getView().getTitle().equals("Bedrock Anvil")) {
            return;
        }

        // アイテムをプレイヤーに返却（消えるのを防ぐ）
        // LEFT/RIGHT/RESULTのみ返却し、それ以外のslot（ChestInventoryの他のスロット）には触らない
        AnvilGUIManager.returnItemsToPlayer(player, event.getInventory());
        
        // 注意: ChestInventoryの他のスロット（30-53など）に対してclear()やaddItem()を行わない
        // これにより、Bedrockでのduplicationバグを防ぐ

        // GUIデータを削除
        AnvilGUIManager.removeGUIData(player);
        
        // 名前変更モードを解除（無効化）
        // com.masakun.geyseranvilcompat.listener.ChatInputListener.removeRenameMode(player);
    }
}

