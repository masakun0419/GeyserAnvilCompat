# Geyser Bedrock 専用金床 UI プラグイン

## 1. 概要
### サーバー概要
- Purpur 1.19.4
- Java 17

### 1.1 目的
Geyser 経由で接続している Bedrock プレイヤーが金床を利用した際、
**EcoEnchant APIを使用したJava版金床ロジックと完全同等の結果を提供する**ことを目的とする。

特に次の問題を解決する：

- Geyser 標準の金床処理は EcoEnchant 等プラグインと互換性がない  
- Bedrock プレイヤーのみ処理に差異が発生する

そのため、Bedrock プレイヤーが金床を開いた際に **処理へ割り込み、Bedrock Form UI（CustomForm/ModalForm/SimpleForm）を表示**し、
内部処理は **EcoEnchant API の `applyAnvilCombination()` を直接呼び出し**て Java と同じ結果を生成する。

---

## 2. 背景・課題

### 2.1 Geyser 金床の仕組み
Bedrock クライアントは Java 金床 UI を直接扱えないため、
Geyser が内部で UI 変換をしており、金床ロジックも部分的にエミュレートされる。

その結果：

- EcoEnchant のカスタムエンチャント統合処理が動作しない  
- Java と Bedrock で金床動作が不一致  
- レベルコストや名称変更が正しく伝わらない場合がある

### 2.2 解決策
- Geyserユーザーを検知し、金床オープン時に **公式GUI表示をキャンセル**  
- サーバー側で **Bedrock Form UI（CustomForm/ModalForm/SimpleForm）を表示**（NMS不使用）
- 合成処理はサーバー側で **EcoEnchant API を直接呼び出し**  
  → `EcoEnchantsAPI.applyAnvilCombination()` で結果を得る  
  → EcoEnchant の処理がそのまま適用される

---

## 3. 対象環境

- Purpur 1.19.4（Paper 1.19.4互換）
- Java 17
- Maven
- Geyser / Floodgate（必須）
- EcoEnchant v10.14.0（必須）

---

## 4. アーキテクチャ概要

### 4.1 全体構成
```
┌─────────────────────────────────────────┐
│     Bedrock Player (Geyser Client)     │
└─────────────────┬───────────────────────┘
                  │
                  ▼
         ┌────────────────┐
         │   Floodgate    │
         │  (Bedrock識別)  │
         └────────┬───────┘
                  │
                  ▼
         ┌────────────────┐
         │  Paper Server  │
         │   (1.19.4)     │
         └────────┬───────┘
                  │
      ┌───────────┴───────────┐
      │                       │
      ▼                       ▼
┌─────────────────┐   ┌─────────────────┐
│ GeyserAnvilCompat│   │  EcoEnchants    │
│   (本プラグイン)   │   │   v10.14.0      │
├─────────────────┤   └─────────────────┘
│ • Bedrock判定    │           ▲
│ • GUI割り込み     │           │
│ • Form UI表示    │           │
│ • API呼び出し ───┼───────────┘
└─────────────────┘
```

---

## 5. プロジェクト構造

### 5.1 フォルダ階層
```
GeyserAnvilCompat/
├── pom.xml                          # Mavenプロジェクト設定
├── README.md                        # このファイル
│
├── main/
│   ├── java/
│   │   └── com/masakun/geyseranvilcompat/
│   │       ├── GeyserAnvilCompatPlugin.java    # プラグインエントリポイント
│   │       │
│   │       ├── calculator/
│   │       │   └── AnvilCalculator.java        # 金床計算ロジック（EcoEnchants API使用）
│   │       │
│   │       ├── data/
│   │       │   ├── AnvilCombinationData.java   # 金床合成データ
│   │       │   └── ProcessResult.java          # 処理結果
│   │       │
│   │       ├── gui/
│   │       │   └── AnvilGUIManager.java         # カスタム金床GUI管理（Java版UI）
│   │       │
│   │       ├── listener/
│   │       │   ├── AnvilOpenListener.java       # 金床オープンイベント処理
│   │       │   ├── AnvilGUIClickListener.java   # カスタムGUIクリック処理
│   │       │   ├── AnvilGUICloseListener.java   # カスタムGUIクローズ処理
│   │       │   ├── AnvilClickListener.java     # 金床クリック処理（未使用）
│   │       │   └── ChatInputListener.java       # チャット入力処理（名前変更、無効化）
│   │       │
│   │       ├── processor/
│   │       │   └── AnvilProcessor.java         # 金床処理の統合管理
│   │       │
│   │       └── ui/
│   │           └── AnvilUI.java                # Bedrock Form UI（CustomForm/ModalForm/SimpleForm）
│   │
│   └── resources/
│       └── plugin.yml                          # プラグイン設定ファイル
│
└── target/                                    # ビルド出力（Maven生成）
    └── GeyserAnvilCompat-0.1.0-SNAPSHOT.jar  # ビルド済みJARファイル
```

### 5.2 パッケージ構成
- **`com.masakun.geyseranvilcompat`**: メインパッケージ
  - **`calculator`**: 金床計算ロジック（EcoEnchants API統合）
  - **`data`**: データクラス（合成データ、処理結果）
  - **`gui`**: Java版カスタムGUI管理
  - **`listener`**: イベントリスナー
  - **`processor`**: 処理統合管理
  - **`ui`**: Bedrock Form UI実装

---

## 6. コンポーネント定義

### 6.1 GeyserAnvilCompatPlugin
- プラグインエントリポイント
- Listener登録（AnvilOpenListener, FormResponseListener）
- Floodgate API の存在チェック
- シングルトンパターンでインスタンス管理

### 6.2 AnvilOpenListener
- `InventoryOpenEvent` を監視
- 対象が金床 & Bedrockプレイヤー（Floodgate経由）の場合：
  - `event.setCancelled(true)` で通常の金床UIをキャンセル
  - `AnvilGUIManager.openCustomAnvilInventory(player)` でInventory GUIを開く
- Floodgate APIをリフレクションで使用（依存関係なし）

### 6.3 AnvilGUIManager
- Inventory GUI（9スロット）を使用したカスタム金床GUIを管理
- Bedrock/Java両対応のInventory GUIを実装
- **スロット定義**:
  - `SLOT_LEFT = 0`: 左アイテムスロット
  - `SLOT_RIGHT = 2`: 右アイテムスロット
  - `SLOT_RESULT = 4`: 結果スロット（表示専用ダミーアイテム）
  - その他: 装飾アイテムやボタンスロット
- **結果スロットの管理**:
  - 条件が揃うまで結果スロットは空（duplicationバグを防ぐ）
  - 条件が揃った場合のみ、表示用のダミーアイテム（clone）を置く
  - GUI終了時は結果スロットのアイテムを返却しない（左・右スロットのみ返却）
- **スロット保護**:
  - 右側GUIの使用禁止ブロック（rawSlot 30-53）はすべてキャンセル
  - 左・右・結果スロット以外はすべてクリックキャンセル
- **参照共有の防止**:
  - すべてのアイテム取得時に`clone()`を使用して参照共有を防止

### 6.4 AnvilUI
- Bedrock Form UIを使用したカスタム金床GUIを表示（現在は未使用）
- **Step1: CustomForm** - 左右スロット選択（名前変更入力は無効化）
- **Step2: ModalForm** - 確認画面
- **Step3: SimpleForm** - 結果表示
- Floodgate APIを使用してForm UIを送信（リフレクション使用）

### 6.5 AnvilGUIClickListener
- カスタム金床GUI（Inventory GUI）のクリックイベントを処理
- 左・右スロットのクリック時は結果を再計算
- 結果スロットのクリック時は実際の結果アイテムを取得してプレイヤーに渡す
- 右側GUIの使用禁止ブロック（rawSlot 30-53）はすべてキャンセル
- Bedrockプレイヤーのみ処理

### 6.6 AnvilGUICloseListener
- カスタム金床GUIが閉じられたときのイベントを処理
- 左・右スロットのアイテムのみ返却（結果スロットは返却しない）
- 結果スロットは表示専用ダミーアイテムのため、返却するとduplicationが起きる

### 6.7 AnvilProcessor
- EcoEnchant APIを使用して金床の合成処理を実行
- `EcoEnchantsAPI.applyAnvilCombination(left, right)` を呼び出し
- `EcoEnchantsAPI.calculateAnvilCost(left, right)` でコスト計算
- XPコストチェック、エラーハンドリングを実装（名前変更は無効化）
- リフレクションを使用してEcoEnchant APIを呼び出し

### 6.8 データ構造
- **AnvilCombinationData**: 金床合成のデータ（左スロット、右スロット、名前変更は無効化）
- **ProcessResult**: 処理結果（成功/失敗、メッセージ、結果アイテム、XPコスト）

---

## 7. イベント処理フロー

### 7.1 金床を開く処理
```
Bedrock Player が金床を右クリック
↓
InventoryOpenEvent 発火
↓
AnvilOpenListener が検知
↓
Bedrockプレイヤー判定（Floodgate API使用）
↓ Yes
通常の金床UIをキャンセル（event.setCancelled(true)）
↓
AnvilGUIManager.openCustomAnvilInventory() でInventory GUIを開く
↓
9スロットのカスタム金床GUIが表示される
```

### 7.2 Inventory GUI処理フロー
```
Inventory GUI（9スロット）
├─ 左スロット（SLOT_LEFT = 0）: アイテムを配置可能
├─ 右スロット（SLOT_RIGHT = 2）: アイテムを配置可能
├─ 結果スロット（SLOT_RESULT = 4）: 表示専用（条件が揃うまで空）
├─ 合成ボタン（SLOT_COMBINE = 5）: クリックで合成実行
└─ 閉じるボタン（SLOT_CLOSE = 8）: クリックでGUIを閉じる
↓
左・右スロットにアイテムを配置
↓
結果スロットに表示用ダミーアイテムが表示される（条件が揃った場合のみ）
↓
結果スロットをクリック
↓
実際の結果アイテムを計算してプレイヤーに渡す
↓
材料を消費、経験値レベルを消費
↓
結果スロットをクリア
```

### 7.3 Form UI処理フロー（参考：現在は未使用）
```
Step1: CustomForm（アイテム選択）
├─ 左スロット選択（ドロップダウン）
├─ 右スロット選択（ドロップダウン）
└─ 名前変更入力（テキストフィールド）※無効化
↓
FormResponseListener が応答を処理
↓
Step2: ModalForm（確認画面）
├─ 左スロットのアイテム名
├─ 右スロットのアイテム名
├─ 結果の名前（rename がある場合）※無効化
├─ Combine（合成する）ボタン
└─ Cancel ボタン
↓
FormResponseListener が応答を処理
↓
AnvilProcessor.combine() を実行
├─ EcoEnchant API を呼び出し
├─ 名前変更を適用 ※無効化
├─ XPコストを計算
└─ エラーチェック
↓
Step3: SimpleForm（結果表示）
├─ 成功時：成功メッセージ、XPコスト表示
└─ 失敗時：理由 + エラーメッセージ
↓
成功時のみ：
├─ 経験値レベルを消費
├─ 結果アイテムをインベントリに追加
└─ 材料を消費
```

---

## 8. ビルド方法

### 8.1 必要な環境
- Java 17以上
- Maven 3.6以上

### 8.2 ビルドコマンド
```bash
cd GeyserAnvilCompat
mvn clean package
```

ビルドが成功すると、`target/GeyserAnvilCompat-0.1.0-SNAPSHOT.jar` が生成されます。

### 8.3 依存関係
- Spigot API 1.19.4（provided scope）
- Floodgate API（実行時のみ、リフレクションで使用）
- EcoEnchant API（実行時のみ、リフレクションで使用）

---

## 9. インストール・使用方法

### 9.1 必要なプラグイン
- **Geyser-Spigot**: Bedrockプレイヤーの接続に必要（必須）
- **Floodgate**: Bedrockプレイヤーの識別に必要（必須）
- **EcoEnchant v10.14.0**: 金床処理に必要（必須）

### 9.2 インストール手順
1. ビルドしたJARファイルをサーバーの`plugins`フォルダに配置
2. サーバーを起動
3. ログに `Floodgate API detected. Bedrock player detection enabled.` が表示されれば正常

### 9.3 動作確認
1. Bedrockプレイヤーでサーバーに接続
2. 金床を右クリック
3. ログに `[DEBUG] Opened custom anvil GUI for Bedrock player: <プレイヤー名>` が表示されれば正常
4. カスタム金床GUI（Inventory GUI）が表示されることを確認
5. 左スロットにアイテムを配置
6. 右スロットにアイテムを配置（オプション）
7. 結果スロットに表示用ダミーアイテムが表示されることを確認
8. 結果スロットをクリックして合成を実行
9. 材料が消費され、結果アイテムがインベントリに追加されることを確認

---

## 10. 実装の詳細

### 10.1 技術的な特徴
- **NMS不使用**: NMSに依存せず、Paper APIとFloodgate APIのみを使用
- **Inventory GUI使用**: 9スロットのカスタムInventory GUIを使用（Bedrock/Java両対応）
- **EcoEnchant API直接呼び出し**: `EcoEnchantsAPI.applyAnvilCombination()` を直接呼び出し
- **リフレクションの使用**: Floodgate APIとEcoEnchant APIをリフレクションで取得することで、依存関係なしで動作
- **名前変更機能**: 現在無効化されています（後で有効化する可能性があるため、コードはコメントアウトで保持）
- **duplicationバグ対策**:
  - 結果スロットは表示専用（ダミーアイテム）で、条件が揃うまで空
  - GUI終了時は結果スロットのアイテムを返却しない（左・右スロットのみ返却）
  - すべてのアイテム取得時に`clone()`を使用して参照共有を防止
  - 右側GUIの使用禁止ブロック（rawSlot 30-53）はすべてキャンセル

### 10.2 UI仕様

#### Inventory GUI（現在使用中）
- **タイトル**: "Bedrock Anvil"
- **スロット構成**（9スロット）:
  - スロット0: 左アイテムスロット（配置可能）
  - スロット1: ＋表示（装飾、クリック不可）
  - スロット2: 右アイテムスロット（配置可能）
  - スロット3: →表示（装飾、クリック不可）
  - スロット4: 結果スロット（表示専用、条件が揃うまで空）
  - スロット5: 合成ボタン（クリックで合成実行）
  - スロット6: 名前変更ボタン（無効化）
  - スロット7: 空スロット（クリック不可）
  - スロット8: 閉じるボタン（クリックでGUIを閉じる）
- **結果スロットの動作**:
  - 条件が揃うまで空（左スロットが空、または処理が失敗した場合）
  - 条件が揃った場合のみ、表示用のダミーアイテム（clone）を表示
  - GUI終了時は返却しない（duplicationバグを防ぐ）
- **スロット保護**:
  - 右側GUIの使用禁止ブロック（rawSlot 30-53）はすべてキャンセル
  - 左・右・結果スロット以外はすべてクリックキャンセル

#### Form UI（参考：現在は未使用）
- **Step1: CustomForm**
  - タイトル: "Bedrock Anvil - Item Selection"
  - 左スロット選択（ドロップダウン）
  - 右スロット選択（ドロップダウン）
  - 名前変更（テキストフィールド、オプション）※無効化

- **Step2: ModalForm**
  - タイトル: "Confirm Combination"
  - 内容: 左スロット、右スロット（結果の名前は無効化）
  - ボタン: "Combine（合成する）" / "Cancel"

- **Step3: SimpleForm**
  - タイトル: "Result"
  - 内容: 成功/失敗メッセージ、XPコスト
  - ボタン: "OK"

### 10.3 注意事項
- Floodgateがインストールされていない場合、Bedrockプレイヤーの判定ができません
- EcoEnchant v10.14.0がインストールされていない場合、金床処理が実行できません
- 結果スロットは表示専用（ダミーアイテム）のため、GUI終了時に返却されません
- 右側GUIの使用禁止ブロック（rawSlot 30-53）にアイテムを置こうとするとキャンセルされます
- エラーが発生した場合は、サーバーログを確認してください

### 10.4 duplicationバグ対策
本プラグインでは、Bedrock用カスタム金床GUIでのアイテム複製（duplication）バグを完全に防ぐため、以下の対策を実装しています：

- **結果スロットの管理**:
  - 条件が揃うまで結果スロットは空（バニラ金床と同様）
  - 条件が揃った場合のみ、表示用のダミーアイテム（clone）を表示
  - GUI終了時は結果スロットのアイテムを返却しない（左・右スロットのみ返却）

- **参照共有の防止**:
  - すべてのアイテム取得時に`clone()`を使用して参照共有を防止
  - これにより、Bedrock → Geyser → サーバ同期時の複製を防止

- **スロット保護**:
  - 右側GUIの使用禁止ブロック（rawSlot 30-53）はすべてキャンセル
  - 左・右・結果スロット以外はすべてクリックキャンセル
  - これにより、意図しないスロットへのアイテム配置を防止

---

## 11. 今後検討すべき点（TBD）

- Form UIのデザイン改善
- エラーメッセージの多言語対応
- 連続合成時の処理効率の改善
- エラーハンドリングの強化
- Floodgate APIのバージョン互換性の向上

---

## 12. まとめ

この実装により：

- ✅ Bedrock プレイヤーでも Java 版と同等の金床ロジックが利用可能  
- ✅ EcoEnchant v10.14.0 の金床処理を直接使用  
- ✅ Geyser 環境でも統一した体験を提供可能  
- ✅ Inventory GUIを使用した直感的な操作（Bedrock/Java両対応）
- ✅ NMSに依存しない安全な実装
- ✅ リフレクションを使用したバージョン非依存の実装
- ✅ duplicationバグを完全に防止（結果スロットは表示専用）
- ✅ 参照共有を防止（すべてのアイテム取得時にclone()を使用）

**実装完了**: プロジェクト構築 → コード実装 → ビルド成功 ✅

---
# sampleImage
![GUI](sampleImage/IMG_0092.PNG)
![GUI](sampleImage/IMG_0093.PNG)
![GUI](sampleImage/IMG_0094.PNG)