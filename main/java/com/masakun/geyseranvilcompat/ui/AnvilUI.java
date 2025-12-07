package com.masakun.geyseranvilcompat.ui;

import com.masakun.geyseranvilcompat.GeyserAnvilCompatPlugin;
import com.masakun.geyseranvilcompat.data.AnvilCombinationData;
import com.masakun.geyseranvilcompat.data.ProcessResult;
import com.masakun.geyseranvilcompat.processor.AnvilProcessor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Bedrockプレイヤー向けにカスタム金床UIを開くクラス
 * 
 * Floodgate APIを使用して、Bedrock Form UI（CustomForm/ModalForm/SimpleForm）を
 * 使用したカスタム金床GUIを表示します。
 * 
 * NMSに依存せず、Paper APIとFloodgate APIのみを使用します。
 * Formの応答処理はresponseHandler（ラムダ式）で処理します。
 */
public class AnvilUI {

    // プレイヤーごとのデータを保持（Step1からStep2へのデータ受け渡し用）
    private static final Map<UUID, AnvilCombinationData> playerDataMap = new HashMap<>();

    /**
     * カスタム金床UIを開く（Step1: アイテム選択画面）
     * 
     * @param player UIを開くプレイヤー
     */
    public static void open(Player player) {
        showStep1(player);
    }

    /**
     * Step1: 左右スロット選択画面（CustomForm）
     * 
     * プレイヤーのインベントリからアイテムを選択できるドロップダウンを表示します。
     * responseHandlerで応答を処理します。
     * 
     * @param player UIを表示するプレイヤー
     */
    private static void showStep1(Player player) {
        try {
            // Floodgate APIをリフレクションで取得
            Class<?> apiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
            Object api = apiClass.getMethod("getInstance").invoke(null);
            if (api == null) {
                GeyserAnvilCompatPlugin.getInstance().getLogger()
                        .severe("FloodgateApi.getInstance() returned null");
                return;
            }

            // CustomFormクラスを取得
            Class<?> customFormTypeClass = Class.forName("org.geysermc.floodgate.api.forms.CustomForm");
            Class<?> formClass = Class.forName("org.geysermc.floodgate.api.forms.Form");

            // プレイヤーのインベントリからアイテムリストを作成
            List<String> itemOptions = new ArrayList<>();
            itemOptions.add("なし"); // インデックス0: なし
            for (int i = 0; i < player.getInventory().getSize(); i++) {
                ItemStack item = player.getInventory().getItem(i);
                if (item != null && !item.getType().isAir()) {
                    String itemName = item.getType().name();
                    if (item.hasItemMeta() && item.getItemMeta().hasDisplayName()) {
                        itemName = item.getItemMeta().getDisplayName();
                    }
                    itemOptions.add("スロット" + i + ": " + itemName);
                }
            }

            // CustomFormを作成
            Object customForm = customFormTypeClass.getConstructor(String.class)
                    .newInstance("Bedrock Anvil - Item Selection");

            // ドロップダウンを追加（左スロット）
            customFormTypeClass.getMethod("addDropdown", String.class, List.class)
                    .invoke(customForm, "左スロット選択", itemOptions);

            // ドロップダウンを追加（右スロット）
            customFormTypeClass.getMethod("addDropdown", String.class, List.class)
                    .invoke(customForm, "右スロット選択", itemOptions);

            // テキストフィールドを追加（名前変更）（無効化）
            /*
            customFormTypeClass.getMethod("addInput", String.class, String.class, String.class)
                    .invoke(customForm, "名前変更（オプション）", "新しい名前を入力", "");
            */

            // responseHandlerを設定（CustomFormResponseHandler）
            // リフレクションでConsumer<CustomFormResponse>を設定
            Class<?> customFormResponseClass = Class.forName("org.geysermc.floodgate.api.forms.CustomFormResponse");
            Class<?> consumerClass = Class.forName("java.util.function.Consumer");
            
            // ラムダ式を作成（リフレクションで動的に作成）
            Consumer<Object> responseHandler = (response) -> {
                try {
                    // 応答データを取得
                    List<Object> responses = (List<Object>) customFormResponseClass
                            .getMethod("getResponses").invoke(response);

                    // 応答データを処理
                    int leftSlotIndex = ((Number) responses.get(0)).intValue();
                    int rightSlotIndex = ((Number) responses.get(1)).intValue();
                    // 名前変更（無効化）
                    // String rename = (String) responses.get(2);
                    String rename = null; // 名前変更は無効化

                    // インデックスをスロット番号に変換（インデックス0は「なし」）
                    int leftSlot = (leftSlotIndex > 0) ? leftSlotIndex - 1 : -1;
                    int rightSlot = (rightSlotIndex > 0) ? rightSlotIndex - 1 : -1;

                    // データを保存
                    AnvilCombinationData data = new AnvilCombinationData(leftSlot, rightSlot, rename);
                    playerDataMap.put(player.getUniqueId(), data);

                    // Step2（確認画面）を表示
                    showStep2(player, data);

                } catch (Exception e) {
                    GeyserAnvilCompatPlugin.getInstance().getLogger()
                            .severe("Failed to handle Step1 response: " + e.getMessage());
                    e.printStackTrace();
                }
            };

            // responseHandlerをFormに設定
            // setResponseHandler(Consumer<CustomFormResponse>) を呼び出す
            try {
                customFormTypeClass.getMethod("setResponseHandler", consumerClass)
                        .invoke(customForm, responseHandler);
            } catch (NoSuchMethodException e) {
                // 別のメソッド名を試す
                try {
                    customFormTypeClass.getMethod("responseHandler", consumerClass)
                            .invoke(customForm, responseHandler);
                } catch (NoSuchMethodException e2) {
                    // 最後の手段: 直接フィールドに設定を試みる
                    GeyserAnvilCompatPlugin.getInstance().getLogger()
                            .warning("Could not set responseHandler for CustomForm. Trying alternative method.");
                }
            }

            // フォームを送信
            // FloodgatePlayerを取得してからsendFormを呼び出す
            Object floodgatePlayer = apiClass.getMethod("getPlayer", UUID.class)
                    .invoke(api, player.getUniqueId());
            if (floodgatePlayer != null) {
                floodgatePlayer.getClass().getMethod("sendForm", formClass)
                        .invoke(floodgatePlayer, customForm);
            } else {
                // FloodgatePlayerが見つからない場合は、直接APIから送信を試みる
                apiClass.getMethod("sendForm", UUID.class, formClass)
                        .invoke(api, player.getUniqueId(), customForm);
            }

        } catch (Exception e) {
            GeyserAnvilCompatPlugin.getInstance().getLogger()
                    .severe("Failed to show Step1 form: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Step2: 確認画面（ModalForm）
     * 
     * @param player UIを表示するプレイヤー
     * @param data 合成データ
     */
    private static void showStep2(Player player, AnvilCombinationData data) {
        try {
            // Floodgate APIをリフレクションで取得
            Class<?> apiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
            Object api = apiClass.getMethod("getInstance").invoke(null);
            if (api == null) {
                return;
            }

            // アイテム名を取得
            String leftItemName = "なし";
            if (data.leftSlot >= 0) {
                ItemStack left = player.getInventory().getItem(data.leftSlot);
                if (left != null && !left.getType().isAir()) {
                    leftItemName = left.getType().name();
                    if (left.hasItemMeta() && left.getItemMeta().hasDisplayName()) {
                        leftItemName = left.getItemMeta().getDisplayName();
                    }
                }
            }

            String rightItemName = "なし";
            if (data.rightSlot >= 0) {
                ItemStack right = player.getInventory().getItem(data.rightSlot);
                if (right != null && !right.getType().isAir()) {
                    rightItemName = right.getType().name();
                    if (right.hasItemMeta() && right.getItemMeta().hasDisplayName()) {
                        rightItemName = right.getItemMeta().getDisplayName();
                    }
                }
            }

            // 名前変更は無効化（常に左アイテムの名前を使用）
            // String resultName = data.rename.isEmpty() ? leftItemName : data.rename;
            String resultName = leftItemName;

            // ModalFormを作成
            Class<?> modalFormClass = Class.forName("org.geysermc.floodgate.api.forms.ModalForm");
            Class<?> formClass = Class.forName("org.geysermc.floodgate.api.forms.Form");
            Object modalForm = modalFormClass.getConstructor(String.class, String.class, String.class, String.class)
                    .newInstance(
                            "Confirm Combination",
                            "左スロット: " + leftItemName + "\n右スロット: " + rightItemName + "\n結果: " + resultName,
                            "Combine（合成する）",
                            "Cancel"
                    );

            // responseHandlerを設定（ModalFormResponseHandler）
            Class<?> modalFormResponseClass = Class.forName("org.geysermc.floodgate.api.forms.ModalFormResponse");
            Class<?> consumerClass = Class.forName("java.util.function.Consumer");

            // ラムダ式を作成
            Consumer<Object> responseHandler = (response) -> {
                try {
                    // 応答データを取得（boolean: true=Combine, false=Cancel）
                    boolean confirmed = (Boolean) modalFormResponseClass
                            .getMethod("isConfirmed").invoke(response);

                    if (!confirmed) {
                        // キャンセルされた場合はデータを削除
                        playerDataMap.remove(player.getUniqueId());
                        return;
                    }

                    // データを取得
                    AnvilCombinationData combinationData = playerDataMap.get(player.getUniqueId());
                    if (combinationData == null) {
                        return;
                    }

                    // アイテムを取得
                    ItemStack left = (combinationData.leftSlot >= 0) ? player.getInventory().getItem(combinationData.leftSlot) : null;
                    ItemStack right = (combinationData.rightSlot >= 0) ? player.getInventory().getItem(combinationData.rightSlot) : null;

                    // 金床処理を実行（名前変更は無効化）
                    ProcessResult result = AnvilProcessor.combine(player, left, right, null); // combinationData.rename を null に変更

                    // Step3（結果表示）を表示
                    showStep3(player, result);

                    // データを削除
                    playerDataMap.remove(player.getUniqueId());

                    // 成功した場合はアイテムを処理
                    if (result.success && result.resultItem != null) {
                        // 経験値レベルをチェック
                        if (player.getLevel() < result.xpCost) {
                            player.sendMessage("§cレベルが足りません。必要レベル: " + result.xpCost);
                            // 経験値不足の場合はデータを削除して終了（GUIは既に閉じられている）
                            return;
                        }
                        
                        // 経験値レベルを消費
                        player.setLevel(player.getLevel() - result.xpCost);

                        // 結果アイテムをインベントリに追加
                        HashMap<Integer, ItemStack> leftover = player.getInventory().addItem(result.resultItem);
                        if (!leftover.isEmpty()) {
                            // インベントリが満杯の場合はドロップ
                            for (ItemStack item : leftover.values()) {
                                player.getWorld().dropItemNaturally(player.getLocation(), item);
                            }
                        }

                        // 材料を消費
                        if (left != null && !left.getType().isAir()) {
                            ItemStack newLeft = left.clone();
                            newLeft.setAmount(left.getAmount() - 1);
                            player.getInventory().setItem(combinationData.leftSlot, (newLeft.getAmount() > 0) ? newLeft : null);
                        }
                        if (right != null && !right.getType().isAir()) {
                            ItemStack newRight = right.clone();
                            newRight.setAmount(right.getAmount() - 1);
                            player.getInventory().setItem(combinationData.rightSlot, (newRight.getAmount() > 0) ? newRight : null);
                        }
                    }

                } catch (Exception e) {
                    GeyserAnvilCompatPlugin.getInstance().getLogger()
                            .severe("Failed to handle Step2 response: " + e.getMessage());
                    e.printStackTrace();
                }
            };

            // responseHandlerをFormに設定
            try {
                modalFormClass.getMethod("setResponseHandler", consumerClass)
                        .invoke(modalForm, responseHandler);
            } catch (NoSuchMethodException e) {
                try {
                    modalFormClass.getMethod("responseHandler", consumerClass)
                            .invoke(modalForm, responseHandler);
                } catch (NoSuchMethodException e2) {
                    GeyserAnvilCompatPlugin.getInstance().getLogger()
                            .warning("Could not set responseHandler for ModalForm. Trying alternative method.");
                }
            }

            // フォームを送信
            Object floodgatePlayer = apiClass.getMethod("getPlayer", UUID.class)
                    .invoke(api, player.getUniqueId());
            if (floodgatePlayer != null) {
                floodgatePlayer.getClass().getMethod("sendForm", formClass)
                        .invoke(floodgatePlayer, modalForm);
            } else {
                apiClass.getMethod("sendForm", UUID.class, formClass)
                        .invoke(api, player.getUniqueId(), modalForm);
            }

        } catch (Exception e) {
            GeyserAnvilCompatPlugin.getInstance().getLogger()
                    .severe("Failed to show Step2 form: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Step3: 結果表示（SimpleForm）
     * 
     * @param player UIを表示するプレイヤー
     * @param result 処理結果
     */
    private static void showStep3(Player player, ProcessResult result) {
        try {
            // Floodgate APIをリフレクションで取得
            Class<?> apiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
            Object api = apiClass.getMethod("getInstance").invoke(null);
            if (api == null) {
                return;
            }

            // SimpleFormを作成
            Class<?> simpleFormClass = Class.forName("org.geysermc.floodgate.api.forms.SimpleForm");
            Class<?> formClass = Class.forName("org.geysermc.floodgate.api.forms.Form");
            Object simpleForm = simpleFormClass.getConstructor(String.class)
                    .newInstance("Result");

            // 内容を追加
            String content = result.success 
                    ? "合成成功！\nコスト: " + result.xpCost + "レベル\n" + result.message
                    : "合成失敗\n" + result.message;

            simpleFormClass.getMethod("setContent", String.class)
                    .invoke(simpleForm, content);

            // ボタンを追加
            simpleFormClass.getMethod("addButton", String.class)
                    .invoke(simpleForm, "OK");

            // responseHandlerを設定（SimpleFormResponseHandler）
            // Step3は結果表示のみなので、responseHandlerは空でも良いが、設定しておく
            Class<?> simpleFormResponseClass = Class.forName("org.geysermc.floodgate.api.forms.SimpleFormResponse");
            Class<?> consumerClass = Class.forName("java.util.function.Consumer");

            // ラムダ式を作成（何もしない）
            Consumer<Object> responseHandler = (response) -> {
                // Step3は結果表示のみなので、特に処理は不要
            };

            // responseHandlerをFormに設定
            try {
                simpleFormClass.getMethod("setResponseHandler", consumerClass)
                        .invoke(simpleForm, responseHandler);
            } catch (NoSuchMethodException e) {
                try {
                    simpleFormClass.getMethod("responseHandler", consumerClass)
                            .invoke(simpleForm, responseHandler);
                } catch (NoSuchMethodException e2) {
                    // Step3は結果表示のみなので、エラーは無視
                }
            }

            // フォームを送信
            Object floodgatePlayer = apiClass.getMethod("getPlayer", UUID.class)
                    .invoke(api, player.getUniqueId());
            if (floodgatePlayer != null) {
                floodgatePlayer.getClass().getMethod("sendForm", formClass)
                        .invoke(floodgatePlayer, simpleForm);
            } else {
                apiClass.getMethod("sendForm", UUID.class, formClass)
                        .invoke(api, player.getUniqueId(), simpleForm);
            }

        } catch (Exception e) {
            GeyserAnvilCompatPlugin.getInstance().getLogger()
                    .severe("Failed to show Step3 form: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
