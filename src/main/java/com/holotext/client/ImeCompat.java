package com.holotext.client;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Optional bridge to ContingameIME. That mod only hooks vanilla EditBox, so a
 * MultiLineEditBox never receives its in-game IME. Reflection is used so the
 * editor still works when ContingameIME is not installed.
 */
public final class ImeCompat {
    private static final Logger LOGGER = LoggerFactory.getLogger("HoloText");
    private static boolean initialised;
    private static boolean available;
    private static Object openListener;
    private static Object caretListener;
    private static Object closeListener;
    private static Method openMethod;
    private static Method caretMethod;
    private static Method closeMethod;
    private static Constructor<?> pairConstructor;

    private ImeCompat() {
    }

    private static synchronized void init() {
        if (initialised) {
            return;
        }
        initialised = true;
        try {
            Class<?> hooksClass = Class.forName("city.windmill.ingameime.client.event.ClientScreenEventHooks");
            Object hooks = hooksClass.getField("INSTANCE").get(null);
            Object openEvent = hooksClass.getMethod("getEDIT_OPEN").invoke(hooks);
            Object caretEvent = hooksClass.getMethod("getEDIT_CARET").invoke(hooks);
            Object closeEvent = hooksClass.getMethod("getEDIT_CLOSE").invoke(hooks);
            Class<?> eventClass = Class.forName("dev.architectury.event.Event");
            Method invoker = eventClass.getMethod("invoker");
            openListener = invoker.invoke(openEvent);
            caretListener = invoker.invoke(caretEvent);
            closeListener = invoker.invoke(closeEvent);

            Class<?> pairClass = Class.forName("kotlin.Pair");
            pairConstructor = pairClass.getConstructor(Object.class, Object.class);
            openMethod = Class.forName("city.windmill.ingameime.client.event.ClientScreenEventHooks$EditOpen")
                    .getMethod("onEditOpen", Object.class, pairClass);
            caretMethod = Class.forName("city.windmill.ingameime.client.event.ClientScreenEventHooks$EditCaret")
                    .getMethod("onEditCaret", Object.class, pairClass);
            closeMethod = Class.forName("city.windmill.ingameime.client.event.ClientScreenEventHooks$EditClose")
                    .getMethod("onEditClose", Object.class);
            available = true;
            LOGGER.info("ContingameIME bridge enabled");
        } catch (Throwable ignored) {
            // ContingameIME (or one of its dependencies) is not installed.
            available = false;
        }
    }

    private static Object pair(int x, int y) throws Exception {
        return pairConstructor.newInstance(x, y);
    }

    public static void open(Object owner, int x, int y) {
        init();
        if (!available) {
            return;
        }
        try {
            openMethod.invoke(openListener, owner, pair(x, y));
        } catch (Throwable throwable) {
            available = false;
        }
    }

    public static void caret(int x, int y) {
        init();
        if (!available) {
            return;
        }
        try {
            caretMethod.invoke(caretListener, pair(x, y));
        } catch (Throwable throwable) {
            available = false;
        }
    }

    public static void close(Object owner) {
        init();
        if (!available) {
            return;
        }
        try {
            closeMethod.invoke(closeListener, owner);
        } catch (Throwable throwable) {
            available = false;
        }
    }
}
