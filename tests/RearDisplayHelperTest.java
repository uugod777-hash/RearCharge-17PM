package com.tgwgroup.MiRearScreenSwitcher;

/**
 * Regression coverage for the 17 Pro Max rear-display parser.
 *
 * <p>Live `dumpsys display` output is filtered before it reaches the app because the full dump
 * exceeds the TaskService output cap. These tests pin the two failure modes that mattered on
 * the device: the filter must be case-insensitive, and a missing cutout row must not replace
 * the 296 px model fallback with an empty rectangle.</p>
 */
public final class RearDisplayHelperTest {
    private static final String MAIN_VIEWPORT =
            "DisplayViewport{type=INTERNAL, displayId=0, uniqueId='local:main', "
                    + "densityDpi=480, deviceWidth=1200, deviceHeight=2608}";
    private static final String REAR_VIEWPORT =
            "DisplayViewport{type=INTERNAL, displayId=1, uniqueId='local:rear', "
                    + "densityDpi=450, deviceWidth=976, deviceHeight=596}";
    private static final String MAIN_DEVICE =
            "DisplayDeviceInfo{\"main\": uniqueId=\"local:main\", 1200 x 2608, density 480, "
                    + "cutout DisplayCutout{insets=Rect(0, 144 - 0, 0)}}";
    private static final String REAR_DEVICE_BASE =
            "DisplayDeviceInfo{\"rear\": uniqueId=\"local:rear\", 976 x 596, density 450, ";
    private static final String REAR_DEVICE_WITH_CUTOUT = REAR_DEVICE_BASE
            + "cutout DisplayCutout{insets=Rect(296, 0 - 0, 0) waterfall=Insets{left=0, top=0, right=0, bottom=0}}}";
    private static final String REAR_DEVICE_WITHOUT_CUTOUT = REAR_DEVICE_BASE
            + "state ON, committedState ON}";

    private static final class FakeTaskService implements ITaskService {
        private final String output;
        String command;

        FakeTaskService(String output) {
            this.output = output;
        }

        @Override
        public String executeShellCommandWithResult(String cmd) {
            command = cmd;
            return output;
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void checkFallbackGeometry(RearDisplayHelper.RearDisplayInfo info, String label) {
        check(info.width == 976, label + ": width fallback");
        check(info.height == 596, label + ": height fallback");
        check(info.densityDpi == 450, label + ": dpi fallback");
        check(info.cutout != null, label + ": cutout object");
        check(info.cutout.left == 296, label + ": 296 px left cutout must survive");
        check(info.cutout.top == 0 && info.cutout.right == 0 && info.cutout.bottom == 0,
                label + ": cutout insets shape");
    }

    public static void main(String[] args) {
        String liveShape = "mViewports=[" + MAIN_VIEWPORT + ", " + REAR_VIEWPORT + "]\n"
                + MAIN_DEVICE + "\n" + REAR_DEVICE_WITH_CUTOUT + "\n";
        FakeTaskService service = new FakeTaskService(liveShape);
        RearDisplayHelper.RearDisplayInfo info = RearDisplayHelper.getRearDisplayInfo(service);
        check(service.command != null, "query was not executed");
        check(service.command.contains("grep -iE"), "filter must be case-insensitive");
        check(service.command.contains("cutout"), "filter must retain cutout rows");
        check(info.verified, "viewport must mark the rear display verified");
        check(info.width == 976 && info.height == 596, "live rear resolution");
        check(info.densityDpi == 450, "live rear dpi");
        check(info.cutout != null && info.cutout.left == 296, "live rear cutout");
        check(info.cutout.top == 0 && info.cutout.right == 0 && info.cutout.bottom == 0,
                "live cutout insets shape");

        String noCutoutRow = "mViewports=[" + MAIN_VIEWPORT + ", " + REAR_VIEWPORT + "]\n"
                + MAIN_DEVICE + "\n" + REAR_DEVICE_WITHOUT_CUTOUT + "\n";
        info = RearDisplayHelper.getRearDisplayInfo(new FakeTaskService(noCutoutRow));
        checkFallbackGeometry(info, "missing cutout row");
        check(info.verified, "missing cutout row must not invalidate the viewport");

        String missingRearBlock = "mViewports=[" + MAIN_VIEWPORT + ", " + REAR_VIEWPORT + "]\n"
                + MAIN_DEVICE + "\n";
        info = RearDisplayHelper.getRearDisplayInfo(new FakeTaskService(missingRearBlock));
        checkFallbackGeometry(info, "missing rear DisplayDeviceInfo block");
        check(info.verified, "viewports alone must still verify the rear display");

        System.out.println("RearDisplayHelperTest: PASS");
    }
}
