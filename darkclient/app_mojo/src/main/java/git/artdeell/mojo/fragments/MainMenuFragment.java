package git.artdeell.mojo.fragments;

import static git.artdeell.mojo.Tools.openPath;
import static git.artdeell.mojo.Tools.shareLog;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.kdt.mcgui.ProgressLayout;

import git.artdeell.mojo.BuildConfig;
import git.artdeell.mojo.CustomControlsActivity;
import git.artdeell.mojo.MojoApplication;
import git.artdeell.mojo.R;
import git.artdeell.mojo.Tools;
import git.artdeell.mojo.authenticator.accounts.Accounts;
import git.artdeell.mojo.dark.DarkConfig;
import git.artdeell.mojo.dark.DarkInstaller;
import git.artdeell.mojo.dark.DarkUpdater;
import git.artdeell.mojo.dark.OptPack;
import git.artdeell.mojo.extra.ExtraConstants;
import git.artdeell.mojo.extra.ExtraCore;
import git.artdeell.mojo.instances.Instance;
import git.artdeell.mojo.instances.Instances;
import git.artdeell.mojo.prefs.LauncherPreferences;
import git.artdeell.mojo.utils.FileUtils;

import java.io.File;
import java.io.IOException;

/**
 * DarkClient home screen (landscape): pick 1.21.11 / 1.21.8, toggle DarkCare, pick an optimisation pack, play.
 */
public class MainMenuFragment extends Fragment {
    public static final String TAG = "MainMenuFragment";

    private static final int BG = Color.parseColor("#0B0B12");
    private static final int PANEL = Color.parseColor("#151522");
    private static final int PANEL_HI = Color.parseColor("#1D1D30");
    private static final int ACCENT = Color.parseColor("#8B5CFF");
    private static final int ACCENT2 = Color.parseColor("#22D3EE");
    private static final int TEXT = Color.parseColor("#F2F2FA");
    private static final int MUTED = Color.parseColor("#8A8AA5");

    private String mSelected;
    private OptPack mPack;
    private boolean mBusy;

    private final LinearLayout[] mVersionCards = new LinearLayout[DarkConfig.GAME_VERSIONS.length];
    private final TextView[] mVersionStatus = new TextView[DarkConfig.GAME_VERSIONS.length];
    private final TextView[] mPackChips = new TextView[OptPack.values().length];
    private TextView mPackDescription;
    private Button mPlay;
    private ProgressBar mProgress;
    private TextView mStatus;
    private Switch mModSwitch;

    public MainMenuFragment() {
        super();
    }

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable box(int color, float radiusDp, int strokeColor, int strokeDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        if (strokeDp > 0) g.setStroke(dp(strokeDp), strokeColor);
        return g;
    }

    private TextView text(String s, float sp, int color, boolean bold) {
        TextView t = new TextView(requireContext());
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        mSelected = LauncherPreferences.DEFAULT_PREF.getString(DarkConfig.PREF_VERSION, DarkConfig.GAME_VERSIONS[0]);
        boolean known = false;
        for (String v : DarkConfig.GAME_VERSIONS) if (v.equals(mSelected)) known = true;
        if (!known) mSelected = DarkConfig.GAME_VERSIONS[0];
        mPack = OptPack.fromName(LauncherPreferences.DEFAULT_PREF.getString(DarkConfig.PREF_PACK, OptPack.LIGHT.name()));

        LinearLayout root = new LinearLayout(requireContext());
        root.setOrientation(LinearLayout.HORIZONTAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(16), dp(8), dp(16), dp(8));
        root.setWeightSum(2f);

        root.addView(buildLeft(), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        View gap = new View(requireContext());
        root.addView(gap, new LinearLayout.LayoutParams(dp(12), 1));
        ScrollView sv = new ScrollView(requireContext());
        sv.setFillViewport(true);
        sv.addView(buildRight());
        root.addView(sv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        return root;
    }

    private View buildLeft() {
        LinearLayout col = new LinearLayout(requireContext());
        col.setOrientation(LinearLayout.VERTICAL);

        TextView title = text("DarkClient", 30, ACCENT, true);
        col.addView(title);
        TextView sub = text("Minecraft Java · Fabric · DarkCare", 13, MUTED, false);
        col.addView(sub);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        lp.topMargin = dp(12);
        LinearLayout cards = new LinearLayout(requireContext());
        cards.setOrientation(LinearLayout.HORIZONTAL);
        cards.setWeightSum(DarkConfig.GAME_VERSIONS.length);
        for (int i = 0; i < DarkConfig.GAME_VERSIONS.length; i++) {
            final String mc = DarkConfig.GAME_VERSIONS[i];
            LinearLayout card = new LinearLayout(requireContext());
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER);
            card.setPadding(dp(8), dp(8), dp(8), dp(8));
            TextView ver = text(mc, 26, TEXT, true);
            ver.setGravity(Gravity.CENTER);
            TextView st = text("", 12, MUTED, false);
            st.setGravity(Gravity.CENTER);
            card.addView(ver);
            card.addView(st);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
            cp.setMargins(dp(i == 0 ? 0 : 6), 0, dp(i == DarkConfig.GAME_VERSIONS.length - 1 ? 0 : 6), 0);
            card.setOnClickListener(v -> {
                if (mBusy) return;
                mSelected = mc;
                LauncherPreferences.DEFAULT_PREF.edit().putString(DarkConfig.PREF_VERSION, mc).apply();
                refresh();
            });
            cards.addView(card, cp);
            mVersionCards[i] = card;
            mVersionStatus[i] = st;
        }
        col.addView(cards, lp);

        TextView foot = text("Основано на MojoLauncher (GPL-3.0). Неофициальная модифицированная версия, не связана с авторами MojoLauncher. v"
                + BuildConfig.VERSION_NAME, 10, MUTED, false);
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        fp.topMargin = dp(8);
        col.addView(foot, fp);
        return col;
    }

    private View buildRight() {
        LinearLayout col = new LinearLayout(requireContext());
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackground(box(PANEL, 16, 0, 0));
        col.setPadding(dp(14), dp(12), dp(14), dp(12));

        // DarkCare toggle
        LinearLayout modRow = new LinearLayout(requireContext());
        modRow.setOrientation(LinearLayout.HORIZONTAL);
        modRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout modText = new LinearLayout(requireContext());
        modText.setOrientation(LinearLayout.VERTICAL);
        modText.addView(text("Визуал DarkCare", 16, TEXT, true));
        modText.addView(text("Можно отключить, удалить нельзя", 11, MUTED, false));
        modRow.addView(modText, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        mModSwitch = new Switch(requireContext());
        mModSwitch.setChecked(DarkInstaller.isModEnabled());
        mModSwitch.setOnCheckedChangeListener((b, checked) -> {
            if (mBusy) return;
            DarkInstaller.setModEnabled(checked);
            Toast.makeText(requireContext(), checked ? "DarkCare включён" : "DarkCare отключён", Toast.LENGTH_SHORT).show();
        });
        modRow.addView(mModSwitch);
        col.addView(modRow);

        // packs
        TextView packTitle = text("Сборка оптимизации", 14, TEXT, true);
        LinearLayout.LayoutParams ptp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ptp.topMargin = dp(10);
        col.addView(packTitle, ptp);
        LinearLayout chips = new LinearLayout(requireContext());
        chips.setOrientation(LinearLayout.HORIZONTAL);
        OptPack[] packs = OptPack.values();
        for (int i = 0; i < packs.length; i++) {
            final OptPack p = packs[i];
            TextView chip = text(p.title, 12, TEXT, true);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(8), dp(8), dp(8), dp(8));
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            cp.rightMargin = dp(i == packs.length - 1 ? 0 : 6);
            chip.setOnClickListener(v -> {
                if (mBusy) return;
                mPack = p;
                LauncherPreferences.DEFAULT_PREF.edit().putString(DarkConfig.PREF_PACK, p.name()).apply();
                refresh();
            });
            chips.addView(chip, cp);
            mPackChips[i] = chip;
        }
        col.addView(chips);
        mPackDescription = text("", 11, MUTED, false);
        col.addView(mPackDescription);

        // progress
        mStatus = text("", 11, ACCENT2, false);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sp.topMargin = dp(10);
        col.addView(mStatus, sp);
        mProgress = new ProgressBar(requireContext(), null, android.R.attr.progressBarStyleHorizontal);
        mProgress.setMax(100);
        mProgress.setVisibility(View.GONE);
        col.addView(mProgress, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(6)));

        // play
        mPlay = new Button(requireContext());
        mPlay.setTextColor(Color.WHITE);
        mPlay.setTextSize(18);
        mPlay.setTypeface(Typeface.DEFAULT_BOLD);
        mPlay.setAllCaps(false);
        mPlay.setBackground(box(ACCENT, 14, 0, 0));
        mPlay.setOnClickListener(v -> onPlay());
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        pl.topMargin = dp(10);
        col.addView(mPlay, pl);

        // secondary buttons
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        String[] names = {"Папка", "Управление", "Логи", "Обновления"};
        View.OnClickListener[] actions = {
                v -> openGameDirectory(v.getContext()),
                v -> startActivity(new Intent(requireContext(), CustomControlsActivity.class)),
                v -> shareLog(requireContext()),
                v -> DarkUpdater.checkNow(requireActivity(), true)
        };
        for (int i = 0; i < names.length; i++) {
            Button b = new Button(requireContext());
            b.setText(names[i]);
            b.setTextSize(11);
            b.setAllCaps(false);
            b.setTextColor(TEXT);
            b.setBackground(box(PANEL_HI, 10, 0, 0));
            b.setOnClickListener(actions[i]);
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, dp(38), 1f);
            bp.rightMargin = dp(i == names.length - 1 ? 0 : 6);
            row.addView(b, bp);
        }
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rp.topMargin = dp(8);
        col.addView(row, rp);
        return col;
    }

    private void refresh() {
        for (int i = 0; i < DarkConfig.GAME_VERSIONS.length; i++) {
            String mc = DarkConfig.GAME_VERSIONS[i];
            boolean sel = mc.equals(mSelected);
            mVersionCards[i].setBackground(sel
                    ? box(PANEL_HI, 16, ACCENT, 2)
                    : box(PANEL, 16, Color.parseColor("#262640"), 1));
            mVersionStatus[i].setText(DarkInstaller.isInstalled(mc) ? "Установлено" : "Не установлено");
            mVersionStatus[i].setTextColor(DarkInstaller.isInstalled(mc) ? ACCENT2 : MUTED);
        }
        OptPack[] packs = OptPack.values();
        for (int i = 0; i < packs.length; i++) {
            boolean sel = packs[i] == mPack;
            mPackChips[i].setBackground(sel ? box(ACCENT, 10, 0, 0) : box(PANEL_HI, 10, 0, 0));
            mPackChips[i].setTextColor(sel ? Color.WHITE : MUTED);
        }
        mPackDescription.setText(mPack.description);
        mPlay.setEnabled(!mBusy);
        mPlay.setAlpha(mBusy ? 0.5f : 1f);
        mPlay.setText(DarkInstaller.isReady(mSelected, mPack) ? "Играть " + mSelected : "Установить и играть " + mSelected);
        mModSwitch.setEnabled(!mBusy);
    }

    private void setStatus(String text, int percent) {
        Tools.runOnUiThread(() -> {
            if (mStatus == null) return;
            mStatus.setText(text);
            mProgress.setVisibility(percent >= 0 ? View.VISIBLE : View.GONE);
            mProgress.setProgress(Math.max(percent, 0));
        });
    }

    private void onPlay() {
        if (mBusy) return;
        if (!ProgressLayout.ensureNoOngoingTasks(requireContext())) return;
        if (Accounts.getCurrent() == null) {
            Toast.makeText(requireContext(), R.string.no_saved_accounts, Toast.LENGTH_LONG).show();
            ExtraCore.setValue(ExtraConstants.SELECT_AUTH_METHOD, true);
            return;
        }
        final String mc = mSelected;
        final OptPack pack = mPack;
        mBusy = true;
        refresh();
        MojoApplication.sExecutorService.execute(() -> {
            try {
                Instance instance;
                if (DarkInstaller.isReady(mc, pack)) {
                    DarkInstaller.applyState(mc);
                    instance = DarkInstaller.find(mc);
                } else {
                    instance = DarkInstaller.install(mc, pack, this::setStatus);
                }
                if (instance == null) throw new IOException("Не удалось создать профиль " + mc);
                Instances.setSelectedInstance(instance);
                Tools.runOnUiThread(() -> {
                    mBusy = false;
                    setStatus("", -1);
                    if (isAdded()) refresh();
                    ExtraCore.setValue(ExtraConstants.LAUNCH_GAME, true);
                });
            } catch (IOException e) {
                Tools.runOnUiThread(() -> {
                    mBusy = false;
                    setStatus("Ошибка: " + e.getMessage(), -1);
                    if (isAdded()) refresh();
                });
            }
        });
    }

    private void openGameDirectory(Context context) {
        Instance instance = DarkInstaller.find(mSelected);
        if (instance == null) {
            Toast.makeText(context, "Сначала установите версию", Toast.LENGTH_LONG).show();
            return;
        }
        File gameDirectory = instance.getGameDirectory();
        if (FileUtils.ensureDirectorySilently(gameDirectory)) {
            openPath(context, gameDirectory, false);
        } else {
            Toast.makeText(context, R.string.gamedir_open_failed, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        ExtraCore.setValue(ExtraConstants.REFRESH_ACCOUNT_SPINNER, true);
        if (mPlay != null) refresh();
        DarkUpdater.checkOnStart(requireActivity());
    }
}
