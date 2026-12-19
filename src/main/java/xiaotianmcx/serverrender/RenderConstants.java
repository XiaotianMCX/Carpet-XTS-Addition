package xiaotianmcx.serverrender;

public final class RenderConstants {
    private RenderConstants() {}

    public static final boolean FORCE_LOAD = Boolean.parseBoolean(System.getProperty("serverrender.forceLoad", "true"));
}
