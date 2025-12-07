package com.masakun.geyseranvilcompat.listener;

import com.masakun.geyseranvilcompat.GeyserAnvilCompatPlugin;
import com.masakun.geyseranvilcompat.gui.AnvilGUIManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * チャット入力（名前変更）を処理するリスナー
 */
public class ChatInputListener implements Listener {

    // 名前変更モードのプレイヤーを保持
    private static final Set<UUID> renameModePlayers = new HashSet<>();

    /**
     * プレイヤーを名前変更モードに設定
     * 
     * @param player プレイヤー
     */
    public static void setRenameMode(Player player) {
        renameModePlayers.add(player.getUniqueId());
    }

    /**
     * プレイヤーの名前変更モードを解除
     * 
     * @param player プレイヤー
     */
    public static void removeRenameMode(Player player) {
        renameModePlayers.remove(player.getUniqueId());
    }

    /**
     * プレイヤーが名前変更モードかどうかを判定
     * 
     * @param player プレイヤー
     * @return 名前変更モードの場合true
     */
    public static boolean isRenameMode(Player player) {
        return renameModePlayers.contains(player.getUniqueId());
    }

    /**
     * プレイヤーチャットイベントのハンドラ
     * 
     * @param event 非同期プレイヤーチャットイベント
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();

        // 名前変更モードでない場合は無視
        if (!isRenameMode(player)) {
            return;
        }

        // イベントをキャンセル（チャットメッセージを送信しない）
        event.setCancelled(true);

        String message = event.getMessage();

        // キャンセル処理
        if (message.equalsIgnoreCase("cancel")) {
            removeRenameMode(player);
            player.sendMessage("§7名前変更をキャンセルしました。");
            // GUIを再度開く
            GeyserAnvilCompatPlugin.getInstance().getServer().getScheduler()
                    .runTask(GeyserAnvilCompatPlugin.getInstance(), () -> {
                        AnvilGUIManager.openCustomAnvilInventory(player);
                    });
            return;
        }

        // 名前変更を適用
        removeRenameMode(player);

        // メインスレッドで処理
        GeyserAnvilCompatPlugin.getInstance().getServer().getScheduler()
                .runTask(GeyserAnvilCompatPlugin.getInstance(), () -> {
                    // GUIデータを取得
                    AnvilGUIManager.AnvilGUIData data = AnvilGUIManager.getGUIData(player);
                    if (data == null) {
                        // GUIデータが存在しない場合は新しく開く
                        AnvilGUIManager.openCustomAnvilInventory(player);
                        data = AnvilGUIManager.getGUIData(player);
                    }

                    if (data != null) {
                        // 名前変更を設定（無効化）
                        // data.rename = message;
                        // player.sendMessage("§a名前変更を設定しました: " + message);
                    }

                    // GUIを再度開く
                    AnvilGUIManager.openCustomAnvilInventory(player);
                });
    }
}

