package com.masakun.geyseranvilcompat.listener;

import com.masakun.geyseranvilcompat.GeyserAnvilCompatPlugin;
import com.masakun.geyseranvilcompat.calculator.AnvilCalculator;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.ItemStack;

/**
 * 金床インベントリ内でのクリックイベントを処理するリスナー
 * 
 * アイテムが変更されたときに結果を再計算し、
 * PrepareAnvilEventを確実に発火させてEcoEnchantなどのプラグインとの互換性を確保します。
 */
public class AnvilClickListener implements Listener {

    /**
     * インベントリクリックイベントのハンドラ（優先度: HIGH）
     * 
     * 結果スロット（スロット2）でのShift+クリックを処理します。
     * 通常のクリック処理よりも先に実行されます。
     * 
     * @param event インベントリクリックイベント
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryClick(InventoryClickEvent event) {
        // クリックしたのがプレイヤーでない場合は無視
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        // 金床インベントリでない場合は無視
        if (!(event.getInventory() instanceof AnvilInventory anvilInventory)) {
            return;
        }

        // Bedrockプレイヤーでない場合は無視（Javaプレイヤーは通常の処理を使用）
        if (!isBedrockPlayer(player)) {
            return;
        }

        // クリックされたスロットを取得
        int slot = event.getSlot();

        // 結果スロット（スロット2）でのShift+クリックを処理
        // 通常のクリックはMinecraftの標準処理に任せます
        if (slot == 2 && event.getClick().isShiftClick()) {
            // Shift+クリックで結果を取得し、材料を消費する処理
            
            // 左スロット（スロット0）と右スロット（スロット1）のアイテムを取得
            ItemStack left = anvilInventory.getItem(0);
            ItemStack right = anvilInventory.getItem(1);
            
            // AnvilCalculatorを使用して結果を計算
            // この処理でPrepareAnvilEventが発火され、EcoEnchantなどのプラグインが処理されます
            ItemStack result = AnvilCalculator.calculate(left, right, player);

            // 結果が存在し、空でない場合
            if (result != null && !result.getType().isAir()) {
                // 結果をスロット2に設定
                anvilInventory.setItem(2, result);

                // 材料を消費（数量を1減らす）
                // 左スロットのアイテムを消費
                if (left != null && !left.getType().isAir()) {
                    ItemStack newLeft = left.clone();
                    newLeft.setAmount(left.getAmount() - 1);
                    // 数量が0になったらnullを設定
                    anvilInventory.setItem(0, newLeft.getAmount() > 0 ? newLeft : null);
                }
                // 右スロットのアイテムを消費
                if (right != null && !right.getType().isAir()) {
                    ItemStack newRight = right.clone();
                    newRight.setAmount(right.getAmount() - 1);
                    // 数量が0になったらnullを設定
                    anvilInventory.setItem(1, newRight.getAmount() > 0 ? newRight : null);
                }

                // 結果スロットをクリアして再計算を可能にする
                // これにより、次回のアイテム変更時に結果が再計算されます
                anvilInventory.setItem(2, null);
            }
        }
    }

    /**
     * インベントリクリックイベントのモニターハンドラ（優先度: MONITOR）
     * 
     * アイテムが変更された後に結果を再計算します。
     * 他のプラグインの処理が完了した後に実行されます。
     * 
     * @param event インベントリクリックイベント
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClickMonitor(InventoryClickEvent event) {
        // クリックしたのがプレイヤーでない場合は無視
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        // 金床インベントリでない場合は無視
        if (!(event.getInventory() instanceof AnvilInventory anvilInventory)) {
            return;
        }

        // Bedrockプレイヤーでない場合は無視
        if (!isBedrockPlayer(player)) {
            return;
        }

        // 左スロット（スロット0）または右スロット（スロット1）がクリックされた場合
        // アイテムが変更されたので、結果を再計算する必要があります
        if (event.getSlot() == 0 || event.getSlot() == 1) {
            // 次のティックで再計算を実行
            // これにより、アイテムが確実にスロットにセットされた後に計算が行われます
            GeyserAnvilCompatPlugin.getInstance().getServer().getScheduler()
                    .runTask(GeyserAnvilCompatPlugin.getInstance(), () -> {
                        // 現在の左スロットと右スロットのアイテムを取得
                        ItemStack left = anvilInventory.getItem(0);
                        ItemStack right = anvilInventory.getItem(1);
                        
                        // AnvilCalculatorを使用して結果を計算
                        // PrepareAnvilEventが発火され、EcoEnchantなどのプラグインが処理されます
                        ItemStack result = AnvilCalculator.calculate(left, right, player);
                        
                        // 計算結果を結果スロット（スロット2）に設定
                        anvilInventory.setItem(2, result);
                    });
        }
    }

    /**
     * プレイヤーがBedrockプレイヤー（Floodgate経由）かどうかを判定
     * 
     * @param player 判定するプレイヤー
     * @return Bedrockプレイヤーの場合true、そうでない場合false
     */
    private boolean isBedrockPlayer(Player player) {
        try {
            // FloodgateApiクラスを動的に取得
            Class<?> apiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
            
            // FloodgateApi.getInstance()を呼び出してAPIインスタンスを取得
            Object api = apiClass.getMethod("getInstance").invoke(null);
            if (api == null) {
                return false;
            }

            // FloodgateApi#isFloodgatePlayer(UUID)を呼び出して判定
            Object resultObj = apiClass
                    .getMethod("isFloodgatePlayer", java.util.UUID.class)
                    .invoke(api, player.getUniqueId());

            // 結果をBoolean型に変換して返す
            return (resultObj instanceof Boolean b) && b;

        } catch (ClassNotFoundException e) {
            // Floodgateがインストールされていない場合
            return false;
        } catch (ReflectiveOperationException e) {
            // リフレクション呼び出しでエラーが発生した場合
            GeyserAnvilCompatPlugin.getInstance().getLogger()
                    .warning("Failed to check if player is Bedrock: " + e.getMessage());
            return false;
        }
    }
}

