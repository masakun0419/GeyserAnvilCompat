package com.masakun.geyseranvilcompat.data;

import org.bukkit.inventory.ItemStack;

/**
 * 金床処理の結果を保持するクラス
 * 
 * EcoEnchant APIを使用した金床処理の結果を保持します。
 */
public class ProcessResult {
    
    /** 処理が成功したかどうか */
    public boolean success;
    
    /** 結果メッセージ（成功時は成功メッセージ、失敗時はエラーメッセージ） */
    public String message;
    
    /** 結果アイテム（成功時のみ） */
    public ItemStack resultItem;
    
    /** 必要な経験値レベルコスト */
    public int xpCost;
    
    /**
     * コンストラクタ
     * 
     * @param success 成功したかどうか
     * @param message メッセージ
     * @param resultItem 結果アイテム（失敗時はnull）
     * @param xpCost 経験値レベルコスト
     */
    public ProcessResult(boolean success, String message, ItemStack resultItem, int xpCost) {
        this.success = success;
        this.message = message;
        this.resultItem = resultItem;
        this.xpCost = xpCost;
    }
}

