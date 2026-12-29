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
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

public class TiledLayer extends Layer
{
	private int rows;
	private int cols;
	private int tileWidth;
	private int tileHeight;
	private int tileCount;
	private int[] tiles;
	private Image sourceImage;
	private Vector<Integer> animatedTiles = new Vector<Integer>();

	public TiledLayer(int colsw, int rowsh, Image baseimage, int tilewidth, int tileheight)
	{	
		super(colsw * tilewidth, rowsh * tileheight);
		cols = colsw;
		rows = rowsh;
		tileWidth = tilewidth;
		tileHeight = tileheight;
		tiles = new int[rows * cols];
		setStaticTileSet(baseimage, tilewidth, tileheight);
	}

	public int createAnimatedTile(int staticTileIndex)
	{
		animatedTiles.add(staticTileIndex);
		return -animatedTiles.size();
	}

	public void setAnimatedTile(int animatedTileIndex, int staticTileIndex)
	{
		int idx = -animatedTileIndex - 1;
		if (idx >= 0 && idx < animatedTiles.size())
		{
			animatedTiles.set(idx, staticTileIndex);
		}
	}

	public int getAnimatedTile(int animatedTileIndex)
	{
		int idx = -animatedTileIndex - 1;
		if (idx >= 0 && idx < animatedTiles.size())
		{
			return animatedTiles.get(idx);
		}
		return 0;
	}

	public void setCell(int col, int row, int tileIndex)
	{
		if (col >= 0 && col < cols && row >= 0 && row < rows)
		{
			tiles[row * cols + col] = tileIndex;
		}
	}

	public int getCell(int col, int row)
	{
		if (col >= 0 && col < cols && row >= 0 && row < rows)
		{
			return tiles[row * cols + col];
		}
		return 0;
	}

	public void fillCells(int col, int row, int numCols, int numRows, int tileIndex)
	{
		for (int r = row; r < row + numRows; r++)
		{
			for (int c = col; c < col + numCols; c++)
			{
				setCell(c, r, tileIndex);
			}
		}
	}

	public final int getCellWidth() { return tileWidth; }

	public final int getCellHeight() { return tileHeight; }

	public final int getColumns() { return cols; }

	public final int getRows() { return rows; }

	public void setStaticTileSet(Image baseimage, int tilewidth, int tileheight)
	{
		sourceImage = baseimage;
		tileWidth = tilewidth;
		tileHeight = tileheight;
		int imgCols = sourceImage.getWidth() / tileWidth;
		int imgRows = sourceImage.getHeight() / tileHeight;
		tileCount = imgCols * imgRows;
	}

	public void paint(Graphics g)
	{
		if (!visible || sourceImage == null) { return; }

		int imgCols = sourceImage.getWidth() / tileWidth;
		if (imgCols < 1) { imgCols = 1; }

		for (int r = 0; r < rows; r++)
		{
			for (int c = 0; c < cols; c++)
			{
				int tile = tiles[r * cols + c];
				if (tile < 0)
				{
					tile = getAnimatedTile(tile);
				}
				if (tile > 0 && tile <= tileCount)
				{
					int idx = tile - 1;
					int sx = (idx % imgCols) * tileWidth;
					int sy = (idx / imgCols) * tileHeight;
					g.drawRegion(sourceImage, sx, sy, tileWidth, tileHeight, 0, x + c * tileWidth, y + r * tileHeight, Graphics.TOP | Graphics.LEFT);
				}
			}
		}
	}
}
