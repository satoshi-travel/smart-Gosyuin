package app.smartgoshuin.preview;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.Normalizer;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class MainActivity extends Activity {
    private enum Screen { CLAIM, ALBUM, SHRINES }
    private enum Mode { FOLDING, PAGE, GRID }

    private static final int PAPER = Color.rgb(248, 244, 234);
    private static final int INK = Color.rgb(39, 55, 46);
    private static final int RED = Color.rgb(146, 56, 44);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("uuuu年M月d日", Locale.JAPAN)
            .withZone(ZoneId.of("Asia/Tokyo"));

    private static final class Shrine {
        final String id, code, region, name, word, seal, kind, highlight, checkpoint;

        Shrine(String id, String code, String region, String name, String word, String seal,
               String kind, String highlight, String checkpoint) {
            this.id = id;
            this.code = code;
            this.region = region;
            this.name = name;
            this.word = word;
            this.seal = seal;
            this.kind = kind;
            this.highlight = highlight;
            this.checkpoint = checkpoint;
        }
    }

    private static final Shrine[] CATALOG = {
        new Shrine("kyoto-01", "KYOTO01", "京都", "月庭庵", "月\n庭", "月印", "寺院", "月を映す小さな池と、苔の庭。", "山門を入って右手の案内板"),
        new Shrine("nara-01", "NARA01", "奈良", "青嶺社", "青\n嶺", "嶺印", "神社", "緑の稜線を望む、石段の先の拝殿。", "拝殿手前の案内板"),
        new Shrine("osaka-01", "OSAKA01", "大阪", "水音堂", "水\n音", "水印", "寺院", "川のせせらぎが聞こえる小さな境内。", "境内入口の案内板")
    };

    private SharedPreferences visits;
    private Screen screen = Screen.CLAIM;
    private Mode mode = Mode.FOLDING;
    private String selectedId = "";
    private String albumMessage = "";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        visits = getSharedPreferences("visits-v1", MODE_PRIVATE);
        if (state != null) {
            screen = Screen.valueOf(state.getString("screen", Screen.CLAIM.name()));
            mode = Mode.valueOf(state.getString("mode", Mode.FOLDING.name()));
            selectedId = state.getString("selectedId", "");
        }
        render();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("screen", screen.name());
        state.putString("mode", mode.name());
        state.putString("selectedId", selectedId);
    }

    private void render() {
        LinearLayout root = column();
        root.setBackgroundColor(PAPER);
        root.setFocusableInTouchMode(true);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets system = insets.getInsets(
                    android.view.WindowInsets.Type.systemBars() | android.view.WindowInsets.Type.displayCutout());
                root.setPadding(system.left, system.top, system.right, system.bottom);
            } else {
                root.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            }
            return insets;
        });

        ScrollView scroll = new ScrollView(this);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout content = column();
        content.setPadding(dp(18), dp(16), dp(18), dp(22));
        scroll.addView(content);
        add(content, title("スマート御朱印集め", 22));
        switch (screen) {
            case CLAIM: claim(content); break;
            case ALBUM: album(content); break;
            case SHRINES: shrines(content); break;
        }

        LinearLayout navigation = new LinearLayout(this);
        addTab(navigation, "取得", Screen.CLAIM);
        addTab(navigation, "アルバム", Screen.ALBUM);
        addTab(navigation, "寺社情報", Screen.SHRINES);
        root.addView(navigation);
        setContentView(root);
        root.requestApplyInsets();
    }

    private void addTab(LinearLayout bar, String text, Screen destination) {
        Button button = button(text, screen == destination, () -> show(destination));
        button.setSelected(screen == destination);
        bar.addView(button, new LinearLayout.LayoutParams(0, dp(52), 1));
    }

    private void show(Screen destination) {
        if (getCurrentFocus() != null) {
            getSystemService(InputMethodManager.class).hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);
        }
        screen = destination;
        render();
    }

    private void claim(LinearLayout parent) {
        add(parent, title("訪れた証を、\nスマホに。", 32));
        add(parent, text("現地に掲示されたコードを入力して、無料の記念印を受け取ります。", 15));
        add(parent, text("体験版の寺社・記念印・コードは架空です。", 13));
        EditText code = new EditText(this);
        code.setSingleLine();
        code.setHint("現地コード");
        code.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        code.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        add(parent, code);
        TextView status = text("", 14);
        status.setTextColor(RED);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        add(parent, button("取得する", true, () -> receive(code, status)));
        code.setOnEditorActionListener((view, action, event) -> {
            if (action != android.view.inputmethod.EditorInfo.IME_ACTION_DONE) return false;
            receive(code, status);
            return true;
        });
        add(parent, status);
        LinearLayout demo = column();
        demo.setVisibility(View.GONE);
        add(parent, button("体験用のコードを表示", false, () ->
            demo.setVisibility(demo.getVisibility() == View.GONE ? View.VISIBLE : View.GONE)));
        for (Shrine shrine : CATALOG) {
            add(demo, button(shrine.name + "  " + shrine.code, false, () -> code.setText(shrine.code)));
        }
        add(parent, demo);
    }

    private void receive(EditText code, TextView status) {
        String normalized = Normalizer.normalize(code.getText().toString(), Normalizer.Form.NFKC)
            .trim().toUpperCase(Locale.ROOT);
        Shrine shrine = Arrays.stream(CATALOG).filter(item -> item.code.equals(normalized)).findFirst().orElse(null);
        if (shrine == null) {
            status.setText("コードを確認してください。");
            return;
        }
        if (visits.contains(shrine.id)) {
            status.setText(shrine.name + "の記念印は取得済みです。");
            return;
        }
        if (!visits.edit().putLong(shrine.id, System.currentTimeMillis()).commit()) {
            status.setText("保存できませんでした。");
            return;
        }
        selectedId = shrine.id;
        albumMessage = shrine.name + "の記念印を保存しました。";
        show(Screen.ALBUM);
    }

    private void album(LinearLayout parent) {
        List<Shrine> entries = Arrays.stream(CATALOG).filter(shrine -> visits.contains(shrine.id))
            .sorted(Comparator.comparingLong((Shrine item) -> visits.getLong(item.id, 0))
                .thenComparing(item -> item.id)).collect(Collectors.toList());
        add(parent, title("記念印 " + entries.size() + "枚", 27));
        if (!albumMessage.isEmpty()) add(parent, text(albumMessage, 13));
        if (entries.isEmpty()) {
            add(parent, text("受け取った記念印がここに並びます。", 15));
            add(parent, button("取得画面へ", true, () -> show(Screen.CLAIM)));
            return;
        }

        LinearLayout controls = new LinearLayout(this);
        addMode(controls, "蛇腹", Mode.FOLDING);
        addMode(controls, "1ページ", Mode.PAGE);
        addMode(controls, "写真一覧", Mode.GRID);
        add(parent, controls);
        switch (mode) {
            case FOLDING: folding(parent, entries); break;
            case PAGE: page(parent, entries); break;
            case GRID: grid(parent, entries); break;
        }
    }

    private void addMode(LinearLayout controls, String text, Mode destination) {
        Button button = button(text, mode == destination, () -> { mode = destination; render(); });
        button.setSelected(mode == destination);
        controls.addView(button, new LinearLayout.LayoutParams(0, dp(48), 1));
    }

    private void folding(LinearLayout parent, List<Shrine> entries) {
        LinearLayout row = new LinearLayout(this);
        row.setPadding(dp(4), dp(8), dp(4), dp(12));
        for (int i = 0; i < CATALOG.length; i++) {
            Shrine shrine = i < entries.size() ? entries.get(i) : null;
            LinearLayout fold = column();
            fold.setGravity(Gravity.CENTER);
            fold.setRotation(i % 2 == 0 ? -4 : 4);
            fold.setElevation(dp(2));
            fold.setBackgroundColor(i % 2 == 0 ? 0xfff1e5cf : 0xffe2d1b0);
            if (shrine == null) {
                fold.addView(text("未取得", 12));
            } else {
                fold.addView(stamp(shrine, true));
                fold.addView(text(shrine.name, 12));
                makeCardAction(fold, shrine);
            }
            row.addView(fold, new LinearLayout.LayoutParams(0, dp(144), 1));
        }
        add(parent, row);
    }

    private void page(LinearLayout parent, List<Shrine> entries) {
        int selected = 0;
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).id.equals(selectedId)) selected = i;
        }
        final int index = selected;
        Shrine shrine = entries.get(index);
        LinearLayout card = card();
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        add(card, stamp(shrine, false));
        add(card, title(shrine.name, 22));
        add(card, text(date(shrine), 14));

        LinearLayout pager = new LinearLayout(this);
        pager.setGravity(Gravity.CENTER_VERTICAL);
        Button back = button("前へ", false, () -> open(entries.get(index - 1)));
        back.setEnabled(index > 0);
        Button next = button("次へ", false, () -> open(entries.get(index + 1)));
        next.setEnabled(index + 1 < entries.size());
        TextView counter = text((index + 1) + " / " + entries.size(), 14);
        counter.setGravity(Gravity.CENTER);
        pager.addView(back, new LinearLayout.LayoutParams(0, dp(48), 1));
        pager.addView(counter, new LinearLayout.LayoutParams(0, dp(48), 1));
        pager.addView(next, new LinearLayout.LayoutParams(0, dp(48), 1));
        add(card, pager);
        add(parent, card);
    }

    private void grid(LinearLayout parent, List<Shrine> entries) {
        LinearLayout row = null;
        for (int i = 0; i < entries.size(); i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(this);
                add(parent, row);
            }
            Shrine shrine = entries.get(i);
            LinearLayout card = card();
            card.setGravity(Gravity.CENTER_HORIZONTAL);
            card.addView(stamp(shrine, true));
            card.addView(text(shrine.name, 16));
            card.addView(text(date(shrine), 12));
            makeCardAction(card, shrine);
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(0, -2, 1);
            size.setMargins(dp(4), 0, dp(4), 0);
            row.addView(card, size);
        }
        if (row != null && entries.size() % 2 == 1) {
            row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        }
    }

    private void makeCardAction(LinearLayout card, Shrine shrine) {
        card.setFocusable(true);
        card.setContentDescription(shrine.name + " " + date(shrine) + " の記念印を開く");
        card.setOnClickListener(view -> open(shrine));
    }

    private void open(Shrine shrine) {
        selectedId = shrine.id;
        mode = Mode.PAGE;
        render();
    }

    private void shrines(LinearLayout parent) {
        add(parent, title("寺社情報", 27));
        for (Shrine shrine : CATALOG) {
            LinearLayout card = card();
            add(card, text(shrine.region + " ／ " + shrine.kind + " ／ 架空", 13));
            add(card, title(shrine.name, 23));
            add(card, text(shrine.highlight, 15));
            add(card, text("掲示場所の例  " + shrine.checkpoint, 13));
            add(parent, card);
        }
    }

    private View stamp(Shrine shrine, boolean small) {
        LinearLayout sheet = column();
        sheet.setGravity(Gravity.CENTER);
        sheet.setLayoutParams(new LinearLayout.LayoutParams(dp(small ? 68 : 136), dp(small ? 100 : 190)));
        sheet.setBackgroundColor(0xfffff9ea);
        sheet.setElevation(dp(2));
        sheet.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        TextView word = title(shrine.word, small ? 22 : 44);
        word.setGravity(Gravity.CENTER);
        sheet.addView(word);
        TextView seal = title(shrine.seal, small ? 10 : 17);
        seal.setTextColor(RED);
        sheet.addView(seal);
        return sheet;
    }

    private String date(Shrine shrine) {
        return DATE.format(Instant.ofEpochMilli(visits.getLong(shrine.id, 0)));
    }

    private LinearLayout column() {
        LinearLayout view = new LinearLayout(this);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }

    private LinearLayout card() {
        LinearLayout view = column();
        view.setPadding(dp(12), dp(10), dp(12), dp(10));
        view.setBackground(background(0xfffffcf5));
        return view;
    }

    private GradientDrawable background(int color) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(8));
        return drawable;
    }

    private void add(LinearLayout parent, View view) {
        LinearLayout.LayoutParams size = view.getLayoutParams() instanceof LinearLayout.LayoutParams
            ? (LinearLayout.LayoutParams) view.getLayoutParams() : new LinearLayout.LayoutParams(-1, -2);
        size.bottomMargin = dp(10);
        parent.addView(view, size);
    }

    private TextView text(String value, int size) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextColor(INK);
        view.setTextSize(size);
        return view;
    }

    private TextView title(String value, int size) {
        TextView view = text(value, size);
        view.setTypeface(Typeface.SERIF, Typeface.BOLD);
        return view;
    }

    private Button button(String label, boolean active, Runnable action) {
        Button view = new Button(this);
        view.setAllCaps(false);
        view.setText(label);
        view.setTextColor(active ? Color.WHITE : INK);
        view.setBackground(background(active ? RED : 0xffeee6d7));
        view.setOnClickListener(button -> action.run());
        return view;
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
