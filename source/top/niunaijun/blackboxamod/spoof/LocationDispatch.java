package top.niunaijun.blackboxamod.spoof;

import android.location.Location;
import android.util.Log;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;

/**
 * Dispatches a location update to a remote ILocationListener without relying on the
 * black-reflection generated context. Some ROMs change the listener method signature
 * (Location / List&lt;Location&gt; / LocationResult), so resolve it at runtime.
 */
public final class LocationDispatch {

    private static final String TAG = "BBLocDispatch";

    private LocationDispatch() {
    }

    public static void dispatch(Object listener, Location location) {
        if (listener == null || location == null) {
            return;
        }
        Method method = null;
        try {
            for (Method m : listener.getClass().getMethods()) {
                if (!"onLocationChanged".equals(m.getName())) {
                    continue;
                }
                Class<?>[] p = m.getParameterTypes();
                if (p.length == 1 || p.length == 2) {
                    method = m;
                    break;
                }
            }
        } catch (Throwable t) {
            Log.w(TAG, "lookup failed: " + t);
            return;
        }
        if (method == null) {
            Log.w(TAG, "no onLocationChanged on " + listener.getClass().getName());
            return;
        }
        Class<?>[] params = method.getParameterTypes();
        try {
            Object arg;
            Class<?> p0 = params[0];
            if (p0.isAssignableFrom(Location.class)) {
                arg = location;
            } else if (List.class.isAssignableFrom(p0)) {
                arg = Collections.singletonList(location);
            } else if ("android.location.LocationResult".equals(p0.getName())) {
                Method create = p0.getMethod("create", List.class);
                arg = create.invoke(null, Collections.singletonList(location));
            } else {
                Log.w(TAG, "unsupported param " + p0.getName());
                return;
            }
            if (params.length == 2) {
                method.invoke(listener, arg, null);
            } else {
                method.invoke(listener, arg);
            }
        } catch (Throwable t) {
            Log.w(TAG, "dispatch failed: " + t);
        }
    }
}
