import Foundation
import SwiftUI

private let paper = Color(red: 0.97, green: 0.95, blue: 0.91)
private let ink = Color(red: 0.15, green: 0.22, blue: 0.18)
private let vermilion = Color(red: 0.57, green: 0.22, blue: 0.17)
private let visitDateFormatter: DateFormatter = {
    let formatter = DateFormatter()
    formatter.locale = Locale(identifier: "ja_JP")
    formatter.timeZone = TimeZone(identifier: "Asia/Tokyo")
    formatter.dateFormat = "yyyy年M月d日"
    return formatter
}()

struct Shrine: Identifiable {
    let id, code, region, name, word, seal, kind, highlight, checkpoint: String

    static let catalog = [
        Shrine(id: "kyoto-01", code: "KYOTO01", region: "京都", name: "月庭庵", word: "月庭", seal: "月印", kind: "寺院", highlight: "月を映す小さな池と、苔の庭。", checkpoint: "山門を入って右手の案内板"),
        Shrine(id: "nara-01", code: "NARA01", region: "奈良", name: "青嶺社", word: "青嶺", seal: "嶺印", kind: "神社", highlight: "緑の稜線を望む、石段の先の拝殿。", checkpoint: "拝殿手前の案内板"),
        Shrine(id: "osaka-01", code: "OSAKA01", region: "大阪", name: "水音堂", word: "水音", seal: "水印", kind: "寺院", highlight: "川のせせらぎが聞こえる小さな境内。", checkpoint: "境内入口の案内板")
    ]
}

@main
struct SmartGoshuinApp: App {
    var body: some Scene {
        WindowGroup { Home().preferredColorScheme(.light) }
    }
}

struct Home: View {
    enum Screen: Hashable { case claim, album, shrines }
    enum Mode: String, CaseIterable, Identifiable {
        case folding = "蛇腹", page = "1ページ", grid = "写真一覧"
        var id: Self { self }
    }

    @AppStorage("smart-goshuin.visits.v1") private var data = Data()
    @State private var screen = Screen.claim
    @State private var mode = Mode.folding
    @State private var pageID: String?
    @State private var code = ""
    @State private var claimMessage = ""
    @State private var albumMessage = ""
    @FocusState private var editing: Bool

    private var visits: [String: Date] {
        (try? JSONDecoder().decode([String: Date].self, from: data)) ?? [:]
    }

    private var collected: [Shrine] {
        let saved = visits
        return Shrine.catalog.filter { saved[$0.id] != nil }.sorted {
            let first = saved[$0.id, default: .distantPast]
            let second = saved[$1.id, default: .distantPast]
            return first == second ? $0.id < $1.id : first < second
        }
    }

    var body: some View {
        TabView(selection: $screen) {
            panel("取得") { claim }
                .tabItem { Label("取得", systemImage: "seal") }.tag(Screen.claim)
            panel("アルバム") { album }
                .tabItem { Label("アルバム", systemImage: "book.closed") }.tag(Screen.album)
            panel("寺社情報") { shrines }
                .tabItem { Label("寺社情報", systemImage: "info.circle") }.tag(Screen.shrines)
        }
        .tint(vermilion)
    }

    private func panel<Content: View>(_ title: String, @ViewBuilder content: () -> Content) -> some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 18) { content() }
                    .frame(maxWidth: 650).padding(20).frame(maxWidth: .infinity)
            }
            .background(paper)
            .foregroundStyle(ink)
            .navigationTitle(title)
            .navigationBarTitleDisplayMode(.inline)
        }
    }

    private var claim: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text("訪れた証を、\nスマホに。").font(.system(.largeTitle, design: .serif).weight(.bold))
            Text("現地に掲示されたコードを入力して、無料の記念印を受け取ります。")
            Text("体験版の寺社・記念印・コードは架空です。").font(.footnote)
            TextField("現地コード", text: $code)
                .textFieldStyle(.roundedBorder).textInputAutocapitalization(.characters)
                .autocorrectionDisabled().focused($editing).onSubmit(receive)
            Button("取得する", action: receive).buttonStyle(.borderedProminent)
            if !claimMessage.isEmpty { Text(claimMessage).foregroundStyle(vermilion) }
            DisclosureGroup("体験用のコードを表示") {
                ForEach(Shrine.catalog) { shrine in
                    Button("\(shrine.name)  \(shrine.code)") { code = shrine.code; editing = true }
                        .frame(maxWidth: .infinity, alignment: .leading).padding(.vertical, 5)
                }
            }
        }
    }

    private var album: some View {
        VStack(alignment: .leading, spacing: 18) {
            let entries = collected
            Text("記念印 \(entries.count)枚").font(.title3.weight(.semibold))
            if !albumMessage.isEmpty { Text(albumMessage).font(.footnote) }
            if entries.isEmpty {
                Text("受け取った記念印がここに並びます。")
                Button("取得画面へ") { screen = .claim }.buttonStyle(.bordered)
            } else {
                Picker("表示", selection: $mode) {
                    ForEach(Mode.allCases) { Text($0.rawValue).tag($0) }
                }.pickerStyle(.segmented)

                switch mode {
                case .folding:
                    HStack(spacing: 0) {
                        ForEach(Shrine.catalog.indices, id: \.self) { slot in
                            Group {
                                if slot < entries.count {
                                    let shrine = entries[slot]
                                    Button { open(shrine) } label: {
                                        VStack(spacing: 4) {
                                            stamp(shrine, small: true)
                                            Text(shrine.name).font(.caption)
                                        }.frame(maxWidth: .infinity)
                                    }.buttonStyle(.plain)
                                } else {
                                    Text("未取得").font(.caption).frame(maxWidth: .infinity)
                                }
                            }
                            .frame(height: 142)
                            .background(slot.isMultiple(of: 2) ? Color(red: 0.96, green: 0.91, blue: 0.82) : Color(red: 0.90, green: 0.83, blue: 0.70))
                            .rotationEffect(.degrees(slot.isMultiple(of: 2) ? -4 : 4))
                            .shadow(color: .black.opacity(0.09), radius: 3, y: 4)
                        }
                    }.padding(.vertical, 9)
                case .page:
                    let index = entries.firstIndex { $0.id == pageID } ?? 0
                    VStack(spacing: 12) {
                        stamp(entries[index], small: false)
                        caption(entries[index])
                        HStack {
                            Button("前へ") { if index > 0 { pageID = entries[index - 1].id } }.disabled(index == 0)
                            Spacer()
                            Text("\(index + 1) / \(entries.count)").monospacedDigit()
                            Spacer()
                            Button("次へ") { if index + 1 < entries.count { pageID = entries[index + 1].id } }.disabled(index + 1 == entries.count)
                        }.buttonStyle(.bordered)
                    }.padding(18).background(.white.opacity(0.72), in: RoundedRectangle(cornerRadius: 12))
                case .grid:
                    LazyVGrid(columns: [GridItem(.adaptive(minimum: 125), spacing: 12)], spacing: 12) {
                        ForEach(entries) { shrine in
                            Button { open(shrine) } label: {
                                VStack(spacing: 6) { stamp(shrine, small: true); caption(shrine) }
                                    .frame(maxWidth: .infinity).padding(10)
                                    .background(.white.opacity(0.72), in: RoundedRectangle(cornerRadius: 10))
                            }.buttonStyle(.plain)
                        }
                    }
                }
            }
        }
    }

    private var shrines: some View {
        ForEach(Shrine.catalog) { shrine in
            VStack(alignment: .leading, spacing: 7) {
                Text("\(shrine.region) ／ \(shrine.kind) ／ 架空").font(.caption)
                Text(shrine.name).font(.title2.weight(.semibold))
                Text(shrine.highlight)
                Text("掲示場所の例　\(shrine.checkpoint)").font(.footnote)
            }.frame(maxWidth: .infinity, alignment: .leading).padding(16)
                .background(.white.opacity(0.72), in: RoundedRectangle(cornerRadius: 12))
        }
    }

    private func caption(_ shrine: Shrine) -> some View {
        VStack(spacing: 2) {
            Text(shrine.name).font(.subheadline.weight(.semibold))
            if let date = visits[shrine.id] {
                Text(visitDateFormatter.string(from: date))
                    .font(.caption2)
            }
        }
    }

    private func stamp(_ shrine: Shrine, small: Bool) -> some View {
        ZStack(alignment: .bottomLeading) {
            Color(red: 1, green: 0.98, blue: 0.92)
            VStack(spacing: 0) {
                ForEach(Array(shrine.word.enumerated()), id: \.offset) { pair in
                    Text(String(pair.element)).font(.system(size: small ? 24 : 46, weight: .bold, design: .serif))
                }
            }.frame(maxWidth: .infinity, maxHeight: .infinity)
            Text(shrine.seal).font(.system(size: small ? 9 : 16, weight: .heavy, design: .serif))
                .padding(3).border(vermilion).foregroundStyle(vermilion).padding(6)
        }
        .frame(width: small ? 68 : 140, height: small ? 91 : 192)
        .shadow(color: .black.opacity(0.13), radius: 3, y: 2)
        .accessibilityHidden(true)
    }

    private func open(_ shrine: Shrine) {
        pageID = shrine.id
        mode = .page
    }

    private func receive() {
        let normalized = code.precomposedStringWithCompatibilityMapping.trimmingCharacters(in: .whitespacesAndNewlines).uppercased()
        guard let shrine = Shrine.catalog.first(where: { $0.code == normalized }) else {
            claimMessage = "コードを確認してください。"
            return
        }
        var updated = visits
        guard updated[shrine.id] == nil else {
            claimMessage = "\(shrine.name)の記念印は取得済みです。"
            return
        }
        updated[shrine.id] = Date()
        guard let encoded = try? JSONEncoder().encode(updated) else {
            claimMessage = "保存できませんでした。"
            return
        }
        data = encoded
        editing = false
        code = ""
        claimMessage = ""
        pageID = shrine.id
        albumMessage = "\(shrine.name)の記念印を保存しました。"
        screen = .album
    }
}
