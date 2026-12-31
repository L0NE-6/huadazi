package de.robv.android.xposed;

import java.lang.reflect.Member;

/** 编译期占位：运行期由 LSPosed 提供真实实现。 */
public final class XposedBridge {
    private XposedBridge() {}

    public static void log(String text) {}

    public static void log(Throwable t) {}

    public static void hookAllMethods(Class<?> hookClass, String methodName, XC_MethodHook callback) {}

    public static void hookAllConstructors(Class<?> hookClass, XC_MethodHook callback) {}

    public static XC_MethodHook.Unhook hookMethod(Member hookMethod, XC_MethodHook callback) {
        return null;
    }
}
