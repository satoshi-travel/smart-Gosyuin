# スマート御朱印集め 0.1

寺社を訪れた人が、無料のデジタル記念印をスマホに集める独立アプリです。iOSはSwiftUI、AndroidはJavaとAndroid標準の画面部品で実装しています。

## 体験できること

- **取得** — 現地に掲示する想定のコードを入力すると、記念印と取得日を端末内に保存します。同じ記念印の再取得を防ぎます。
- **アルバム** — 蛇腹、1ページ、写真一覧の3表示を切り替えられます。蛇腹または写真一覧の記念印を押すと、該当ページが開きます。
- **寺社情報** — 所在エリア、神社／寺院の種別、見どころ、コード掲示場所の例を確認できます。

京都・奈良・大阪の掲載先、記念印、コードは架空です。体験用コードはアプリ内で開けます。現地判定、寺社による発行、端末間同期、ストア公開用の署名設定は未実装です。ブラウザー版とネイティブ版では履歴が別になります。

## Windowsから確認する

1. ZIPを展開し、スマート御朱印集め専用のGitHubリポジトリを作ります。展開した `SmartGoshuin` フォルダーの**中身**を登録し、リポジトリ直下に `codemagic.yaml`、`ios/`、`android/` が並ぶようにします。
2. Codemagicでそのリポジトリを追加し、`codemagic.yaml` を使います。確認したいOSのワークフローを実行します。

| OS | ワークフロー | Artifactsから取得するファイル |
| --- | --- | --- |
| iOS | Smart Goshuin — iOS preview | SmartGoshuin_iOS_Preview.zip |
| Android | Smart Goshuin — Android preview | SmartGoshuin_Android_Preview.apk |

3. [Appetize](https://appetize.io/)にビルド成果物をアップロードします。iOSはZIPのまま、AndroidはAPKを指定します。AndroidのデバッグAPKはAndroid端末での確認にも使えます。iOSのシミュレーターZIPはAppetizeで使う形式です。iPhone実機向けには、別途署名した実機ビルドが必要です。
4. 「取得」から「体験用のコードを表示」を開き、`KYOTO01` と `NARA01` を順に取得します。蛇腹、1ページ、写真一覧を切り替え、1ページ表示で前後に移動します。同じ端末でアプリを再起動して、取得済みの記念印が残ることを確認します。最後に、取得済みコードと無効なコードの表示、寺社情報の3件を確認します。

## ローカル開発

- iOS（Mac）— `ios` で `xcodegen generate` を実行し、生成された `SmartGoshuin.xcodeproj` をXcodeで開きます。iOS 17以降を対象にしています。
- Android（WindowsまたはMac）— JDK 17、Gradle 8.11.1、Android SDK 35を用意し、Android Studioで `android` を開きます。Gradleディストリビューションにはローカルの8.11.1を選びます。CLIでは `gradle -p android :app:assembleDebug` でビルドできます。Android 8.0以降を対象にしています。

確認用ビルドの形式は [Appetize iOSガイド](https://docs.appetize.io/platform/app-management/uploading-apps/ios) と [Androidガイド](https://docs.appetize.io/platform/app-management/uploading-apps/android) を参照してください。
