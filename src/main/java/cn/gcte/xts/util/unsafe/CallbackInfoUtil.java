package cn.gcte.xts.util.unsafe;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;

/**
 * @author XiaotianMCX
 * <p>
 * notice: this class is not part of the public API, and may be removed or changed without notice.
 * And it's dirty!!!
 * */

public final class CallbackInfoUtil {

    private static final Logger LOGGER = LoggerFactory.getLogger("XTS/CallbackInfoUtil");

    private static final Field CANCELLED_FIELD;
    private static final boolean AVAILABLE;

    static {
        Field f;
        boolean ok;
        try {
            f = CallbackInfo.class.getDeclaredField("cancelled");
            f.setAccessible(true);
            ok = true;
        } catch (Throwable t) {
            f = null;
            ok = false;
            LOGGER.debug("[XTS] Cannot access CallbackInfo#cancelled, uncancel will be a no-op", t);
        }
        CANCELLED_FIELD = f;
        AVAILABLE = ok;
    }

    private CallbackInfoUtil() {}

    public static void uncancel(CallbackInfo ci) {
        if (!AVAILABLE || ci == null) return;
        try {
            CANCELLED_FIELD.setBoolean(ci, false);
        } catch (Throwable t) {
            LOGGER.debug("[XTS] Failed to uncancel CallbackInfo", t);
        }
    }

    public static void forceCancel(CallbackInfo ci) {
        if (!AVAILABLE || ci == null) return;
        try {
            CANCELLED_FIELD.setBoolean(ci, true);
        } catch (Throwable t) {
            LOGGER.debug("[XTS] Failed to force-cancel CallbackInfo", t);
        }
    }

    public static boolean available() {
        return AVAILABLE;
    }
}