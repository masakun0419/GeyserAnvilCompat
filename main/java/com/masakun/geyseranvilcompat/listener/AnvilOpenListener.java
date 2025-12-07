package com.masakun.geyseranvilcompat.listener;

import com.masakun.geyseranvilcompat.GeyserAnvilCompatPlugin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;

/**
 * 金床を開いたときのイベントを処理するリスナー
 * 
 * Bedrockプレイヤーが金床を開いた際に、通常の金床UIをキャンセルし、
 * Java版と同じ金床UIを表示します。
 */
public class AnvilOpenListener implements Listener {

    /**
     * インベントリが開かれたときのイベントハンドラ
     * 金床を開いたBedrockプレイヤーを検知して、独自の処理を実行します
     * 
     * @param event インベントリオープンイベント
     */
    @EventHandler
    public void onInventoryOpen(InventoryOpenEvent event) {
        // イベントのプレイヤーがPlayerインスタンスでない場合は無視
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }

        // 金床以外のインベントリの場合は無視
        if (event.getInventory().getType() != InventoryType.ANVIL) {
            return;
        }

        // Bedrockプレイヤーかどうかを判定
        // Javaプレイヤーの場合は通常の処理のまま（何もしない）
        if (!isBedrockPlayer(player)) {
            return;
        }

        // Bedrockプレイヤーが金床を開いた場合の処理
        
        // 通常の金床UIをキャンセル
        // これにより、Geyserの標準的な金床処理が実行されなくなります
        event.setCancelled(true);

        // カスタム金床GUI（Inventory GUI）を開く
        // このGUIはInventory GUIを使用し、EcoEnchant APIで処理を行います
        com.masakun.geyseranvilcompat.gui.AnvilGUIManager.openCustomAnvilInventory(player);

        // デバッグログ（開発時のみ）
        GeyserAnvilCompatPlugin.getInstance().getLogger()
                .info("[DEBUG] Opened custom anvil GUI (Inventory GUI) for Bedrock player: " + player.getName());
    }

    /**
     * プレイヤーがBedrockプレイヤー（Floodgate経由）かどうかを判定
     * 
     * UUID先頭チェックまたはFloodgate APIを使用して判定します。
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
                boolean result = (resultObj instanceof Boolean b) && b;
                if (result) {
                    GeyserAnvilCompatPlugin.getInstance().getLogger()
                            .info("[DEBUG] Detected Floodgate Bedrock player (via reflection): " + player.getName());
                }
                return result;
            }
        } catch (Exception e) {
            // エラーは無視
        }

        return false;
    }
}