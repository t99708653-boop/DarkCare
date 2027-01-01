package git.artdeell.mojo.dark;

import android.app.Activity;
import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.FileProvider;

import org.json.JSONException;
import org.json.JSONObject;

import git.artdeell.mojo.BuildConfig;
import git.artdeell.mojo.MojoApplication;
import git.artdeell.mojo.Tools;
import git.artdeell.mojo.prefs.LauncherPreferences;
import git.artdeell.mojo.utils.DownloadUtils;

import java.io.File;
import java.io.IOException;

/**
 * Checks the GitHub release "darkclient" for new launcher and DarkCare builds and asks the user to update.
 */
public final class DarkUpdater {
    private static final String TAG = "DarkUpdater";
    private static boolean sChecked;

    private DarkUpdater() {}

    /** Runs once per process start. */
    public static void checkOnStart(Activity activity) {
        if (sChecked) return;
        sChecked = true;
        checkNow(activity, false);
    }

    /**
     * @param manual true when started by the user: also reports "you are up to date" and ignores "skip" choices.
     */
    public static void checkNow(Activity activity, boolean manual) {
        MojoApplication.sExecutorService.execute(() -> {
            boolean anything = false;
            try {
                JSONObject l = new JSONObject(DownloadUtils.downloadString(DarkConfig.LAUNCHER_INFO_URL));
                int code = l.getInt("versionCode");
                String name = l.optString("versionName", String.valueOf(code));
                String apk = l.optString("apk", "DarkClient.apk");
                int skipped = LauncherPreferences.DEFAULT_PREF.getInt(DarkConfig.PREF_SKIPPED_LAUNCHER, 0);
                if (code > BuildConfig.VERSION_CODE && (manual || code != skipped)) {
                    anything = true;
                    Tools.runOnUiThread(() -> askLauncher(activity, code, name, apk));
                }
            } catch (IOException | JSONException e) {
                Log.w(TAG, "Launcher check failed", e);
            }
            try {
                DarkInstaller.ModInfo info = DarkInstaller.ModInfo.fetch();
                String skipped = LauncherPreferences.DEFAULT_PREF.getString(DarkConfig.PREF_SKIPPED_MOD, "");
                boolean outdated = false;
                for (String mc : DarkConfig.GAME_VERSIONS) {
                    if (!DarkInstaller.isInstalled(mc)) continue;
                    String have = DarkInstaller.installedModVersion(mc);
                    if (have == null || !have.equals(info.version)) outdated = true;
                }
                if (outdated && (manual || !info.version.equals(skipped))) {
                    anything = true;
                    Tools.runOnUiThread(() -> askMod(activity, info.version));
                }
            } catch (IOException e) {
                Log.w(TAG, "Mod check failed", e);
            }
            if (manual && !anything) {
                Tools.runOnUiThread(() -> Toast.makeText(activity, "У вас последняя версия", Toast.LENGTH_SHORT).show());
            }
        });
    }

    private static void askLauncher(Activity activity, int code, String name, String apk) {
        if (activity.isFinishing()) return;
        new AlertDialog.Builder(activity)
                .setTitle("Обновление DarkClient")
                .setMessage("Вышла новая версия лаунчера: " + name + ". Скачать и установить сейчас?")
                .setPositiveButton("Обновить", (d, w) -> downloadAndInstall(activity, apk))
                .setNeutralButton("Пропустить эту версию", (d, w) ->
                        LauncherPreferences.DEFAULT_PREF.edit().putInt(DarkConfig.PREF_SKIPPED_LAUNCHER, code).apply())
                .setNegativeButton("Позже", null)
                .show();
    }

    private static void askMod(Activity activity, String version) {
        if (activity.isFinishing()) return;
        new AlertDialog.Builder(activity)
                .setTitle("Обновление DarkCare")
                .setMessage("Вышла новая версия визуального мода DarkCare " + version + ". Обновить во всех установленных версиях?")
                .setPositiveButton("Обновить", (d, w) -> updateMods(activity))
                .setNeutralButton("Пропустить", (d, w) ->
                        LauncherPreferences.DEFAULT_PREF.edit().putString(DarkConfig.PREF_SKIPPED_MOD, version).apply())
                .setNegativeButton("Позже", null)
                .show();
    }

    private static void updateMods(Activity activity) {
        ProgressDialog dialog = new ProgressDialog(activity);
        dialog.setMessage("Обновление DarkCare...");
        dialog.setCancelable(false);
        dialog.show();
        MojoApplication.sExecutorService.execute(() -> {
            String error = null;
            for (String mc : DarkConfig.GAME_VERSIONS) {
                if (!DarkInstaller.isInstalled(mc)) continue;
                try {
                    DarkInstaller.install(mc, OptPack.fromName(
                            LauncherPreferences.DEFAULT_PREF.getString(DarkConfig.PREF_PACK, OptPack.LIGHT.name())),
                            (t, p) -> {});
                } catch (IOException e) {
                    Log.e(TAG, "Mod update failed", e);
                    error = e.getMessage();
                }
            }
            final String err = error;
            Tools.runOnUiThread(() -> {
                dialog.dismiss();
                Toast.makeText(activity, err == null ? "DarkCare обновлён" : "Ошибка: " + err, Toast.LENGTH_LONG).show();
            });
        });
    }

    private static void downloadAndInstall(Activity activity, String apkName) {
        ProgressDialog dialog = new ProgressDialog(activity);
        dialog.setMessage("Скачивание обновления...");
        dialog.setCancelable(false);
        dialog.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
        dialog.setMax(100);
        dialog.show();
        MojoApplication.sExecutorService.execute(() -> {
            File out = new File(activity.getCacheDir(), "updates/DarkClient.apk");
            try {
                DownloadUtils.downloadFileMonitored(DarkConfig.RELEASE_BASE + apkName, out, null,
                        (done, total) -> {
                            if (total > 0) dialog.setProgress((int) (100L * done / total));
                        });
                Tools.runOnUiThread(() -> {
                    dialog.dismiss();
                    installApk(activity, out);
                });
            } catch (IOException e) {
                Log.e(TAG, "APK download failed", e);
                Tools.runOnUiThread(() -> {
                    dialog.dismiss();
                    Toast.makeText(activity, "Не удалось скачать: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    Tools.openURL(activity, DarkConfig.RELEASES_PAGE);
                });
            }
        });
    }

    private static void installApk(Activity activity, File apk) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    && !activity.getPackageManager().canRequestPackageInstalls()) {
                Toast.makeText(activity, "Разрешите установку из этого источника и нажмите «Обновить» ещё раз", Toast.LENGTH_LONG).show();
                activity.startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + activity.getPackageName())));
                return;
            }
            Uri uri = FileProvider.getUriForFile(activity, activity.getPackageName() + ".updates", apk);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(intent);
        } catch (Exception e) {
            Log.e(TAG, "Install intent failed", e);
            Tools.openURL(activity, DarkConfig.RELEASES_PAGE);
        }
    }
}
