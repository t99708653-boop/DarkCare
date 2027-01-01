package git.artdeell.mojo.dark;

/**
 * Ready-made optimisation builds. Every entry is a list of Modrinth project slugs that
 * are resolved for the selected game version at install time.
 */
public enum OptPack {
    NONE("Без сборки", "Только Fabric и DarkCare", new String[0]),
    LIGHT("Лёгкая", "Lithium, FerriteCore, ModernFix, EntityCulling. Работает на любом рендере",
            new String[]{"lithium", "ferrite-core", "modernfix", "entityculling"}),
    MAX("Максимум FPS", "Лёгкая + Sodium и ImmediatelyFast. Нужен рендер LTW (OpenGL 3.2+)",
            new String[]{"lithium", "ferrite-core", "modernfix", "entityculling", "sodium", "immediatelyfast"});

    public final String title;
    public final String description;
    public final String[] slugs;

    OptPack(String title, String description, String[] slugs) {
        this.title = title;
        this.description = description;
        this.slugs = slugs;
    }

    public static OptPack fromName(String name) {
        for (OptPack p : values()) if (p.name().equals(name)) return p;
        return LIGHT;
    }
}
