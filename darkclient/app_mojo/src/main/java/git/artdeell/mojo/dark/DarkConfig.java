package git.artdeell.mojo.dark;

/**
 * Central constants of the DarkClient layer built on top of MojoLauncher.
 */
public final class DarkConfig {
    private DarkConfig() {}

    public static final String GITHUB_REPO = "t99708653-boop/DarkCare";
    public static final String RELEASE_BASE = "https://github.com/" + GITHUB_REPO + "/releases/download/darkclient/";
    public static final String LAUNCHER_INFO_URL = RELEASE_BASE + "launcher.json";
    public static final String MOD_INFO_URL = RELEASE_BASE + "mod.json";
    public static final String RELEASES_PAGE = "https://github.com/" + GITHUB_REPO + "/releases/tag/darkclient";

    /** The only game versions the launcher is allowed to install. */
    public static final String[] GAME_VERSIONS = {"1.21.11", "1.21.8"};

    public static final String DARKCARE_JAR = "darkcare.jar";
    public static final String DISABLED_SUFFIX = ".disabled";
    public static final String MANAGED_FILE = ".darkclient-managed.json";

    public static final String PREF_VERSION = "dc_version";
    public static final String PREF_PACK = "dc_pack";
    public static final String PREF_MOD_ENABLED = "dc_mod_enabled";
    public static final String PREF_SKIPPED_LAUNCHER = "dc_skip_launcher";
    public static final String PREF_SKIPPED_MOD = "dc_skip_mod";
}
