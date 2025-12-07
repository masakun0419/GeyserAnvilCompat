package com.masakun.geyseranvilcompat.data;

/**
 * 金床合成のデータを保持するクラス
 * 
 * プレイヤーが選択した左スロット、右スロット、名前変更の情報を保持します。
 */
public class AnvilCombinationData {
    
    /** 左スロット（インベントリ内のスロット番号） */
    public int leftSlot;
    
    /** 右スロット（インベントリ内のスロット番号） */
    public int rightSlot;
    
    /** 名前変更（空文字列の場合は名前変更なし） */
    public String rename;
    
    /**
     * コンストラクタ
     * 
     * @param leftSlot 左スロット番号
     * @param rightSlot 右スロット番号
     * @param rename 名前変更（nullの場合は空文字列に変換）
     */
    public AnvilCombinationData(int leftSlot, int rightSlot, String rename) {
        this.leftSlot = leftSlot;
        this.rightSlot = rightSlot;
        this.rename = (rename == null) ? "" : rename;
    }
}

