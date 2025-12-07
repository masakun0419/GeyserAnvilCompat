package com.masakun.geyseranvilcompat.processor;

import com.masakun.geyseranvilcompat.GeyserAnvilCompatPlugin;
import com.masakun.geyseranvilcompat.data.ProcessResult;
import com.masakun.geyseranvilcompat.calculator.AnvilCalculator;
import com.willfp.ecoenchants.enchants.EcoEnchant;
import com.willfp.ecoenchants.enchants.EcoEnchants;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import javax.annotation.Nullable;

/**
 * 金床処理を実行するクラス
 * 
 * EcoEnchant APIを使用して金床の合成処理を行います。
 * NMSに依存せず、Paper APIとEcoEnchant APIのみを使用します。
 */
public class AnvilProcessor {

    // EcoEnchant APIの可用性をキャッシュ
    private static Boolean ecoEnchantAvailable = null;

    /**
     * EcoEnchant APIが利用可能かどうかをチェック
     * EcoEnchants 10.x では、プラグインが有効であれば自動的に使用可能
     * 
     * @return 利用可能な場合true
     */
    public static boolean checkEcoEnchantAvailability() {
        if (ecoEnchantAvailable != null) {
            return ecoEnchantAvailable;
        }

        // EcoEnchants プラグインが有効かどうかをチェック
        ecoEnchantAvailable = Bukkit.getPluginManager().isPluginEnabled("EcoEnchants");
        
        if (ecoEnchantAvailable) {
            GeyserAnvilCompatPlugin.getInstance().getLogger()
                    .info("EcoEnchants が有効です。金床処理が使用可能です。");
        } else {
            GeyserAnvilCompatPlugin.getInstance().getLogger()
                    .warning("EcoEnchants が見つかりません。プラグインがインストールされ、有効化されているか確認してください。");
        }
        
        return ecoEnchantAvailable;
    }

    /**
     * 金床の合成処理を実行
     * 
     * EcoEnchant APIを使用して金床の合成処理を行い、結果を返します。
     * 
     * @param player 処理を実行するプレイヤー
     * @param left 左スロットのアイテム
     * @param right 右スロットのアイテム
     * @param rename 名前変更（nullの場合は名前変更なし）
     * @return 処理結果
     */
    public static ProcessResult combine(Player player, ItemStack left, ItemStack right, @Nullable String rename) {
        // エラーチェック: 両方のスロットが空の場合はエラー
        if ((left == null || left.getType().isAir()) && (right == null || right.getType().isAir())) {
            return new ProcessResult(false, "両方のスロットが空です。", null, 0);
        }

        // エラーチェック: 左スロットが空の場合はエラー
        if (left == null || left.getType().isAir()) {
            return new ProcessResult(false, "左スロットが空です。", null, 0);
        }

        // EcoEnchant APIが利用可能かチェック
        if (ecoEnchantAvailable == null) {
            checkEcoEnchantAvailability();
        }

        if (!ecoEnchantAvailable) {
            return new ProcessResult(false, "EcoEnchantがインストールされていません。", null, 0);
        }

        try {
            // Debug: エンチャントをログに出力
            if (left != null && !left.getType().isAir()) {
                debugEnchant(left);
            }
            if (right != null && !right.getType().isAir()) {
                debugEnchant(right);
            }

            // PrepareAnvilEventを発火させることでEcoEnchantsと互換性を確保
            // AnvilCalculatorを使用して結果を計算
            ItemStack result = AnvilCalculator.calculate(left, right, player);

            // 結果がnullまたは空の場合はエラー
            if (result == null || result.getType().isAir()) {
                return new ProcessResult(false, "合成できませんでした。", null, 0);
            }

            // 名前変更が指定されている場合は適用（無効化）
            /*
            if (rename != null && !rename.trim().isEmpty()) {
                ItemMeta meta = result.getItemMeta();
                if (meta != null) {
                    meta.setDisplayName(rename);
                    result.setItemMeta(meta);
                }
            }
            */

            // 経験値レベルコストを計算
            // AnvilCalculatorを使用してコストを計算
            int cost = AnvilCalculator.getRepairCost(left, right, player);

            // プレイヤーのレベルが不足している場合はエラー
            if (player.getLevel() < cost) {
                return new ProcessResult(false, 
                        "レベルが足りません。必要レベル: " + cost + ", 現在のレベル: " + player.getLevel(), 
                        null, cost);
            }

            // 成功: 結果を返す
            return new ProcessResult(true, 
                    "合成成功！コスト: " + cost + "レベル", 
                    result, cost);

        } catch (Exception e) {
            // エラーが発生した場合
            GeyserAnvilCompatPlugin.getInstance().getLogger()
                    .warning("金床処理中にエラーが発生しました: " + e.getMessage());
            e.printStackTrace();
            return new ProcessResult(false, "エラーが発生しました: " + e.getMessage(), null, 0);
        }
    }

    /**
     * エンチャントをデバッグ出力（Bedrockの金床処理中）
     * EcoEnchants 10.x の正しい実装
     * 
     * @param item アイテム
     */
    private static void debugEnchant(ItemStack item) {
        if (!checkEcoEnchantAvailability()) {
            return;
        }

        try {
            // EcoEnchants 10.x では INSTANCE フィールドを使用
            EcoEnchants ecoEnchants = EcoEnchants.INSTANCE;
            
            // ItemStackからエンチャントを取得
            if (item != null && item.hasItemMeta() && item.getItemMeta().hasEnchants()) {
                for (var entry : item.getEnchantments().entrySet()) {
                    // EcoEnchantかどうかを確認
                    EcoEnchant ecoEnchant = ecoEnchants.getByID(entry.getKey().getKey().getKey());
                    if (ecoEnchant != null) {
                        int level = entry.getValue();
                        GeyserAnvilCompatPlugin.getInstance().getLogger()
                                .info("Enchant: " + ecoEnchant.getId() + " Level: " + level);
                    }
                }
            }
        } catch (Exception e) {
            // デバッグ出力のエラーは無視
        }
    }
}

