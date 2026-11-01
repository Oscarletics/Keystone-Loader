package dev.keystone.api.text;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Immutable chat/UI text component, converted by the adapter to the game's format. */
public final class Text {
    private final String content; private final boolean translatable; private final Color color;
    private final boolean bold; private final List<Text> siblings;
    private Text(String c, boolean t, Color col, boolean b, List<Text> s) { content = c; translatable = t; color = col; bold = b; siblings = s; }
    /**
     * @param s literal text
     * @return text
     */
    public static Text literal(String s) { return new Text(s, false, null, false, Collections.<Text>emptyList()); }
    /**
     * @param key translation key
     * @return text
     */
    public static Text translatable(String key) { return new Text(key, true, null, false, Collections.<Text>emptyList()); }
    /**
     * @param c colour
     * @return copy with colour
     */
    public Text color(Color c) { return new Text(content, translatable, c, bold, siblings); }
    /**
     * @return bold copy
     */
    public Text bold() { return new Text(content, translatable, color, true, siblings); }
    /**
     * @param t text to append
     * @return combined text
     */
    public Text append(Text t) { List<Text> s = new ArrayList<Text>(siblings); s.add(t); return new Text(content, translatable, color, bold, Collections.unmodifiableList(s)); }
    /**
     * @return literal content or translation key
     */ public String content() { return content; }
    /**
     * @return whether content is a key
     */ public boolean isTranslatable() { return translatable; }
    /**
     * @return colour or null
     */ public Color color() { return color; }
    /**
     * @return bold
     */ public boolean isBold() { return bold; }
    /**
     * @return appended parts
     */ public List<Text> siblings() { return siblings; }
    /**
     * @return plain string (keys untranslated)
     */
    public String plain() { StringBuilder b = new StringBuilder(content); for (Text t : siblings) b.append(t.plain()); return b.toString(); }
    @Override public String toString() { return plain(); }
}
