package com.masakun.geyseranvilcompat.calculator;

import com.masakun.geyseranvilcompat.GeyserAnvilCompatPlugin;
import com.willfp.ecoenchants.enchants.EcoEnchant;
import com.willfp.ecoenchants.enchants.EcoEnchants;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.HashMap;
import java.util.Map;

/**
 * 金床の合成結果を計算するクラス（NMS不使用）
 * 
 * Bukkit APIのみを使用して金床合成ロジックを実装します。
 * NMSに依存しないため、バージョン差異による破損がありません。
 * EcoEnchants 10.xとの互換性を確保します。
 */
public class AnvilCalculator {

    /**
     * 金床の合成結果を計算（NMS不使用、Bukkit APIのみ）
     * 
     * @param left 左スロットのアイテム
     * @param right 右スロットのアイテム
     * @param player プレイヤー（使用しないが、将来の拡張のため保持）
     * @return 合成結果のアイテム。結果がない場合はnull
     */
    public static ItemStack calculate(ItemStack left, ItemStack right, Player player) {
        // 両方のスロットが空の場合は結果なし
        if ((left == null || left.getType().isAir()) && (right == null || right.getType().isAir())) {
            return null;
        }

        // 左スロットが空の場合は結果なし
        if (left == null || left.getType().isAir()) {
            return null;
        }

        // 右スロットが空の場合は、左スロットをそのまま返す（リネームのみ可能）
        if (right == null || right.getType().isAir()) {
            return left.clone();
        }

        // 結果アイテムを作成（左スロットをベースにする）
        ItemStack result = left.clone();

        // 1. アイテムの修復処理
        if (canRepair(left, right)) {
            repairItem(result, left, right);
        }

        // 2. エンチャントの合成処理
        combineEnchantments(result, left, right);

        // 3. EcoEnchants 10.x のカスタムエンチャント処理
        if (Bukkit.getPluginManager().isPluginEnabled("EcoEnchants")) {
            applyEcoEnchants(result, left, right);
        }

        return result;
    }

    /**
     * アイテムを修復できるかどうかを判定
     * 
     * @param left 左スロットのアイテム
     * @param right 右スロットのアイテム
     * @return 修復可能な場合true
     */
    private static boolean canRepair(ItemStack left, ItemStack right) {
        // 左スロットが修復可能なアイテムでない場合は修復不可
        if (!(left.getItemMeta() instanceof Damageable)) {
            return false;
        }

        // 右スロットが同じ材料または修復材料の場合のみ修復可能
        Material leftType = left.getType();
        Material rightType = right.getType();

        // 同じアイテムタイプの場合
        if (leftType == rightType) {
            return true;
        }

        // 修復材料のチェック（例：鉄装備 + 鉄インゴット）
        return isRepairMaterial(leftType, rightType);
    }

    /**
     * 修復材料かどうかを判定
     * 
     * @param itemType アイテムの種類
     * @param materialType 材料の種類
     * @return 修復材料の場合true
     */
    private static boolean isRepairMaterial(Material itemType, Material materialType) {
        // 基本的な修復材料のマッピング
        Map<Material, Material> repairMaterials = new HashMap<>();
        repairMaterials.put(Material.IRON_SWORD, Material.IRON_INGOT);
        repairMaterials.put(Material.IRON_AXE, Material.IRON_INGOT);
        repairMaterials.put(Material.IRON_PICKAXE, Material.IRON_INGOT);
        repairMaterials.put(Material.IRON_SHOVEL, Material.IRON_INGOT);
        repairMaterials.put(Material.IRON_HOE, Material.IRON_INGOT);
        repairMaterials.put(Material.IRON_HELMET, Material.IRON_INGOT);
        repairMaterials.put(Material.IRON_CHESTPLATE, Material.IRON_INGOT);
        repairMaterials.put(Material.IRON_LEGGINGS, Material.IRON_INGOT);
        repairMaterials.put(Material.IRON_BOOTS, Material.IRON_INGOT);
        
        repairMaterials.put(Material.GOLDEN_SWORD, Material.GOLD_INGOT);
        repairMaterials.put(Material.GOLDEN_AXE, Material.GOLD_INGOT);
        repairMaterials.put(Material.GOLDEN_PICKAXE, Material.GOLD_INGOT);
        repairMaterials.put(Material.GOLDEN_SHOVEL, Material.GOLD_INGOT);
        repairMaterials.put(Material.GOLDEN_HOE, Material.GOLD_INGOT);
        repairMaterials.put(Material.GOLDEN_HELMET, Material.GOLD_INGOT);
        repairMaterials.put(Material.GOLDEN_CHESTPLATE, Material.GOLD_INGOT);
        repairMaterials.put(Material.GOLDEN_LEGGINGS, Material.GOLD_INGOT);
        repairMaterials.put(Material.GOLDEN_BOOTS, Material.GOLD_INGOT);
        
        repairMaterials.put(Material.DIAMOND_SWORD, Material.DIAMOND);
        repairMaterials.put(Material.DIAMOND_AXE, Material.DIAMOND);
        repairMaterials.put(Material.DIAMOND_PICKAXE, Material.DIAMOND);
        repairMaterials.put(Material.DIAMOND_SHOVEL, Material.DIAMOND);
        repairMaterials.put(Material.DIAMOND_HOE, Material.DIAMOND);
        repairMaterials.put(Material.DIAMOND_HELMET, Material.DIAMOND);
        repairMaterials.put(Material.DIAMOND_CHESTPLATE, Material.DIAMOND);
        repairMaterials.put(Material.DIAMOND_LEGGINGS, Material.DIAMOND);
        repairMaterials.put(Material.DIAMOND_BOOTS, Material.DIAMOND);
        
        repairMaterials.put(Material.NETHERITE_SWORD, Material.NETHERITE_INGOT);
        repairMaterials.put(Material.NETHERITE_AXE, Material.NETHERITE_INGOT);
        repairMaterials.put(Material.NETHERITE_PICKAXE, Material.NETHERITE_INGOT);
        repairMaterials.put(Material.NETHERITE_SHOVEL, Material.NETHERITE_INGOT);
        repairMaterials.put(Material.NETHERITE_HOE, Material.NETHERITE_INGOT);
        repairMaterials.put(Material.NETHERITE_HELMET, Material.NETHERITE_INGOT);
        repairMaterials.put(Material.NETHERITE_CHESTPLATE, Material.NETHERITE_INGOT);
        repairMaterials.put(Material.NETHERITE_LEGGINGS, Material.NETHERITE_INGOT);
        repairMaterials.put(Material.NETHERITE_BOOTS, Material.NETHERITE_INGOT);

        Material expectedMaterial = repairMaterials.get(itemType);
        return expectedMaterial != null && expectedMaterial == materialType;
    }

    /**
     * アイテムを修復
     * 
     * @param result 結果アイテム
     * @param left 左スロットのアイテム
     * @param right 右スロットのアイテム
     */
    private static void repairItem(ItemStack result, ItemStack left, ItemStack right) {
        ItemMeta resultMeta = result.getItemMeta();
        if (!(resultMeta instanceof Damageable damageable)) {
            return;
        }

        Damageable leftDamageable = (Damageable) left.getItemMeta();
        if (leftDamageable == null) {
            return;
        }

        int currentDamage = leftDamageable.getDamage();
        int maxDurability = result.getType().getMaxDurability();
        
        if (maxDurability <= 0) {
            return;
        }

        // 修復量を計算（最大耐久値の25%）
        int repairAmount = maxDurability / 4;
        int newDamage = Math.max(0, currentDamage - repairAmount);
        
        damageable.setDamage(newDamage);
        result.setItemMeta(damageable);
    }

    /**
     * エンチャントを合成
     * 
     * @param result 結果アイテム
     * @param left 左スロットのアイテム
     * @param right 右スロットのアイテム
     */
    private static void combineEnchantments(ItemStack result, ItemStack left, ItemStack right) {
        Map<Enchantment, Integer> resultEnchants = new HashMap<>();
        
        // 左スロットのエンチャントを追加
        if (left.hasItemMeta() && left.getItemMeta().hasEnchants()) {
            resultEnchants.putAll(left.getEnchantments());
        }

        // 右スロットのエンチャントを処理
        Map<Enchantment, Integer> rightEnchants;
        if (right.getType() == Material.ENCHANTED_BOOK && right.hasItemMeta()) {
            // エンチャント本の場合
            ItemMeta rightMeta = right.getItemMeta();
            if (rightMeta instanceof EnchantmentStorageMeta storageMeta) {
                rightEnchants = storageMeta.getStoredEnchants();
            } else {
                rightEnchants = right.getEnchantments();
            }
        } else {
            rightEnchants = right.getEnchantments();
        }

        // 右スロットのエンチャントを統合
        for (Map.Entry<Enchantment, Integer> entry : rightEnchants.entrySet()) {
            Enchantment enchant = entry.getKey();
            int rightLevel = entry.getValue();
            
            if (resultEnchants.containsKey(enchant)) {
                // 同じエンチャントの場合、レベルを統合
                int leftLevel = resultEnchants.get(enchant);
                if (leftLevel == rightLevel) {
                    // 同じレベルの場合、1レベル上げる（最大レベルまで）
                    int newLevel = Math.min(leftLevel + 1, enchant.getMaxLevel());
                    resultEnchants.put(enchant, newLevel);
                } else {
                    // 異なるレベルの場合、高い方を採用
                    resultEnchants.put(enchant, Math.max(leftLevel, rightLevel));
                }
            } else {
                // 新しいエンチャントの場合、追加（互換性チェック）
                if (enchant.canEnchantItem(result)) {
                    resultEnchants.put(enchant, rightLevel);
                }
            }
        }

        // 結果アイテムにエンチャントを適用
        resultEnchants.forEach((enchant, level) -> {
            if (enchant.canEnchantItem(result)) {
                result.addUnsafeEnchantment(enchant, level);
            }
        });
    }

    /**
     * EcoEnchants 10.x のカスタムエンチャントを適用
     * 
     * @param result 結果アイテム
     * @param left 左スロットのアイテム
     * @param right 右スロットのアイテム
     */
    private static void applyEcoEnchants(ItemStack result, ItemStack left, ItemStack right) {
        try {
            EcoEnchants ecoEnchants = EcoEnchants.INSTANCE;
            
            // 左スロットと右スロットのEcoEnchantを取得
            Map<EcoEnchant, Integer> leftEcoEnchants = getEcoEnchants(left);
            Map<EcoEnchant, Integer> rightEcoEnchants = getEcoEnchants(right);

            // エンチャントを統合
            Map<EcoEnchant, Integer> resultEcoEnchants = new HashMap<>(leftEcoEnchants);

            for (Map.Entry<EcoEnchant, Integer> entry : rightEcoEnchants.entrySet()) {
                EcoEnchant enchant = entry.getKey();
                int rightLevel = entry.getValue();

                if (resultEcoEnchants.containsKey(enchant)) {
                    // 同じエンチャントの場合、レベルを統合
                    int leftLevel = resultEcoEnchants.get(enchant);
                    if (leftLevel == rightLevel) {
                        // 同じレベルの場合、1レベル上げる
                        int maxLevel = enchant.getMaxLevel();
                        int newLevel = Math.min(leftLevel + 1, maxLevel);
                        resultEcoEnchants.put(enchant, newLevel);
                    } else {
                        // 異なるレベルの場合、高い方を採用
                        resultEcoEnchants.put(enchant, Math.max(leftLevel, rightLevel));
                    }
                } else {
                    // 新しいエンチャントの場合、追加
                    if (enchant.canEnchantItem(result)) {
                        resultEcoEnchants.put(enchant, rightLevel);
                    }
                }
            }

            // 結果アイテムにEcoEnchantを適用
            // EcoEnchantはEnchantmentを継承しているので、直接適用可能
            for (Map.Entry<EcoEnchant, Integer> entry : resultEcoEnchants.entrySet()) {
                EcoEnchant enchant = entry.getKey();
                int level = entry.getValue();
                if (enchant.canEnchantItem(result)) {
                    // EcoEnchantはEnchantmentを継承しているので、直接適用
                    result.addUnsafeEnchantment(enchant, level);
                }
            }
        } catch (Exception e) {
            // EcoEnchantsの処理でエラーが発生しても続行
            GeyserAnvilCompatPlugin.getInstance().getLogger()
                    .warning("Failed to apply EcoEnchants: " + e.getMessage());
        }
    }

    /**
     * ItemStackからEcoEnchantを取得
     * 
     * @param item アイテム
     * @return EcoEnchantとレベルのマップ
     */
    private static Map<EcoEnchant, Integer> getEcoEnchants(ItemStack item) {
        Map<EcoEnchant, Integer> ecoEnchants = new HashMap<>();
        
        if (item == null || !item.hasItemMeta() || !item.getItemMeta().hasEnchants()) {
            return ecoEnchants;
        }

        try {
            EcoEnchants ecoEnchantsInstance = EcoEnchants.INSTANCE;
            
            for (Map.Entry<Enchantment, Integer> entry : item.getEnchantments().entrySet()) {
                Enchantment enchant = entry.getKey();
                int level = entry.getValue();
                
                // EcoEnchantかどうかを確認（getByKeyを使用）
                EcoEnchant ecoEnchant = ecoEnchantsInstance.getByKey(enchant.getKey());
                if (ecoEnchant != null) {
                    ecoEnchants.put(ecoEnchant, level);
                }
            }
        } catch (Exception e) {
            // エラーは無視
        }

        return ecoEnchants;
    }

    /**
     * 金床の修復コスト（レベルコスト）を計算（NMS不使用）
     * 
     * @param left 左スロットのアイテム
     * @param right 右スロットのアイテム
     * @param player プレイヤー（使用しないが、将来の拡張のため保持）
     * @return 修復コスト（必要な経験値レベル）
     */
    public static int getRepairCost(ItemStack left, ItemStack right, Player player) {
        int cost = 0;

        // 左スロットが空の場合はコスト0
        if (left == null || left.getType().isAir()) {
            return 0;
        }

        // 右スロットが空の場合は、リネームコストのみ（1レベル）
        if (right == null || right.getType().isAir()) {
            return 1;
        }

        // エンチャントのコストを計算
        cost += calculateEnchantmentCost(left, right);

        // 修復コストを計算
        if (canRepair(left, right)) {
            cost += calculateRepairCost(left);
        }

        // 最小コストは1レベル
        return Math.max(1, cost);
    }

    /**
     * エンチャントのコストを計算
     * 
     * @param left 左スロットのアイテム
     * @param right 右スロットのアイテム
     * @return エンチャントコスト
     */
    private static int calculateEnchantmentCost(ItemStack left, ItemStack right) {
        int cost = 0;

        // 左スロットのエンチャント数
        if (left.hasItemMeta() && left.getItemMeta().hasEnchants()) {
            cost += left.getEnchantments().size();
        }

        // 右スロットのエンチャント数
        Map<Enchantment, Integer> rightEnchants;
        if (right.getType() == Material.ENCHANTED_BOOK && right.hasItemMeta()) {
            ItemMeta rightMeta = right.getItemMeta();
            if (rightMeta instanceof EnchantmentStorageMeta storageMeta) {
                rightEnchants = storageMeta.getStoredEnchants();
            } else {
                rightEnchants = right.getEnchantments();
            }
        } else {
            rightEnchants = right.getEnchantments();
        }

        cost += rightEnchants.size();

        return cost;
    }

    /**
     * 修復コストを計算
     * 
     * @param item アイテム
     * @return 修復コスト
     */
    private static int calculateRepairCost(ItemStack item) {
        if (!(item.getItemMeta() instanceof Damageable damageable)) {
            return 0;
        }

        int damage = damageable.getDamage();
        int maxDurability = item.getType().getMaxDurability();
        
        if (maxDurability <= 0 || damage == 0) {
            return 0;
        }

        // ダメージの割合に基づいてコストを計算
        double damageRatio = (double) damage / maxDurability;
        return (int) Math.ceil(damageRatio * 2); // 最大2レベル
    }
}
