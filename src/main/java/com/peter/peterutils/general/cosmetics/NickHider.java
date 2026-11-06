package com.peter.peterutils.general.cosmetics;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/** Cadia's local nickname substitution, applied to rendered text only. */
public final class NickHider {
    private static final Pattern LEGACY_CODE = Pattern.compile("(?i)\u00a7[0-9a-fk-or]");
    private static String accountName;
    private static String profileName;
    private static String cachedAlias;
    private static Pattern localNames;

    private NickHider() { }

    public static String alias() {
        String name = CosmeticsConfig.get().nickname;
        return name == null || name.isBlank() ? "Player" : name;
    }

    private static Pattern localNames() {
        if (!CosmeticsConfig.get().nickHiderEnabled) return null;
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.getUser() == null) return null;
        String account = client.getUser().getName();
        String profile = client.player == null ? account : client.player.getGameProfile().name();
        String alias = alias();
        if (localNames == null || !Objects.equals(account, accountName)
            || !Objects.equals(profile, profileName) || !alias.equals(cachedAlias)) {
            accountName = account;
            profileName = profile;
            cachedAlias = alias;
            // Match the alias first so text can safely pass through more than one rendering hook.
            localNames = Pattern.compile("(?<![A-Za-z0-9_])(?:" + Pattern.quote(alias) + "|("
                + Pattern.quote(account) + "|" + Pattern.quote(profile) + "))(?![A-Za-z0-9_])",
                Pattern.CASE_INSENSITIVE);
        }
        return localNames;
    }

    public static String hide(String text) {
        Pattern names = localNames();
        if (names == null || text == null || text.isEmpty()) return text;
        String visible = LEGACY_CODE.matcher(text).replaceAll("");
        var matches = names.matcher(visible);
        StringBuilder result = null;
        int copied = 0;
        int originalIndex = 0;
        int visibleIndex = 0;
        while (matches.find()) {
            if (matches.start(1) < 0) continue;
            while (visibleIndex < matches.start() || isLegacyCode(text, originalIndex)) {
                if (isLegacyCode(text, originalIndex)) originalIndex += 2;
                else { originalIndex++; visibleIndex++; }
            }
            if (result == null) result = new StringBuilder(text.length());
            result.append(text, copied, originalIndex).append(cachedAlias);
            while (visibleIndex < matches.end()) {
                if (isLegacyCode(text, originalIndex)) {
                    result.append(text, originalIndex, originalIndex + 2);
                    originalIndex += 2;
                } else {
                    originalIndex++;
                    visibleIndex++;
                }
            }
            copied = originalIndex;
        }
        return result == null ? text : result.append(text, copied, text.length()).toString();
    }

    private static boolean isLegacyCode(String text, int index) {
        return index + 1 < text.length() && text.charAt(index) == '\u00a7'
            && "0123456789abcdefklmnor".indexOf(Character.toLowerCase(text.charAt(index + 1))) >= 0;
    }

    public static FormattedCharSequence hide(FormattedCharSequence sequence) {
        Pattern names = localNames();
        if (names == null) return sequence;
        StringBuilder text = new StringBuilder();
        List<Style> styles = new ArrayList<>();
        sequence.accept((index, style, codePoint) -> {
            text.appendCodePoint(codePoint);
            styles.add(style);
            if (Character.isSupplementaryCodePoint(codePoint)) styles.add(style);
            return true;
        });
        var matches = names.matcher(text);
        List<FormattedCharSequence> parts = new ArrayList<>();
        int start = 0;
        while (matches.find()) {
            if (matches.start(1) < 0) continue;
            appendStyled(parts, text, styles, start, matches.start());
            parts.add(FormattedCharSequence.forward(cachedAlias, styles.get(matches.start())));
            start = matches.end();
        }
        if (start == 0) return sequence;
        appendStyled(parts, text, styles, start, text.length());
        return FormattedCharSequence.composite(parts);
    }

    private static void appendStyled(List<FormattedCharSequence> parts, StringBuilder text,
                                     List<Style> styles, int start, int end) {
        while (start < end) {
            Style style = styles.get(start);
            int next = start + 1;
            while (next < end && styles.get(next) == style) next++;
            parts.add(FormattedCharSequence.forward(text.substring(start, next), style));
            start = next;
        }
    }
}
