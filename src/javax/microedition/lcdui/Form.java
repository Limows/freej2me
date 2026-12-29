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
package javax.microedition.lcdui;

import org.recompile.mobile.Mobile;
import org.recompile.mobile.PixelFont;
import org.recompile.mobile.PlatformImage;
import org.recompile.mobile.PlatformGraphics;

import java.util.ArrayList;


public class Form extends Screen
{

	public ItemStateListener listener;

	/* Scroll of the form's content in pixels, for text pages taller than
	   the viewport. Stays zero unless the content overflows. */
	private int scrollPx = 0;

	/* Layout of the last render, reused by the scroll math. */
	private FormLayout layout = null;
	private int layoutAvail = 0;

	public Form(String title)
	{
		setTitle(title);
		platformImage = new PlatformImage(width, height);
		render();
	}

	public Form(String title, Item[] itemarray)
	{
		setTitle(title);

		if (items != null)
		{
			for (int i=0; i<itemarray.length; i++)
			{
				items.add(itemarray[i]);
			}
		}
		platformImage = new PlatformImage(width, height);
		render();
	}


	public int append(Image img) { items.add(new ImageItem("",img,0,"")); render(); return items.size()-1;  }

	public int append(Item item) { items.add(item);  render(); return items.size()-1; }

	public int append(String str) { items.add(new StringItem("",str)); render(); return items.size()-1; }

	public void delete(int itemNum) { items.remove(itemNum); render(); }

	public void deleteAll() { items.clear(); render(); }

	public Item get(int itemNum) { return items.get(itemNum); }

	public int getHeight() { return 128; }

	public int getWidth() { return 64; }

	public void insert(int itemNum, Item item) { items.add(itemNum, item); render(); }

	public void set(int itemNum, Item item) { items.set(itemNum, item); render(); }

	public void setItemStateListener(ItemStateListener iListener) { listener = iListener; }

	public int size() { return items.size(); }

	/*
		Draw form, handle input
	*/

	public void keyPressed(int key)
	{
		if(listCommands==true)
		{
			keyPressedCommands(key);
			return;
		}

		if(items.size()<1) { return; }
		int act = resolveKeyAction(key);
		switch(act)
		{
			case UP_ACT: scrollForm(-1); break;
			case DOWN_ACT: scrollForm(1); break;
			case LEFT_SOFT_ACT: doLeftCommand(); break;
			case RIGHT_SOFT_ACT: doRightCommand(); break;
			case FIRE_ACT: doDefaultCommand(); break;
		}
		render();
	}

	public void notifySetCurrent()
	{
		scrollPx = 0;
		render();
	}

	/* ------------------------------------------------------------------
	   Long text pages.

	   A Form item whose text does not fit one centered row (Snood 21's
	   help and about screens hold a whole document in one StringItem)
	   is wrapped to the screen width and drawn left-aligned in the
	   handset's small body font under its label row, like a real
	   information page. Items whose whole text is a single short line
	   keep the centered one-row look of the standard Screen layout, so
	   ordinary short forms render exactly as before. When the content
	   is taller than the viewport, UP/DOWN page through it and the
	   soft keys keep driving the commands; while everything fits, the
	   item cursor moves exactly as it always did. Forms only: List and
	   the other Screens keep the shared Displayable rendering. */

	private static final int TEXT_MARGIN = 3; /* body text side margin */

	private static class FormLayout
	{
		int[] top;         /* block top offset of each item, px */
		int[] height;      /* block height of each item, px */
		String[][] lines;  /* wrapped body lines per item, null for plain rows */
		int total;         /* total content height, px */
	}

	/* Pitch of a wrapped body line: the handset small font's ink height
	   plus one pixel of leading. */
	private int bodyPitch()
	{
		Font body = Font.getFont(Font.FACE_SYSTEM, Font.STYLE_PLAIN, Font.SIZE_SMALL);
		return PixelFont.enabled ? (PixelFont.height(Font.SIZE_SMALL)+2) : (body.getHeight()+2);
	}

	/* Line pitch the whole layout is scrolled by: whole body lines, so
	   no line is ever skipped between pages. */
	private int pageStep()
	{
		int pitch = bodyPitch();
		int step = (layoutAvail / pitch) * pitch;
		if(step < 1) { step = 1; }
		return step;
	}

	/* Long text pages are only paged through when the content overflows
	   by at least one body line; borderline one-row forms keep the plain
	   item cursor and item counter of the shared Screen rendering. */
	private boolean needsScroll()
	{
		return layout != null && (layout.total - layoutAvail) >= bodyPitch();
	}

	private FormLayout buildLayout(int row)
	{
		Font bodyFont = Font.getFont(Font.FACE_SYSTEM, Font.STYLE_PLAIN, Font.SIZE_SMALL);
		int pitch = bodyPitch();
		int textw = width - 2*TEXT_MARGIN;

		FormLayout L = new FormLayout();
		int n = items.size();
		L.top = new int[n];
		L.height = new int[n];
		L.lines = new String[n][];
		int y = 0;
		for(int i=0; i<n; i++)
		{
			Item it = items.get(i);
			String label = it.getLabel();
			String text = (it instanceof StringItem) ? ((StringItem)it).getText() : null;
			L.top[i] = y;
			int h;
			if(text==null || text.length()==0)
			{
				h = row; /* plain row: label and/or image, unchanged look */
			}
			else
			{
				String[] ls = wrapText(text, bodyFont, textw);
				if((label==null || label.length()==0) && ls.length==1)
				{
					h = row; /* single short line: centered row, unchanged */
				}
				else
				{
					h = 0;
					if(label!=null && label.length()>0) { h += row; }
					if(it instanceof ImageItem) { h += row; }
					h += ls.length * pitch;
					L.lines[i] = ls;
				}
			}
			L.height[i] = h;
			y += h;
		}
		L.total = y;
		return L;
	}

	public void renderItems()
	{
		PlatformGraphics gc = platformImage.getGraphics();
		// Draw Background:
		gc.setColor(0xFFFFFF);
		gc.fillRect(0,0,width,height);
		gc.setColor(0x000000);

		// Text size preset aware layout (medium == legacy layout), the
		// same metrics as the shared Screen rendering.
		boolean small = PixelFont.enabled;
		int row, top, ystart, soft;
		if(small)
		{
			int capT = PixelFont.capHeight(Font.SIZE_LARGE);  // bold title ink
			int capM = PixelFont.capHeight(Font.SIZE_MEDIUM); // item ink
			int capS = PixelFont.capHeight(Font.SIZE_SMALL); // soft key ink
			row = capM + 2;   // item row height (12 at small)
			top = capT + 3;   // top separator line (13 at small)
			ystart = top + 3; // first item line (16 at small)
			soft = capS + 2;  // softkey labels offset from bottom (11 at small)
		}
		else
		{
			int fh = Font.getDefaultFont().getHeight();
			row = fh + 3;  // row height (15 at medium)
			top = fh + 8;  // top separator line (20 at medium)
			ystart = top + 5; // first item line (25 at medium)
			soft = fh + 5;  // softkey labels offset from bottom (17 at medium)
		}
		// Draw Title (the handset's bold title font at Small):
		if(small)
		{
			gc.setFont(Font.getFont(Font.FACE_SYSTEM, Font.STYLE_BOLD, Font.SIZE_LARGE));
			gc.drawString(title, width/2, 1, Graphics.HCENTER);
		}
		else
		{
			gc.drawString(title, width/2, 2, Graphics.HCENTER);
		}
		gc.drawLine(0, top, width, top);
		gc.drawLine(0, height-top, width, height-top);

		layout = null;
		if(items.size()>0)
		{
			if(currentItem<0) { currentItem = 0; }
			if(currentItem>=items.size()) { currentItem = items.size()-1; }

			int ah = small ? (height - ystart - soft - 2) : (height - 2*ystart); // allowed height

			layout = buildLayout(row);
			layoutAvail = ah;

			int maxScroll = layout.total - ah;
			if(maxScroll < 0) { maxScroll = 0; }
			if(scrollPx > maxScroll) { scrollPx = maxScroll; }
			if(scrollPx < 0) { scrollPx = 0; }

			// Draw the content, clipped to the area between the separators
			gc.setClip(0, ystart, width, ah);
			Font bodyFont = Font.getFont(Font.FACE_SYSTEM, Font.STYLE_PLAIN, Font.SIZE_SMALL);
			for(int i=0; i<items.size(); i++)
			{
				int bTop = ystart + layout.top[i] - scrollPx;
				if(bTop + layout.height[i] <= ystart) { continue; }
				if(bTop >= ystart + ah) { break; }

				Item it = items.get(i);
				if(layout.lines[i] == null)
				{
					// Plain row: the standard centered look
					if(small) { gc.setFont(Font.getFont(Font.FACE_SYSTEM, Font.STYLE_PLAIN, Font.SIZE_MEDIUM)); }
					if(currentItem == i)
					{
						gc.fillRect(0, bTop, width, row);
						gc.setColor(0xFFFFFF);
					}
					String label = it.getLabel();
					if(label != null && label.length()>0) { gc.drawString(label, width/2, bTop, Graphics.HCENTER); }
					if(it instanceof StringItem) { gc.drawString(((StringItem)it).getText(), width/2, bTop, Graphics.HCENTER); }
					if(it instanceof ImageItem) { gc.drawImage(((ImageItem)it).getImage(), width/2, bTop, Graphics.HCENTER); }
					gc.setColor(0x000000);
				}
				else
				{
					// Wrapped text page: label row then body lines
					int y = bTop;
					String label = it.getLabel();
					if(small) { gc.setFont(Font.getFont(Font.FACE_SYSTEM, Font.STYLE_PLAIN, Font.SIZE_MEDIUM)); }
					if(currentItem == i)
					{
						int band = (label!=null && label.length()>0) ? row : bodyPitch();
						gc.fillRect(0, y, width, band);
						gc.setColor(0xFFFFFF);
					}
					if(label!=null && label.length()>0)
					{
						gc.drawString(label, width/2, y, Graphics.HCENTER);
						y += row;
					}
					if(it instanceof ImageItem)
					{
						gc.drawImage(((ImageItem)it).getImage(), width/2, y, Graphics.HCENTER);
						y += row;
					}
					gc.setFont(bodyFont);
					for(int l=0; l<layout.lines[i].length; l++)
					{
						String s = layout.lines[i][l];
						if(s.length()>0) { gc.drawString(s, TEXT_MARGIN, y, Graphics.LEFT); }
						if(l==0 && currentItem == i) { gc.setColor(0x000000); } // only the first line sits on the cursor bar
						y += bodyPitch();
					}
					gc.setColor(0x000000);
				}
			}
			gc.setClip(0, 0, width, height);
		}

		// Draw Commands (the small soft key font at Small)
		if(small) { gc.setFont(Font.getFont(Font.FACE_SYSTEM, Font.STYLE_PLAIN, Font.SIZE_SMALL)); }
		switch(commands.size())
		{
			case 0: break;
			case 1:
						gc.drawString(commands.get(0).getLabel(), 3, height-soft, Graphics.LEFT);
						if(needsScroll())
						{
							/* A scrolling text page: show the page number in
							   place of the (single-item) item counter. */
							int step = pageStep();
							int pages = (layout.total - layoutAvail) / step + 1;
							int page = scrollPx / step + 1;
							if(page > pages) { page = pages; }
							gc.drawString(""+page+" of "+pages, width-3, height-soft, Graphics.RIGHT);
						}
				else
				{
					gc.drawString(""+(currentItem+1)+" of "+items.size(), width-3, height-soft, Graphics.RIGHT);
				}
				break;
			case 2:
				gc.drawString(commands.get(0).getLabel(), 3, height-soft, Graphics.LEFT);
				gc.drawString(commands.get(1).getLabel(), width-3, height-soft, Graphics.RIGHT);
				break;
			default:
				gc.drawString("Options", 3, height-soft, Graphics.LEFT);
		}

		if(this.getDisplay().getCurrent() == this)
		{
			Mobile.getPlatform().repaint(platformImage, 0, 0, width, height);
		}
	}

	/* Move the view: page through the long content, and move the item
	   cursor (with the old wrap-around) when the view cannot scroll
	   any further, or the content fits. */
	private void scrollForm(int dir)
	{
		if(needsScroll() && items.size() > 0)
		{
			int step = pageStep();
			int maxScroll = layout.total - layoutAvail;
			if(dir > 0)
			{
				if(scrollPx < maxScroll) { scrollPx = Math.min(scrollPx + step, maxScroll); return; }
			}
			else
			{
				if(scrollPx > 0) { scrollPx = Math.max(scrollPx - step, 0); return; }
			}
		}
		currentItem += dir;
		if(currentItem >= items.size()) { currentItem = 0; }
		if(currentItem < 0) { currentItem = items.size()-1; }
		if(needsScroll()) { intoView(); }
	}

	/* Bring the current item's block into the scrolling view. */
	private void intoView()
	{
		int maxScroll = layout.total - layoutAvail;
		int top = layout.top[currentItem];
		int bot = top + layout.height[currentItem];
		if(bot - top > layoutAvail) { scrollPx = Math.min(top, maxScroll); }
		else if(top < scrollPx) { scrollPx = top; }
		else if(bot > scrollPx + layoutAvail) { scrollPx = bot - layoutAvail; }
		if(scrollPx < 0) { scrollPx = 0; }
	}

	/* Greedy word wrap of a text into lines of at most avail px, measured
	   with the font that draws them. Paragraphs split on newlines; empty
	   paragraphs stay as blank lines. */
	private static String[] wrapText(String text, Font font, int avail)
	{
		ArrayList<String> out = new ArrayList<String>();
		int n = text.length();
		if(n == 0) { out.add(""); return out.toArray(new String[out.size()]); }
		int p = 0;
		while(p < n)
		{
			int nl = text.indexOf('\n', p);
			int end = (nl < 0) ? n : nl;
			wrapPara(text.substring(p, end), font, avail, out);
			p = end + 1;
		}
		return out.toArray(new String[out.size()]);
	}

	private static void wrapPara(String para, Font font, int avail, ArrayList<String> out)
	{
		int len = para.length();
		if(len == 0) { out.add(""); return; }
		int i = 0;
		while(i < len)
		{
			int sp = -1;
			int q = i + 1;
			while(q <= len)
			{
				if(font.stringWidth(para.substring(i, q)) > avail) { break; }
				if(para.charAt(q-1) == ' ') { sp = q-1; }
				q++;
			}
			if(q > len) { out.add(para.substring(i)); return; }
			if(sp > i) { out.add(para.substring(i, sp)); i = sp + 1; continue; }
			if(q - 1 > i) { out.add(para.substring(i, q-1)); i = q - 1; }
			else { out.add(para.substring(i, i+1)); i++; }
		}
	}
}
