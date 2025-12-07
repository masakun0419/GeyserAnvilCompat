package com.masakun.geyseranvilcompat;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import com.masakun.geyseranvilcompat.listener.AnvilOpenListener;
import com.masakun.geyseranvilcompat.listener.AnvilGUIClickListener;
import com.masakun.geyseranvilcompat.listener.AnvilGUICloseListener;
import com.masakun.geyseranvilcompat.listener.ChatInputListener;

/**
 * Geyser経由のBedrockプレイヤー向け金床UI互換プラグイン
 * 
 * このプラグインは、Geyser経由で接続しているBedrockプレイヤーが金床を使用する際に、
 * Java版と同じ金床ロジックを適用し、EcoEnchantなどの既存プラグインとの互換性を確保します。
 */
public class GeyserAnvilCompatPlugin extends JavaPlugin {

    // プラグインのインスタンスを保持（シングルトンパターン）
    private static GeyserAnvilCompatPlugin instance;

    /**
     * プラグインが有効化されたときに呼ばれる
     */
    @Override
    public void onEnable() {
        // インスタンスを設定
        instance = this;

        getLogger().info("GeyserAnvilCompat enabled.");

        // イベントリスナーを登録
        // AnvilOpenListener: 金床を開いたときの処理（Inventory GUIを開く）
        Bukkit.getPluginManager().registerEvents(new AnvilOpenListener(), this);
        // AnvilGUIClickListener: カスタム金床GUIのクリック処理
        Bukkit.getPluginManager().registerEvents(new AnvilGUIClickListener(), this);
        // AnvilGUICloseListener: カスタム金床GUIが閉じられたときの処理
        Bukkit.getPluginManager().registerEvents(new AnvilGUICloseListener(), this);
        // ChatInputListener: チャット入力（名前変更）の処理（無効化）
        // Bukkit.getPluginManager().registerEvents(new ChatInputListener(), this);

        // Floodgate APIの存在を確認
        // Floodgateがインストールされていない場合、Bedrockプレイヤーの判定ができません
        checkFloodgate();
    }

    /**
     * Floodgate APIが利用可能かどうかを確認
     * FloodgateはGeyserと連携してBedrockプレイヤーを識別するために必要です
     */
    private void checkFloodgate() {
        try {
            // Floodgate APIのクラスが存在するか確認
            Class.forName("org.geysermc.floodgate.api.FloodgateApi");
            getLogger().info("Floodgate API detected. Bedrock player detection enabled.");
        } catch (ClassNotFoundException e) {
            // Floodgateがインストールされていない場合
            getLogger().warning("Floodgate API not found. Bedrock player detection will not work.");
            getLogger().warning("Please install Floodgate for this plugin to function properly.");
        }
    }


    /**
     * プラグインが無効化されたときに呼ばれる
     */
    @Override
    public void onDisable() {
        getLogger().info("GeyserAnvilCompat disabled.");
    }

    /**
     * プラグインのインスタンスを取得
     * 他のクラスからこのプラグインのインスタンスにアクセスするために使用
     * 
     * @return プラグインのインスタンス
     */
    public static GeyserAnvilCompatPlugin getInstance() {
        return instance;
    }
}
