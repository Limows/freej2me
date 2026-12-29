package org.recompile.mobile;

/*
        PixelFont: the font family of the "Small" text size preset.

        Three Motorola V60 dot-matrix typefaces are shipped as TrueType
        resources under resources/org/recompile/mobile/:

                motorola-v60-small.ttf  caps 7 px, lowercase 5 px at em 16
                motorola-v60.ttf        caps 9 px, lowercase 6 px at em 16
                motorola-v60-large.ttf  caps 10 px, lowercase 6 px at em 16

        All are pixel fonts drawn on a 1024-unit grid, so they render
        dot-matrix crisp, without antialiasing, exactly at a 16 px em and
        nowhere else.  They carry the three handset fonts of the preset,
        one per J2ME size request:

                SIZE_SMALL  -> v60small (7 px caps)    soft key labels
                SIZE_MEDIUM -> v60       (9 px caps)    list items
                SIZE_LARGE  -> v60large (10 px caps)    titles

        "Bold" is not synthesized by the AWT: it would blur the pixel grid.
        The emulator draws bold pixel text as a double horizontal strike
        (the text is drawn twice, one pixel apart), which is exactly what a
        bold dot-matrix font looks like, and keeps the glyph heights intact.
        The List/Config title asks for STYLE_BOLD and is double-struck; a
        plain SIZE_LARGE request stays single-struck (the handset's large
        font is a taller cut, not a heavier one).

        Characters a typeface cannot show (e.g. Cyrillic on the V60 cuts,
        which are Latin-only) fall back to the platform font for that string, as the "Medium" preset would
        have drawn it.  javax.microedition.lcdui.Font stays untouched: with
        "Medium" this class is never consulted and the emulator renders
        exactly like upstream.
*/
import javax.microedition.lcdui.Font;

import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.TextAttribute;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.Hashtable;
import java.util.Map;

public class PixelFont
{
        /* the em both typefaces are pixel-designed for */
        private static final int EM = 16;

        /* ink metrics of the three handset fonts, px */
        public static final int SMALL_CAPS  = 7;  /* caps of SIZE_SMALL   */
        public static final int MEDIUM_CAPS = 9; /* caps of SIZE_MEDIUM  */
        public static final int LARGE_CAPS  = 9; /* caps of SIZE_LARGE  */
        public static final int SMALL_DESCENT = 0; /* v60small has no descenders */
        public static final int INK_DESCENT = 2;  /* 'g','p','y','q' tail */

		public static final int SPACE_WIDTH = 3;

        /* True while the "Small" text size preset is active */
        public static boolean enabled = false;

        private static java.awt.Font v60_small = null;     /* small typeface  */
        private static java.awt.Font v60_large = null; /* large */
        private static java.awt.Font v60_medium = null; /* medium */

        private static boolean loaded = false;

        private static final Hashtable<String, java.awt.Font> cache = new Hashtable<String, java.awt.Font>();
        private static final Graphics2D scratch = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB).createGraphics();

        public static void setPreset(String preset)
        {
                boolean small = preset != null && preset.toLowerCase().equals("small");
                if(small && !loaded) { load(); }
                enabled = small && v60_small != null;
        }

        private static void load()
        {
                loaded = true;
                v60_small = loadFace("motorola-v60-small.ttf");
                v60_large = loadFace("motorola-v60-large.ttf");
                v60_medium = loadFace("motorola-v60.ttf");
                if(v60_large == null) { v60_large = v60_medium; }
                if(v60_small == null) { v60_small = v60_medium; }
        }

        private static java.awt.Font loadFace(String name)
        {
                try
                {
                        InputStream in = PixelFont.class.getResourceAsStream("/org/recompile/mobile/"+name);
                        if(in != null)
                        {
                                java.awt.Font f = java.awt.Font.createFont(java.awt.Font.TRUETYPE_FONT, in);
                                in.close();
                                return f;
                        }
                }
                catch (Exception e) { }
                return null;
        }

        /* the typeface carrying a requested J2ME size */
        private static java.awt.Font base(int size)
        {
                switch(size)
                {
                        case Font.SIZE_LARGE: return v60_large;
                        case Font.SIZE_SMALL: return v60_small;
                        default             : return v60_medium; /* MEDIUM */
                }
        }

        /* The pixel font for a (style, size) request, or null while the preset
           is off or the typefaces failed to load. Bold is not baked in: it is
           drawn by the double strike in PlatformGraphics. */
        public static java.awt.Font pixelFont(int style, int size)
        {
                java.awt.Font face = base(size);
                if(face == null) { return null; }
                int italic = style & Font.STYLE_ITALIC;
                boolean under = (style & Font.STYLE_UNDERLINED) > 0;
                String key = size+"|"+italic+"|"+under;
                java.awt.Font f = cache.get(key);
                if(f == null)
                {
                        f = face.deriveFont((float)EM);
                        if(italic != 0) { f = f.deriveFont(italic); }
                        if(under)
                        {
                                Map<TextAttribute, Object> map = new Hashtable<TextAttribute, Object>(1);
                                map.put(TextAttribute.UNDERLINE, TextAttribute.UNDERLINE_ON);
                                f = f.deriveFont(map);
                        }
                        cache.put(key, f);
                }
                return f;
        }

        public static java.awt.Font pixelFont(Font font)
        {
                return pixelFont(font.getStyle(), font.getSize());
        }

        /* Is this font drawn as bold pixel text? A requested STYLE_BOLD is,
           and so is the Large font itself: the handset's large font IS the
           bold weight of the menu font (the "Motorola V60 Bold" typeface). */
        public static boolean isBold(Font font)
        {
                return font.isBold();// || font.getSize() == Font.SIZE_LARGE;
        }

        /* Can the typeface show every character of str? */
        public static boolean canDisplay(Font font, String str)
        {
                java.awt.Font f = pixelFont(font);
                if(f == null) { return false; }
                for(int i=0; i<str.length(); i++)
                {
                        if(!f.canDisplay(str.charAt(i))) { return false; }
                }
                return true;
        }

        /* The AWT font str is actually drawn with under the preset: the pixel
           font, or the font's own platform font when the typeface lacks some of
           its characters. Never null. */
        public static java.awt.Font awtFontFor(Font font, String str)
        {
                if(canDisplay(font, str)) { return pixelFont(font); }
                return font.platformFont.awtFont;
        }

        /* Advance width of str under the preset, bold strike column included. */
        public static int stringWidth(Font font, String str)
        {
				java.awt.Font f = pixelFont(font);
                if(f == null) { return 0; }
                FontMetrics fm = metrics(f);
                int defaultSpace = fm.charWidth(' ');
                int spaces = 0;
                for(int i = 0; i < str.length(); i++)
                {
                        if(str.charAt(i) == ' ') { spaces++; }
                }
                int w = fm.stringWidth(str) - spaces * (defaultSpace - SPACE_WIDTH);
                if(isBold(font)) { w += 1; }
                return w;
        }

        /* Ink metrics per J2ME size: cap height, descender depth and line
           height, i.e. how the handset font occupies the screen. */
        public static int capHeight(int size)
        {
                switch(size)
                {
                        case Font.SIZE_SMALL : return SMALL_CAPS;
                        case Font.SIZE_LARGE : return LARGE_CAPS;
                        default             : return MEDIUM_CAPS;
                }
        }

        public static int descent(int size)
        {
                return (size == Font.SIZE_SMALL) ? SMALL_DESCENT : INK_DESCENT;
        }

        public static int height(int size)
        {
                return capHeight(size) + descent(size);
        }

        private static synchronized FontMetrics metrics(java.awt.Font f)
        {
                scratch.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
                scratch.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS,
                        RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
                return scratch.getFontMetrics(f);
        }
}
