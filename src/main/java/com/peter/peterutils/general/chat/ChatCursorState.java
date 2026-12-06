package com.peter.peterutils.general.chat;

import java.lang.ref.WeakReference;

/** Identify the actual chat input even when another mod wraps the current screen. */
public final class ChatCursorState {
    private static WeakReference<Object> chatInput = new WeakReference<>(null);

    private ChatCursorState() { }

    public static void trackInput(Object input) {
        chatInput = new WeakReference<>(input);
    }

    public static boolean isChatInput(Object input) {
        return input != null && chatInput.get() == input;
    }
}
