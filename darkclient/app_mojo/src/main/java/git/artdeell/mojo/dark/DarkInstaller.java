package git.artdeell.mojo.dark;

import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import git.artdeell.mojo.Tools;
import git.artdeell.mojo.instances.Instance;
import git.artdeell.mojo.instances.Instances;
import git.artdeell.mojo.modding.fabric.FabriclikeUtils;
import git.artdeell.mojo.prefs.LauncherPreferences;
import git.artdeell.mojo.utils.DownloadUtils;

import java.io.File;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.Iterator;
import java.util.List;

/**
 * Installs and maintains the DarkClient instances: Fabric + Fabric API + DarkCare + optional optimisation pack.
 * DarkCare can be switched off (file renamed to *.disabled) but the launcher never removes it and restores it if it is missing.
 */
public final class DarkInstaller {
    private static final String TAG = "DarkInstaller";

    public interface Progress {
        void onStatus(String text, int percent);
    }

    private DarkInstaller() {}

    public static String instanceName(String mc) {
        return "DarkClient " + mc;
    }

    public static Instance find(String mc) {
        try {
            List<Instance> all = Instances.loadAllInstances();
            for (Instance i : all) {
                if (instanceName(mc).equals(i.name)) return i;
            }
        } catch (IOException e) {
            Log.e(TAG, "Failed to list instances", e);
        }
        return null;
    }

    public static boolean isInstalled(String mc) {
        Instance i = find(mc);
        if (i == null || !Tools.isValidString(i.versionId)) return false;
        File mods = new File(i.getRoot(), "mods");
        return new File(mods, DarkConfig.DARKCARE_JAR).isFile()
                || new File(mods, DarkConfig.DARKCARE_JAR + DarkConfig.DISABLED_SUFFIX).isFile();
    }

    /** True when the instance is fully installed for this pack and can be launched without network access. */
    public static boolean isReady(String mc, OptPack pack) {
        if (!isInstalled(mc)) return false;
        Instance i = find(mc);
        JSONObject m = readManaged(new File(i.getRoot(), "mods"));
        return pack.name().equals(m.optString("pack", ""));
    }

    /** Makes sure the DarkCare state (on/off) matches the setting. Does not touch the network. */
    public static void applyState(String mc) {
        Instance i = find(mc);
        if (i != null) applyModState(new File(i.getRoot(), "mods"));
    }

    public static boolean isModEnabled() {
        return LauncherPreferences.DEFAULT_PREF.getBoolean(DarkConfig.PREF_MOD_ENABLED, true);
    }

    /** Enable or disable DarkCare in every DarkClient instance. The file is never deleted. */
    public static void setModEnabled(boolean enabled) {
        LauncherPreferences.DEFAULT_PREF.edit().putBoolean(DarkConfig.PREF_MOD_ENABLED, enabled).apply();
        for (String mc : DarkConfig.GAME_VERSIONS) {
            Instance i = find(mc);
            if (i != null) applyModState(new File(i.getRoot(), "mods"));
        }
    }

    private static void applyModState(File mods) {
        File on = new File(mods, DarkConfig.DARKCARE_JAR);
        File off = new File(mods, DarkConfig.DARKCARE_JAR + DarkConfig.DISABLED_SUFFIX);
        if (isModEnabled()) {
            if (off.isFile()) {
                if (on.isFile() && !on.delete()) return;
                if (!off.renameTo(on)) Log.w(TAG, "Failed to enable DarkCare");
            }
        } else if (on.isFile()) {
            if (off.isFile() && !off.delete()) return;
            if (!on.renameTo(off)) Log.w(TAG, "Failed to disable DarkCare");
        }
    }

    /**
     * Full install or repair of one game version. Safe to call every time before launch.
     */
    public static Instance install(String mc, OptPack pack, Progress progress) throws IOException {
        progress.onStatus("Fabric для " + mc, 3);
        String loader = latestStableLoader(mc);
        String versionId = FabriclikeUtils.FABRIC_UTILS.install(mc, loader);
        if (versionId == null) throw new IOException("Не удалось получить профиль Fabric для " + mc);

        Instance instance = find(mc);
        if (instance == null) {
            final String vid = versionId;
            instance = Instances.createInstance(i -> {
                i.name = instanceName(mc);
                i.icon = "fabric";
                i.versionId = vid;
                i.sharedData = false;
            }, "darkclient-" + mc);
        } else if (!versionId.equals(instance.versionId)) {
            instance.versionId = versionId;
            instance.write();
        }

        File mods = new File(instance.getRoot(), "mods");
        if (!mods.isDirectory() && !mods.mkdirs()) throw new IOException("Не удалось создать папку mods");
        syncMods(mods, mc, pack, progress);
        progress.onStatus("Готово", 100);
        return instance;
    }

    private static String latestStableLoader(String mc) throws IOException {
        try {
            String json = DownloadUtils.downloadString("https://meta.fabricmc.net/v2/versions/loader/" + URLEncoder.encode(mc, "UTF-8"));
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject loader = arr.getJSONObject(i).getJSONObject("loader");
                if (loader.optBoolean("stable", true)) return loader.getString("version");
            }
            if (arr.length() > 0) return arr.getJSONObject(0).getJSONObject("loader").getString("version");
        } catch (JSONException e) {
            throw new IOException("Неверный ответ Fabric Meta", e);
        }
        throw new IOException("Для " + mc + " нет версии Fabric Loader");
    }

    private static JSONObject readManaged(File mods) {
        File f = new File(mods, DarkConfig.MANAGED_FILE);
        try {
            if (f.isFile()) return new JSONObject(Tools.read(f.getAbsolutePath()));
        } catch (Exception e) {
            Log.w(TAG, "Bad managed file, ignoring", e);
        }
        return new JSONObject();
    }

    private static void writeManaged(File mods, JSONObject o) throws IOException {
        Tools.write(new File(mods, DarkConfig.MANAGED_FILE).getAbsolutePath(), o.toString());
    }

    private static void syncMods(File mods, String mc, OptPack pack, Progress progress) throws IOException {
        JSONObject managed = readManaged(mods);
        JSONObject slugToFile = managed.optJSONObject("mods");
        if (slugToFile == null) slugToFile = new JSONObject();

        java.util.LinkedHashSet<String> wanted = new java.util.LinkedHashSet<>();
        wanted.add("fabric-api");
        for (String s : pack.slugs) wanted.add(s);

        try {
            Iterator<String> keys = slugToFile.keys();
            java.util.ArrayList<String> remove = new java.util.ArrayList<>();
            while (keys.hasNext()) {
                String slug = keys.next();
                if (!wanted.contains(slug)) remove.add(slug);
            }
            for (String slug : remove) {
                File old = new File(mods, slugToFile.getString(slug));
                if (old.isFile() && !old.delete()) Log.w(TAG, "Cannot remove " + old);
                slugToFile.remove(slug);
            }

            int total = wanted.size() + 1;
            int done = 0;
            for (String slug : wanted) {
                progress.onStatus("Загрузка: " + slug, 10 + 85 * done / total);
                done++;
                String existing = slugToFile.optString(slug, null);
                if (existing != null && new File(mods, existing).isFile()) continue;
                try {
                    String[] res = resolveModrinth(slug, mc);
                    if (res == null) {
                        Log.w(TAG, "No " + slug + " build for " + mc);
                        continue;
                    }
                    File target = new File(mods, res[1]);
                    DownloadUtils.downloadFile(res[0], target);
                    slugToFile.put(slug, res[1]);
                } catch (IOException e) {
                    if ("fabric-api".equals(slug)) throw e;
                    Log.w(TAG, "Failed to install " + slug, e);
                }
            }
            progress.onStatus("DarkCare", 10 + 85 * done / total);
            ensureDarkCare(mods, mc, managed);
            managed.put("mods", slugToFile);
            managed.put("pack", pack.name());
            writeManaged(mods, managed);
        } catch (JSONException e) {
            throw new IOException(e);
        }
        applyModState(mods);
    }

    /** Returns {url, filename} or null. */
    private static String[] resolveModrinth(String slug, String mc) throws IOException {
        try {
            String url = "https://api.modrinth.com/v2/project/" + slug + "/version?game_versions="
                    + URLEncoder.encode("[\"" + mc + "\"]", "UTF-8") + "&loaders="
                    + URLEncoder.encode("[\"fabric\"]", "UTF-8");
            JSONArray versions = new JSONArray(DownloadUtils.downloadString(url));
            JSONObject pick = null;
            for (int i = 0; i < versions.length(); i++) {
                JSONObject v = versions.getJSONObject(i);
                if ("release".equals(v.optString("version_type"))) { pick = v; break; }
                if (pick == null) pick = v;
            }
            if (pick == null) return null;
            JSONArray files = pick.getJSONArray("files");
            JSONObject file = files.getJSONObject(0);
            for (int i = 0; i < files.length(); i++) {
                if (files.getJSONObject(i).optBoolean("primary")) { file = files.getJSONObject(i); break; }
            }
            return new String[]{file.getString("url"), file.getString("filename")};
        } catch (JSONException e) {
            throw new IOException("Неверный ответ Modrinth для " + slug, e);
        }
    }

    private static void ensureDarkCare(File mods, String mc, JSONObject managed) throws IOException, JSONException {
        File on = new File(mods, DarkConfig.DARKCARE_JAR);
        File off = new File(mods, DarkConfig.DARKCARE_JAR + DarkConfig.DISABLED_SUFFIX);
        boolean present = on.isFile() || off.isFile();
        String installed = managed.optString("darkcare", "");

        ModInfo info = null;
        try {
            info = ModInfo.fetch();
        } catch (IOException e) {
            Log.w(TAG, "mod.json unavailable", e);
        }
        String fileName = info != null ? info.fileFor(mc) : null;
        boolean outdated = info != null && fileName != null && !info.version.equals(installed);
        if (present && !outdated) return;
        if (fileName == null) {
            if (!present) throw new IOException("Для " + mc + " ещё нет сборки DarkCare на GitHub");
            return;
        }

        File tmp = new File(mods, "darkcare.jar.part");
        DownloadUtils.downloadFile(DarkConfig.RELEASE_BASE + fileName, tmp);
        removeForeignDarkCare(mods);
        File target = isModEnabled() ? on : off;
        File other = isModEnabled() ? off : on;
        if (other.isFile() && !other.delete()) Log.w(TAG, "Cannot remove " + other);
        if (target.isFile() && !target.delete()) throw new IOException("Не удалось заменить DarkCare");
        if (!tmp.renameTo(target)) throw new IOException("Не удалось сохранить DarkCare");
        managed.put("darkcare", info.version);
    }

    /** Removes DarkCare jars that were put into mods manually so that only one copy is loaded. */
    private static void removeForeignDarkCare(File mods) {
        File[] files = mods.listFiles();
        if (files == null) return;
        for (File f : files) {
            String n = f.getName().toLowerCase();
            if (n.startsWith("darkcare") && n.endsWith(".jar") && !n.equals(DarkConfig.DARKCARE_JAR)) {
                if (!f.delete()) Log.w(TAG, "Cannot remove " + f);
            }
        }
    }

    /** Parsed mod.json published next to the jars. */
    public static final class ModInfo {
        public final String version;
        private final JSONObject files;

        private ModInfo(String version, JSONObject files) {
            this.version = version;
            this.files = files;
        }

        public static ModInfo fetch() throws IOException {
            try {
                JSONObject o = new JSONObject(DownloadUtils.downloadString(DarkConfig.MOD_INFO_URL));
                return new ModInfo(o.getString("version"), o.getJSONObject("files"));
            } catch (JSONException e) {
                throw new IOException("Неверный mod.json", e);
            }
        }

        public String fileFor(String mc) {
            return files.optString(mc, null);
        }
    }

    public static String installedModVersion(String mc) {
        Instance i = find(mc);
        if (i == null) return null;
        return readManaged(new File(i.getRoot(), "mods")).optString("darkcare", null);
    }
}
