/*
        This file is part of FreeJ2ME.

        FreeJ2ME is free software: you can redistribute it and/or modify
        it under the terms of the GNU General Public License as published by
        the Free Software Foundation, either version 3 of the License, or
        (at your option) any later version.

        FreeJ2ME is distributed in the hope that it will be useful,
        but WITHOUT ANY WARRANTY; without even the implied warranty of
        MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
        GNU General Public License for more details.

        You should have received a copy of the GNU General Public License
        along with FreeJ2ME.  If not, see http://www.gnu.org/licenses/
*/
package org.recompile.freej2me;

/*
        FreeJ2ME - AWT
*/

import org.recompile.mobile.*;

import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FilenameFilter;
import javax.imageio.ImageIO;

public class FreeJ2ME
{
        public static void main(String args[])
        {
                FreeJ2ME app = new FreeJ2ME(args);
        }

        private Frame main;
        private int lcdWidth;
        private int lcdHeight;
        private int scaleFactor = 1;

        private LCD lcd;

        private int xborder;
        private int yborder;

        private PlatformImage img;

        private Config config;
        private boolean useNokiaControls = false;
        private boolean useSiemensControls = false;
        private boolean useMotorolaControls = false;
        private boolean rotateDisplay = false;
        private int limitFPS = 0;
        private boolean monochrome = false; // off by default; CLI "mono" flag or config mono:on enables it
        private int monofg = 0x000000;    // ink color (hex RRGGBB from config)
        private int monobg = 0xFFFFFF;    // paper color
        
        private boolean[] pressedKeys = new boolean[128];

        public FreeJ2ME(String args[])
        {
                main = new Frame("FreeJ2ME");
                main.setSize(350,450);
                main.setBackground(new Color(0,0,64));
                try
                {
                        main.setIconImage(ImageIO.read(main.getClass().getResourceAsStream("/org/recompile/icon.png")));        
                }
                catch (Exception e) { }

                main.addWindowListener(new WindowAdapter()
                {
                        public void windowClosing(WindowEvent e)
                        {
                                System.exit(0);
                        }
                });

                // Setup Device //

                lcdWidth = 240;
                lcdHeight = 320;

                String jarfile = "";
                if(args.length>=1)
                {
                        jarfile = args[0];
                }
                if(args.length>=3)
                {
                        lcdWidth = Integer.parseInt(args[1]);
                        lcdHeight = Integer.parseInt(args[2]);
                }
                // optional args after width/height: [scale] [palette] [mono|color] [nokia|siemens|moto|motorola|sony]
                // in any order. A number is the scale; "mono"/"color" set the monochrome
                // mode; a phone name selects the vendor key profile; a known palette
                // name (white/green/blue/amber/elumin) picks the ink/paper colors.
                // A later mode/phone flag in argv wins over an earlier one.
                String cliPalette = "";
                boolean cliMono = false;
                boolean cliMonoSet = false;
                String cliPhone = "";
                int cliScale = -1;
                for(int i = 3; i < args.length; i++)
                {
                        String a = args[i];
                        if(a.equalsIgnoreCase("mono")) { cliMono = true; cliMonoSet = true; }
                        else if(a.equalsIgnoreCase("color")) { cliMono = false; cliMonoSet = true; }
                        else if(a.equalsIgnoreCase("sony") || a.equalsIgnoreCase("sonyericsson") || a.equalsIgnoreCase("ericsson"))
                        {
                                cliPhone = "SonyEricsson";
                        }
                        else if(a.equalsIgnoreCase("nokia") || a.equalsIgnoreCase("siemens") ||
                                a.equalsIgnoreCase("moto") || a.equalsIgnoreCase("motorola"))
                        {
                                cliPhone = a.equalsIgnoreCase("moto") ? "Motorola" : a.toLowerCase().substring(0,1).toUpperCase()+a.toLowerCase().substring(1);
                        }
                        else if(isMonoPresetName(a)) { cliPalette = a.toLowerCase(); }
                        else if(cliScale < 0) { cliScale = Integer.parseInt(a); } // first number = scale
                }
                if(cliScale > 0) { scaleFactor = cliScale; }

                // keep any dataPath set before this constructor re-created the platform
                String keepDataPath = (Mobile.getPlatform() != null) ? Mobile.getPlatform().dataPath : "";
                Mobile.setPlatform(new MobilePlatform(lcdWidth, lcdHeight));
                if(keepDataPath != null && keepDataPath.length() > 0)
                {
                        Mobile.getPlatform().dataPath = keepDataPath;
                }

                lcd = new LCD();
                lcd.setFocusable(true);
                main.add(lcd);

                config = new Config();
                config.onChange = new Runnable() { public void run() { settingsChanged(); } };

                Mobile.getPlatform().setPainter(new Runnable()
                {
                        public void run()
                        {
                                lcd.paint(lcd.getGraphics());
                        }
                });

                lcd.addKeyListener(new KeyListener()
                {
                        public void keyPressed(KeyEvent e)
                        {
                                int keycode = e.getKeyCode();
                                int mobikey = getMobileKey(keycode);
                                int mobikeyN = (mobikey + 64) & 0x7F; //Normalized value for indexing the pressedKeys array
                                
                                switch(keycode) // Handle emulator control keys
                                {
                                        case KeyEvent.VK_PLUS:
                                        case KeyEvent.VK_ADD:
                                                scaleFactor++;
                                                main.setSize(lcdWidth * scaleFactor + xborder, lcdHeight * scaleFactor + yborder);
                                        break;
                                        case KeyEvent.VK_MINUS:
                                        case KeyEvent.VK_SUBTRACT:
                                                if( scaleFactor > 1 )
                                                {
                                                        scaleFactor--;
                                                        main.setSize(lcdWidth * scaleFactor + xborder, lcdHeight * scaleFactor + yborder);
                                                }
                                        break;
                                        case KeyEvent.VK_C:
                                                if(e.isControlDown())
                                                {
                                                        ScreenShot.takeScreenshot(false);
                                                }
                                        break;
                                }
                                
                                if (mobikey == 0) //Ignore events from keys not mapped to a phone keypad key
                                {
                                        return; 
                                }
                                
                                if(config.isRunning)
                                {
                                        config.keyPressed(mobikey);
                                }
                                else
                                {
                                        if (pressedKeys[mobikeyN] == false)
                                        {
                                                //~ System.out.println("keyPressed:  " + Integer.toString(mobikey));
                                                Mobile.getPlatform().keyPressed(mobikey);
                                        }
                                        else
                                        {
                                                //~ System.out.println("keyRepeated:  " + Integer.toString(mobikey));
                                                Mobile.getPlatform().keyRepeated(mobikey);
                                        }
                                }
                                pressedKeys[mobikeyN] = true;
                                
                        }

                        public void keyReleased(KeyEvent e)
                        {
                                int mobikey = getMobileKey(e.getKeyCode());
                                int mobikeyN = (mobikey + 64) & 0x7F; //Normalized value for indexing the pressedKeys array
                                
                                if (mobikey == 0) //Ignore events from keys not mapped to a phone keypad key
                                {
                                        return; 
                                }
                                
                                pressedKeys[mobikeyN] = false;
                                
                                if(config.isRunning)
                                {
                                        config.keyReleased(mobikey);
                                }
                                else
                                {
                                        //~ System.out.println("keyReleased: " + Integer.toString(mobikey));
                                        Mobile.getPlatform().keyReleased(mobikey);
                                }
                        }

                        public void keyTyped(KeyEvent e) { }

                });

                lcd.addMouseListener(new MouseListener()
                {
                        public void mousePressed(MouseEvent e)
                        {
                                int x = (int)((e.getX()-lcd.cx) * lcd.scalex);
                                int y = (int)((e.getY()-lcd.cy) * lcd.scaley);

                                // Adjust the pointer coords if the screen is rotated, same for mouseReleased
                                if(rotateDisplay)
                                {
                                        x = (int)((lcd.ch-(e.getY()-lcd.cy)) * lcd.scaley);
                                        y = (int)((e.getX()-lcd.cx) * lcd.scalex);
                                }

                                Mobile.getPlatform().pointerPressed(x, y);
                        }

                        public void mouseReleased(MouseEvent e)
                        {
                                int x = (int)((e.getX()-lcd.cx) * lcd.scalex);
                                int y = (int)((e.getY()-lcd.cy) * lcd.scaley);

                                if(rotateDisplay)
                                {
                                        x = (int)((lcd.ch-(e.getY()-lcd.cy)) * lcd.scaley);
                                        y = (int)((e.getX()-lcd.cx) * lcd.scalex);
                                }

                                Mobile.getPlatform().pointerReleased(x, y);
                        }

                        public void mouseExited(MouseEvent e) { }
                        public void mouseEntered(MouseEvent e) { }
                        public void mouseClicked(MouseEvent e) { }

                });

                lcd.addMouseMotionListener(new MouseMotionAdapter() 
                {
                        public void mouseDragged(MouseEvent e)
                        {
                                int x = (int)((e.getX()-lcd.cx) * lcd.scalex);
                                int y = (int)((e.getY()-lcd.cy) * lcd.scaley);

                                if(rotateDisplay)
                                {
                                        x = (int)((lcd.ch-(e.getY()-lcd.cy)) * lcd.scaley);
                                        y = (int)((e.getX()-lcd.cx) * lcd.scalex);
                                }
                                
                                Mobile.getPlatform().pointerDragged(x, y); 
                        }
                });

                main.addComponentListener(new ComponentAdapter()
                {
                        public void componentResized(ComponentEvent e)
                        {
                                resize();
                        }
                });

                main.setVisible(true);
                main.pack();

                resize();
                main.setSize(lcdWidth*scaleFactor+xborder, lcdHeight*scaleFactor+yborder);

                if(args.length<1)
                {
                        FileDialog t = new FileDialog(main, "Open JAR File", FileDialog.LOAD);
                        t.setFilenameFilter(new FilenameFilter()
                        {
                                public boolean accept(File dir, String name)
                                {
                                        return name.toLowerCase().endsWith(".jar");
                                }
                        });
                        t.setVisible(true);
                        jarfile = new File(t.getDirectory()+File.separator+t.getFile()).toURI().toString();
                }
                if(Mobile.getPlatform().loadJar(jarfile))
                {
                        config.init();

                        /* Allows FreeJ2ME to set the width and height passed as cmd arguments. */
                        if(args.length>=3)
                        {
                                lcdWidth = Integer.parseInt(args[1]);
                                lcdHeight = Integer.parseInt(args[2]);
                                config.settings.put("width",  ""+lcdWidth);
                                config.settings.put("height", ""+lcdHeight);
                        }

                        /* CLI flags: "mono"/"color" set the monochrome mode; a phone name
                           (nokia/siemens/moto) selects the vendor key profile; a palette
                           preset overrides the mono colors. All are persisted to the config. */
                        if(cliPhone.length() > 0)
                        {
                                System.out.println("Config: phone "+cliPhone+" (CLI flag)");
                                config.settings.put("phone", cliPhone);
                                config.saveConfig();
                        }
                        if(cliMonoSet)
                        {
                                System.out.println("Config: mono "+(cliMono ? "on" : "off")+" (CLI flag)");
                                config.settings.put("mono", cliMono ? "on" : "off");
                                config.saveConfig();
                        }
                        if(cliPalette.length() > 0)
                        {
                                applyMonoPreset(cliPalette, config);
                        }

                        settingsChanged();

                        Mobile.getPlatform().runJar();
                }
                else
                {
                        System.out.println("Couldn't load jar...");
                }
        }

        private void settingsChanged()
        {
                int w = Integer.parseInt(config.settings.get("width"));
                int h = Integer.parseInt(config.settings.get("height"));

                limitFPS = Integer.parseInt(config.settings.get("fps"));
                if(limitFPS>0) { limitFPS = 1000 / limitFPS; }

                String sound = config.settings.get("sound");
                Mobile.sound = false;
                if(sound.equals("on")) { Mobile.sound = true; }

                String phone = config.settings.get("phone");
                useNokiaControls = false;
                useSiemensControls = false;
                useMotorolaControls = false;
                Mobile.nokia = false;
                Mobile.siemens = false;
                Mobile.motorola = false;
                Mobile.sonyEricsson = false;
                if(phone.equals("Nokia")) { Mobile.nokia = true; useNokiaControls = true; }
                if(phone.equals("Siemens")) { Mobile.siemens = true; useSiemensControls = true; }
                if(phone.equals("Motorola")) { Mobile.motorola = true; useMotorolaControls = true; }
                if(phone.equals("SonyEricsson"))
                {
                        Mobile.sonyEricsson = true;
                        useNokiaControls = true; // SE handsets use the Nokia-style keycodes
                        // SE identification for games that probe the host platform:
                        // microedition.platform and the SE IMEI property (as on real
                        // Sony Ericsson handsets, e.g. K750). Both getAppProperty() and
                        // System.getProperty() see these values.
                        if(Mobile.getPlatform().loader != null)
                        {
                                Mobile.getPlatform().loader.setPlatformProperty("microedition.platform", "SonyEricssonK750/JAVASDK");
                                Mobile.getPlatform().loader.setPlatformProperty("com.sonyericsson.imei", "IMEI 00460101-501594-5-00");
                        }
                }
                else
                {
                        // reset the SE-specific identification so it does not leak
                        // into other phone profiles
                        if(Mobile.getPlatform().loader != null)
                        {
                                Mobile.getPlatform().loader.setPlatformProperty("microedition.platform", "j2me");
                                Mobile.getPlatform().loader.setPlatformProperty("com.sonyericsson.imei", null);
                        }
                }

                String rotate = config.settings.get("rotate");
                if(rotate.equals("on")) { rotateDisplay = true; }
                if(rotate.equals("off")) { rotateDisplay = false; }

                String mono = config.settings.get("mono");
                // default OFF: only an explicit mono:on enables the monochrome mode
                if(mono != null && mono.equals("on")) { monochrome = true; }
                else { monochrome = false; }

                // mono ink/paper colors, hex RRGGBB; default black on white
                monofg = parseMonoColor(config.settings.get("monofg"), 0x000000);
                monobg = parseMonoColor(config.settings.get("monobg"), 0xFFFFFF);

                // Create a standard size LCD if not rotated, else invert window's width and height.
                if(!rotateDisplay) 
                {
                        lcdWidth = w;
                        lcdHeight = h;

                        Mobile.getPlatform().resizeLCD(w, h);
                        
                        resize();
                        main.setSize(lcdWidth*scaleFactor+xborder , lcdHeight*scaleFactor+yborder);
                }
                else 
                {
                        lcdWidth = h;
                        lcdHeight = w;

                        Mobile.getPlatform().resizeLCD(w, h);

                        resize();
                        main.setSize(lcdWidth*scaleFactor+xborder , lcdHeight*scaleFactor+yborder);
                }
        }

        private int getMobileKey(int keycode)
        {
                if(useNokiaControls)
                {
                        switch(keycode)
                        {
                                case KeyEvent.VK_UP: return Mobile.NOKIA_UP;
                                case KeyEvent.VK_DOWN: return Mobile.NOKIA_DOWN;
                                case KeyEvent.VK_LEFT: return Mobile.NOKIA_LEFT;
                                case KeyEvent.VK_RIGHT: return Mobile.NOKIA_RIGHT;
                                case KeyEvent.VK_ENTER: return Mobile.NOKIA_SOFT3;
                        }
                }

                if(useSiemensControls)
                {
                        switch(keycode)
                        {
                                case KeyEvent.VK_UP: return Mobile.SIEMENS_UP;
                                case KeyEvent.VK_DOWN: return Mobile.SIEMENS_DOWN;
                                case KeyEvent.VK_LEFT: return Mobile.SIEMENS_LEFT;
                                case KeyEvent.VK_RIGHT: return Mobile.SIEMENS_RIGHT;
                                case KeyEvent.VK_Q: return Mobile.SIEMENS_SOFT1;
                                case KeyEvent.VK_W: return Mobile.SIEMENS_SOFT2;
                                case KeyEvent.VK_ENTER: return Mobile.SIEMENS_FIRE;
                                case KeyEvent.VK_SPACE: return Mobile.SIEMENS_FIRE;
                        }
                }

                if(useMotorolaControls)
                {
                        switch(keycode)
                        {
                                case KeyEvent.VK_UP: return Mobile.MOTOROLA_UP;
                                case KeyEvent.VK_DOWN: return Mobile.MOTOROLA_DOWN;
                                case KeyEvent.VK_LEFT: return Mobile.MOTOROLA_LEFT;
                                case KeyEvent.VK_RIGHT: return Mobile.MOTOROLA_RIGHT;
                                case KeyEvent.VK_Q: return Mobile.MOTOROLA_SOFT1;
                                case KeyEvent.VK_W: return Mobile.MOTOROLA_SOFT2;
                                case KeyEvent.VK_ENTER: return Mobile.MOTOROLA_FIRE;
                                case KeyEvent.VK_SPACE: return Mobile.MOTOROLA_FIRE;
                        }
                }

                if(useNokiaControls)
                {
                        switch(keycode)
                        {
                                case KeyEvent.VK_SPACE: return Mobile.NOKIA_SOFT3;
                        }
                }

                switch(keycode)
                {
                        case KeyEvent.VK_0: return Mobile.KEY_NUM0;
                        case KeyEvent.VK_1: return Mobile.KEY_NUM1;
                        case KeyEvent.VK_2: return Mobile.KEY_NUM2;
                        case KeyEvent.VK_3: return Mobile.KEY_NUM3;
                        case KeyEvent.VK_4: return Mobile.KEY_NUM4;
                        case KeyEvent.VK_5: return Mobile.KEY_NUM5;
                        case KeyEvent.VK_6: return Mobile.KEY_NUM6;
                        case KeyEvent.VK_7: return Mobile.KEY_NUM7;
                        case KeyEvent.VK_8: return Mobile.KEY_NUM8;
                        case KeyEvent.VK_9: return Mobile.KEY_NUM9;
                        case KeyEvent.VK_ASTERISK: return Mobile.KEY_STAR;
                        case KeyEvent.VK_NUMBER_SIGN: return Mobile.KEY_POUND;

                        case KeyEvent.VK_NUMPAD0: return Mobile.KEY_NUM0;
                        case KeyEvent.VK_NUMPAD7: return Mobile.KEY_NUM1;
                        case KeyEvent.VK_NUMPAD8: return Mobile.KEY_NUM2;
                        case KeyEvent.VK_NUMPAD9: return Mobile.KEY_NUM3;
                        case KeyEvent.VK_NUMPAD4: return Mobile.KEY_NUM4;
                        case KeyEvent.VK_NUMPAD5: return Mobile.KEY_NUM5;
                        case KeyEvent.VK_NUMPAD6: return Mobile.KEY_NUM6;
                        case KeyEvent.VK_NUMPAD1: return Mobile.KEY_NUM7;
                        case KeyEvent.VK_NUMPAD2: return Mobile.KEY_NUM8;
                        case KeyEvent.VK_NUMPAD3: return Mobile.KEY_NUM9;

                        case KeyEvent.VK_UP: return Mobile.KEY_NUM2;
                        case KeyEvent.VK_DOWN: return Mobile.KEY_NUM8;
                        case KeyEvent.VK_LEFT: return Mobile.KEY_NUM4;
                        case KeyEvent.VK_RIGHT: return Mobile.KEY_NUM6;

                        case KeyEvent.VK_ENTER: return Mobile.KEY_NUM5;
                        case KeyEvent.VK_SPACE: return Mobile.KEY_NUM5; // подтверждение/fire

                        case KeyEvent.VK_Q: return Mobile.NOKIA_SOFT1;
                        case KeyEvent.VK_W: return Mobile.NOKIA_SOFT2;
                        case KeyEvent.VK_E: return Mobile.KEY_STAR;
                        case KeyEvent.VK_R: return Mobile.KEY_POUND;

                        // vendor soft keys reachable in Standard mode too (games written
                        // for Siemens/Motorola check their native codes, not Nokia's)
                        case KeyEvent.VK_O: return Mobile.SIEMENS_SOFT1;
                        case KeyEvent.VK_P: return Mobile.SIEMENS_SOFT2;
                        case KeyEvent.VK_K: return Mobile.MOTOROLA_SOFT1;
                        case KeyEvent.VK_L: return Mobile.MOTOROLA_SOFT2;

                        case KeyEvent.VK_A: return -1;
                        case KeyEvent.VK_Z: return -2;

                        // Config //
                        case KeyEvent.VK_ESCAPE: config.start();
                }
                return 0;
        }

        private void resize()
        {
                xborder = main.getInsets().left+main.getInsets().right;
                yborder = main.getInsets().top+main.getInsets().bottom;

                double vw = (main.getWidth()-xborder)*1;
                double vh = (main.getHeight()-yborder)*1;

                double nw = lcdWidth;
                double nh = lcdHeight;

                nw = vw;
                nh = nw*((double)lcdHeight/(double)lcdWidth);

                if(nh>vh)
                {
                        nh = vh;
                        nw = nh*((double)lcdWidth/(double)lcdHeight);
                }

                lcd.updateScale((int)nw, (int)nh);
        }

        private class LCD extends Canvas
        {
                public int cx=0;
                public int cy=0;
                public int cw=240;
                public int ch=320;

                public double scalex=1;
                public double scaley=1;

                public void updateScale(int vw, int vh)
                {
                        cx = (this.getWidth()-vw)/2;
                        cy = (this.getHeight()-vh)/2;
                        cw = vw;
                        ch = vh;
                        scalex = (double)lcdWidth/(double)vw;
                        scaley = (double)lcdHeight/(double)vh;
                }

                public void paint(Graphics g)
                {
                        try
                        {
                                Graphics2D cgc = (Graphics2D)this.getGraphics();
                                if (config.isRunning)
                                {
                                        if(!rotateDisplay)
                                        {
                                                g.drawImage(getLCDImage(config.getLCD()), cx, cy, cw, ch, null);
                                        }
                                        else
                                        {
                                                // If rotated, simply redraw the config menu with different width and height
                                                g.drawImage(getLCDImage(config.getLCD()), cy, cx, cw, ch, null);
                                        }
                                }
                                else
                                {
                                        if(!rotateDisplay)
                                        {
                                                g.drawImage(getLCDImage(Mobile.getPlatform().getLCD()), cx, cy, cw, ch, null);
                                        }
                                        else
                                        {
                                                // Rotate the FB 90 degrees counterclockwise with an adjusted pivot
                                                cgc.rotate(Math.toRadians(-90), ch/2, ch/2);
                                                // Draw the rotated FB with adjusted cy and cx values
                                                cgc.drawImage(getLCDImage(Mobile.getPlatform().getLCD()), 0, cx, ch, cw, null);
                                        }

                                        if(limitFPS>0)
                                        {
                                                Thread.sleep(limitFPS);
                                        }
                                }
                        }
                        catch (Exception e)
                        {
                                System.out.println(e.getMessage());
                        }
                }
        }

        /**
         * Returns the LCD image, converted to 1-bit monochrome using the
         * configured ink (monofg) / paper (monobg) colors when the "mono"
         * setting is on. Uses luma threshold like a real monochrome LCD
         * panel; per-frame data[] is rewritten in place and the result is
         * cached so consecutive repaints don't re-quantize unchanged frames.
         */
        private java.awt.image.BufferedImage getLCDImage(java.awt.image.BufferedImage src)
        {
                if(!monochrome) { return src; }
                if(src == null) { return src; }

                int w = src.getWidth();
                int h = src.getHeight();

                // (re)create the mono buffer if the LCD was resized
                if(monoImage == null || monoImage.getWidth() != w || monoImage.getHeight() != h || monoImage.getType() != src.getType())
                {
                        monoImage = new java.awt.image.BufferedImage(w, h, src.getType());
                        monoData = new int[w*h];
                        lastMonoKey = -1;
                        lastMonoHash = 0;
                }

                // colors changed in settings -> drop the cached frame
                if(monoFG != monofg || monoBG != monobg)
                {
                        monoFG = monofg;
                        monoBG = monobg;
                        lastMonoKey = -1;
                        lastMonoHash = 0;
                }

                // hash the current frame to skip re-quantizing an unchanged frame
                int[] pixels = src.getRGB(0, 0, w, h, null, 0, w);
                int key = (w<<16) ^ h ^ pixels[0];
                for(int i=16; i<pixels.length; i+=Math.max(1, pixels.length/64))
                {
                        key = key*31 + pixels[i];
                }
                if(key == lastMonoKey && pixels.hashCode() == lastMonoHash) { return monoImage; }
                lastMonoKey = key;
                lastMonoHash = pixels.hashCode();

                // quantize: luma > 127 -> paper (bg), else ink (fg)
                int ink = 0xFF000000 | (monofg & 0xFFFFFF);
                int paper = 0xFF000000 | (monobg & 0xFFFFFF);
                for(int i=0; i<pixels.length; i++)
                {
                        int p = pixels[i];
                        int r = (p>>16)&0xFF;
                        int g = (p>>8)&0xFF;
                        int b = p&0xFF;
                        int y = (r*77 + g*151 + b*28) >> 8; // 0.30/0.59/0.11 approx
                        monoData[i] = (y > 127) ? paper : ink;
                }

                monoImage.setRGB(0, 0, w, h, monoData, 0, w);
                return monoImage;
        }

        /** Parses "RRGGBB" hex (case-insensitive); falls back to def on any error. */
        private int parseMonoColor(String s, int def)
        {
                if(s == null) { return def; }
                try
                {
                        s = s.trim();
                        if(s.startsWith("#")) { s = s.substring(1); }
                        if(s.length() != 6) { return def; }
                        return Integer.parseInt(s, 16) & 0xFFFFFF;
                }
                catch (Exception e) { return def; }
        }

        /**
         * Mono palette presets shared by the CLI and the config menu:
         * name -> {fg (ink), bg (paper)}, hex RRGGBB.
         * "elumin" is the Motorola ELumine screen: black ink on the teal-green
         * backlit paper #005d52.
         */
        public static final String[][] MONO_PRESETS = {
                {"white",  "000000", "ffffff"}, // White/Black
                {"green",  "0f380f", "9bbc0f"}, // Green LCD (Game Boy DMG)
                {"amber",  "331900", "ffb600"}, // Amber LCD
                {"blue",   "e8f0ff", "6f8fff"}, // Blue LCD
                {"elumin", "000000", "005d52"}, // Motorola ELumine backlight (updated green)
        };

        /** True when name matches a mono preset (case-insensitive). */
        public static boolean isMonoPresetName(String name)
        {
                if(name == null) { return false; }
                String n = name.toLowerCase();
                for(String[] p : MONO_PRESETS) { if(p[0].equals(n)) { return true; } }
                return false;
        }

        /** Applies a preset by name to the given config and saves it. */
        private void applyMonoPreset(String name, Config config)
        {
                String n = name.toLowerCase();
                for(String[] p : MONO_PRESETS)
                {
                        if(p[0].equals(n))
                        {
                                System.out.println("Config: mono preset "+p[0]+" fg "+p[1]+" bg "+p[2]);
                                config.settings.put("monofg", p[1]);
                                config.settings.put("monobg", p[2]);
                                config.saveConfig();
                                return;
                        }
                }
                System.out.println("Unknown mono preset: "+name);
        }

        private java.awt.image.BufferedImage monoImage = null;
        private int[] monoData = null;
        private int lastMonoKey = -1;
        private int lastMonoHash = 0;
        private int monoFG = -1;
        private int monoBG = -1;
}
