package com.itmecasey.arcbases;

import net.minecraft.util.StringRepresentable;

/**
 * Shared 16-color dyeable glow palette for Arc Bases ribbons, light strips, cover trim, and door accents.
 * Default is index 0 ({@link #CYAN}, matching the signature Arc cyan {@code #2EC4D6}).
 */
public enum ArcGlowColor implements StringRepresentable {
    CYAN("cyan", 0x2EC4D6, 0xB4F6FF),
    BLUE("blue", 0x3A86FF, 0xA8CEFF),
    LIGHT_BLUE("light_blue", 0x56CFE1, 0xCCF4FF),
    WHITE("white", 0xDCE6F2, 0xFFFFFF),
    LIGHT_GRAY("light_gray", 0x9AA3B2, 0xDDE4EE),
    GRAY("gray", 0x5E6573, 0xA4AEBE),
    BLACK("black", 0x232630, 0x5E6478),
    GREEN("green", 0x3BE37A, 0xBAFFD2),
    LIME("lime", 0x80ED47, 0xD7FFB8),
    YELLOW("yellow", 0xFFD147, 0xFFF2B8),
    ORANGE("orange", 0xFF8C32, 0xFFD3AD),
    RED("red", 0xFA3E60, 0xFFB5C4),
    PINK("pink", 0xFF70B8, 0xFFD1EA),
    MAGENTA("magenta", 0xE04CE0, 0xF8BDFF),
    PURPLE("purple", 0x9B5DE5, 0xDFC4FF),
    BROWN("brown", 0xB07D56, 0xE2C4AA);

    private final String id;
    private final int baseRgb;
    private final int highlightRgb;

    ArcGlowColor(String id, int baseRgb, int highlightRgb) {
        this.id = id;
        this.baseRgb = baseRgb;
        this.highlightRgb = highlightRgb;
    }

    public String id() {
        return id;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public int baseRgb() {
        return baseRgb;
    }

    public int highlightRgb() {
        return highlightRgb;
    }

    public float red() {
        return ((baseRgb >> 16) & 0xFF) / 255.0F;
    }

    public float green() {
        return ((baseRgb >> 8) & 0xFF) / 255.0F;
    }

    public float blue() {
        return (baseRgb & 0xFF) / 255.0F;
    }

    public static ArcGlowColor fromDyeName(String name) {
        for (ArcGlowColor color : values()) {
            if (color.id.equalsIgnoreCase(name)) {
                return color;
            }
        }
        return CYAN;
    }
}
