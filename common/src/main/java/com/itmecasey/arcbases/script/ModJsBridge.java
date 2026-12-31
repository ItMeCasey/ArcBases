package com.itmecasey.arcbases.script;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Optional pure-reflection ModJS bridge registering the {@code ArcBases} global on STARTUP and SERVER scopes.
 */
public final class ModJsBridge {
    private static final Logger LOG = LoggerFactory.getLogger("arcbases");
    private static boolean installed;

    private ModJsBridge() {
    }

    public static boolean install() {
        return install(ModJsBridge.class.getClassLoader());
    }

    public static boolean install(ClassLoader cl) {
        if (installed && cl == ModJsBridge.class.getClassLoader()) {
            return true;
        }
        try {
            Class<?> providerCls = Class.forName("com.itmecasey.modjs.script.BindingProvider", false, cl);
            Class<?> extraCls = Class.forName("com.itmecasey.modjs.script.ExtraBindings", false, cl);
            Class<?> cxCls = Class.forName("org.mozilla.javascript.Context", false, cl);
            Class<?> scriptableCls = Class.forName("org.mozilla.javascript.Scriptable", false, cl);
            Class<?> scriptableObjCls = Class.forName("org.mozilla.javascript.ScriptableObject", false, cl);

            Method javaToJs = cxCls.getMethod("javaToJS", Object.class, scriptableCls);
            Method putProp = scriptableObjCls.getMethod("putProperty", scriptableCls, String.class, Object.class);
            Method register = extraCls.getMethod("register", providerCls);

            Object proxy = Proxy.newProxyInstance(cl, new Class<?>[]{providerCls}, (p, method, args) -> {
                String name = method.getName();
                if ("toString".equals(name)) {
                    return "ArcBasesModJsProvider";
                }
                if ("hashCode".equals(name)) {
                    return System.identityHashCode(p);
                }
                if ("equals".equals(name)) {
                    return p == (args != null && args.length > 0 ? args[0] : null);
                }
                if ("install".equals(name) && args != null && args.length >= 3) {
                    String typeName = String.valueOf(args[0]);
                    if ("CLIENT".equals(typeName)) {
                        return null;
                    }
                    ArcBasesScriptApi.clearListeners(typeName);
                    Object scope = args[2];
                    Object wrapped = javaToJs.invoke(null, new ArcBasesScriptApi(typeName), scope);
                    putProp.invoke(null, scope, "ArcBases", wrapped);
                }
                return null;
            });

            register.invoke(null, proxy);
            if (cl == ModJsBridge.class.getClassLoader()) {
                installed = true;
            }
            LOG.info("[Arc Bases] ModJS detected — global 'ArcBases' registered.");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LOG.warn("[Arc Bases] Could not install ModJS binding: {}", e.toString());
            return false;
        }
    }
}
