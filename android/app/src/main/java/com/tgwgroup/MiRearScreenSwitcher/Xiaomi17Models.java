package com.tgwgroup.MiRearScreenSwitcher;

/**
 * Model-specific rear display assumptions for the Xiaomi 17 family.
 *
 * <p>The 17 Pro Max has a 976x596 rear panel with a 296 px left camera cutout. The 17 Pro
 * has a 904x572 panel. Both are normally detected live from DisplayManager/dumpsys; the
 * values here are only used when that query is unavailable.</p>
 */
final class Xiaomi17Models {
    private Xiaomi17Models() {}

    static boolean isPro(String model) {
        if (model == null) return false;
        return "25098PN5AC".equalsIgnoreCase(model)
                || model.toUpperCase(java.util.Locale.ROOT).startsWith("25098PN")
                || "Xiaomi 17 Pro".equalsIgnoreCase(model);
    }

    static boolean isProMax(String model) {
        if (model == null) return false;
        return model.toUpperCase(java.util.Locale.ROOT).startsWith("2509FPN")
                || "Xiaomi 17 Pro Max".equalsIgnoreCase(model);
    }

    static boolean isSupported(String model) {
        return isPro(model) || isProMax(model);
    }

    /**
     * Only the 17 Pro lens layout has pixel calibration. The 17 Pro Max camera column is a
     * different physical layout, so its decorative rings stay off until it is calibrated.
     */
    static boolean supportsCameraRings(String model) {
        return isPro(model);
    }

    static int fallbackWidth(String model) {
        return isProMax(model) ? 976 : 904;
    }

    static int fallbackHeight(String model) {
        return isProMax(model) ? 596 : 572;
    }

    static int fallbackCutoutLeft(String model) {
        return isSupported(model) ? 296 : 0;
    }
}
