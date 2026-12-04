package fr.skynex.magiccarpet.api;

public final class MagicCarpetProvider {

    private static MagicCarpetAPI instance;

    private MagicCarpetProvider() {}

    public static MagicCarpetAPI get() {
        return instance;
    }

    public static boolean isReady() {
        return instance != null;
    }

    public static void setInstance(MagicCarpetAPI api) {
        instance = api;
    }
}
