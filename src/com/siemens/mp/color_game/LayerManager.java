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

package com.siemens.mp.color_game;

import java.util.Vector;

import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.Graphics;

import org.recompile.mobile.Mobile;

public class LayerManager extends javax.microedition.lcdui.game.LayerManager
{
	private Vector<Layer> layers;

	public LayerManager() 
	{
		layers = new Vector<Layer>();

		width = Mobile.getPlatform().lcdWidth;
		height = Mobile.getPlatform().lcdHeight;

		canvas = Image.createImage(width, height);
		gc = canvas.platformImage.getGraphics();
	}

	public void paint(Graphics g, int xdest, int ydest)
	{
		int origColor = g.getColor();
		int clipX = g.getClipX();
		int clipY = g.getClipY();
		int clipW = g.getClipWidth();
		int clipH = g.getClipHeight();

		g.setClip(xdest, ydest, width, height);
		g.setColor(0xFFFFFF);
		g.fillRect(xdest, ydest, width, height);
		g.setColor(origColor);

		for(int i = layers.size() - 1; i >= 0; i--)
		{
			drawLayer(g, xdest, ydest, layers.get(i));
		}

		g.setClip(clipX, clipY, clipW, clipH);
	}


	private void drawLayer(Graphics g, int dx, int dy, Layer l)
	{
		if(l.isVisible())
		{
			if(l instanceof TiledLayer)
			{
				int oldX = l.getX();
				int oldY = l.getY();
				l.setPosition(dx - x + oldX, dy - y + oldY);
				((TiledLayer)l).paint(g);
				l.setPosition(oldX, oldY);
			}
			else if(l instanceof Sprite)
			{
				int oldX = l.getX();
				int oldY = l.getY();
				l.setPosition(dx - x + oldX, dy - y + oldY);
				((Sprite)l).paint(g);
				l.setPosition(oldX, oldY);
			}
			else if(l.getLayerImage() != null)
			{
				g.drawRegion(l.getLayerImage(), 0, 0, l.getLayerImage().getWidth(), l.getLayerImage().getHeight(), 0, dx - x + l.getX(), dy - y + l.getY(), Graphics.TOP|Graphics.LEFT);
			}
		}
	}

	public void append(Layer l)
	{
		try
		{
			layers.add(l);
		}
		catch(Exception e)
		{
			System.out.println("Can't Append Layer " + e.getMessage());
		}
	}

	public void insert(Layer l, int index)
	{
		try
		{
			layers.insertElementAt(l, index);
		}
		catch(Exception e)
		{
			System.out.println("Can't Insert Layer " + e.getMessage());
		}
	}

	public Layer getLayerAt(int index)
	{
		return layers.get(index);
	}

	public int getSize()
	{
		return layers.size();
	}

	public void remove(Layer l)
	{
		layers.remove(l);
	}
}