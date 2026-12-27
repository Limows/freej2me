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

import java.util.ArrayList;

import org.recompile.mobile.Mobile;
import org.recompile.mobile.PlatformImage;
import org.recompile.mobile.PlatformGraphics;

public abstract class Displayable
{

	public PlatformImage platformImage;

	public int width = 0;

	public int height = 0;

	public boolean fullScreen = false;
	
	protected String title = "";

	protected ArrayList<Command> commands = new ArrayList<Command>();

	protected ArrayList<Item> items = new ArrayList<Item>();

	protected CommandListener commandlistener;

	protected boolean listCommands = false;
	
	protected int currentCommand = 0;

	protected int currentItem = -1;

	public Ticker ticker;

	public Displayable()
	{
		width = Mobile.getPlatform().lcdWidth;
		height = Mobile.getPlatform().lcdHeight;
	}

	public void addCommand(Command cmd)
	{ 
		try
		{
			commands.add(cmd);
		}
		catch (Exception e)
		{
			System.out.println("Problem Adding Command: "+e.getMessage());
		}
	}

	public void removeCommand(Command cmd) { commands.remove(cmd); }
	
	public int getWidth() { return width; }

	public int getHeight() { return height; }
	
	public String getTitle() { return title; }

	public void setTitle(String text) { title = text; }        

	public boolean isShown() { return true; }

	public Ticker getTicker() { return ticker; }

	public void setTicker(Ticker tick) { ticker = tick; }
	
	public void setCommandListener(CommandListener listener) { commandlistener = listener; }

	protected void sizeChanged(int width, int height) { }

	public Display getDisplay() { return Mobile.getDisplay(); }

	public ArrayList<Command> getCommands() { return commands; }


	public void keyPressed(int key) { }
	public void keyReleased(int key) { }
	public void keyRepeated(int key) { }
	public void pointerDragged(int x, int y) { }
	public void pointerPressed(int x, int y) { }
	public void pointerReleased(int x, int y) { }
	public void showNotify() { }
	public void hideNotify() { }

	public void notifySetCurrent() { }

	protected void render()
	{
		if(listCommands==true)
		{
			renderCommands();
		}
		else
		{
			renderItems();
		}
	}

	public void renderItems()
	{
		PlatformGraphics gc = platformImage.getGraphics();
		// Draw Background:
		gc.setColor(0xFFFFFF);
		gc.fillRect(0,0,width,height);
		gc.setColor(0x000000);
		
		// Draw Title:
		gc.drawString(title, width/2, 2, Graphics.HCENTER);
		gc.drawLine(0, 20, width, 20);
		gc.drawLine(0, height-20, width, height-20);

		if(items.size()>0)
		{
			if(currentItem<0) { currentItem = 0; }
			// Draw list items //
			int ah = height - 50; // allowed height
			int max = (int)Math.floor(ah / 15); if(max<1) { max = 1; } // max items per page (min 1)
			if(items.size()<max) { max = items.size(); }
		
			int page = 0;
			page = (int)Math.floor(currentItem/max); // current page
			int first = page * max; // first item to show
			int last = first + max - 1;

			if(last>=items.size()) { last = items.size()-1; }
			
			int y = 25;
			for(int i=first; i<=last; i++)
			{	
				if(currentItem == i)
				{
					gc.fillRect(0,y,width,15);
					gc.setColor(0xFFFFFF);
				}
				gc.drawString(items.get(i).getLabel(), width/2, y, Graphics.HCENTER);
				if(items.get(i) instanceof StringItem)
				{
					gc.drawString(((StringItem)items.get(i)).getText(), width/2, y, Graphics.HCENTER);
				}
				gc.setColor(0x000000);
				if(items.get(i) instanceof ImageItem)
				{
					gc.drawImage(((ImageItem)items.get(i)).getImage(), width/2, y, Graphics.HCENTER);
				}
				y+=15;
			}
		}
		// Draw Commands
		switch(commands.size())
		{
			case 0: break;
			case 1:
				gc.drawString(commands.get(0).getLabel(), 3, height-17, Graphics.LEFT);
				gc.drawString(""+(currentItem+1)+" of "+items.size(), width-3, height-17, Graphics.RIGHT);
				break;
			case 2:
				gc.drawString(commands.get(0).getLabel(), 3, height-17, Graphics.LEFT);
				gc.drawString(commands.get(1).getLabel(), width-3, height-17, Graphics.RIGHT);
				break;
			default:
				gc.drawString("Options", 3, height-17, Graphics.LEFT);
		}

		if(this.getDisplay().getCurrent() == this)
		{
			Mobile.getPlatform().repaint(platformImage, 0, 0, width, height);
		}
	}

	protected void renderCommands()
	{
		PlatformGraphics gc = platformImage.getGraphics();

		// Draw Background:
		gc.setColor(0xFFFFFF);
		gc.fillRect(0,0,width,height);
		gc.setColor(0x000000);
		
		// Draw Title:
		gc.drawString("Options", width/2, 2, Graphics.HCENTER);
		gc.drawLine(0, 20, width, 20);
		gc.drawLine(0, height-20, width, height-20);

		if(commands.size()>0)
		{
			if(currentCommand<0) { currentCommand = 0; }
			// Draw commands //
			int ah = height - 50; // allowed height
			int max = (int)Math.floor(ah / 15); if(max<1) { max = 1; } // max items per page (min 1)			
			if(commands.size()<max) { max = commands.size(); }

			int page = 0;
			page = (int)Math.floor(currentCommand/max); // current page
			int first = page * max; // first item to show
			int last = first + max - 1;

			if(last>=commands.size()) { last = commands.size()-1; }
			
			int y = 25;
			for(int i=first; i<=last; i++)
			{	
				if(currentCommand == i)
				{
					gc.fillRect(0,y,width,15);
					gc.setColor(0xFFFFFF);
				}
				
				gc.drawString(commands.get(i).getLabel(), width/2, y, Graphics.HCENTER);
				
				gc.setColor(0x000000);
				y+=15;
			}
		}
		gc.drawString("Okay", 3, height-17, Graphics.LEFT);
		gc.drawString("Back", width-3, height-17, Graphics.RIGHT);

		if(this.getDisplay().getCurrent() == this)
		{
			Mobile.getPlatform().repaint(platformImage, 0, 0, width, height);
		}
	}

	protected void keyPressedCommands(int key)
	{
		int act = resolveKeyAction(key);
		switch(act)
		{
			case UP_ACT: currentCommand--; break;
			case DOWN_ACT: currentCommand++; break;
			case LEFT_SOFT_ACT: doLeftCommand(); break;
			case RIGHT_SOFT_ACT: doRightCommand(); break;
			case FIRE_ACT: doCommand(currentCommand); break;
		}
		if(currentCommand>=commands.size()) { currentCommand = 0; }
		if(currentCommand<0) { currentCommand = commands.size()-1; }
		if(listCommands==true) { renderCommands(); }
	}

	/* Soft keys on a Canvas activate its Commands, exactly like on a real
	   handset (MIDP games that use addCommand+CommandListener instead of
	   raw soft-key codes). Called by the platform before the key reaches
	   the game's keyPressed. Returns true when the key was consumed.
	   The center/SEL key (Space, and vendor fire codes) activates the
	   primary command like SEL on a real phone; the numeric "5" is a
	   plain game key and is never swallowed. */
	public boolean handleSoftKey(int keycode)
	{
		if(commands.size()<1 || commandlistener==null) { return false; }
		int act = resolveKeyAction(keycode);
		if(act==LEFT_SOFT_ACT) { doLeftCommand(); return true; }
		if(act==RIGHT_SOFT_ACT) { doRightCommand(); return true; }
		if(act==FIRE_ACT && keycode != Mobile.KEY_NUM5) { doCommand(leftSoftIndex()); return true; }
		return false;
	}

	protected void doCommand(int index)
	{
		if(index>=0 && commands.size()>index)
		{
			if(commandlistener!=null)
			{
				commandlistener.commandAction(commands.get(index), this);
			}
		}
	}

	protected void doDefaultCommand()
	{
		doCommand(0);
	}

	/* Map a raw mobile keycode to a logical action (UP/DOWN/LEFT/RIGHT/FIRE/
	   LEFT_SOFT/RIGHT_SOFT) for the active phone profile. Vendor soft-key and
	   arrow codes overlap between vendors, so they are resolved per profile
	   (same logic as Canvas.getGameAction plus the soft keys). */
	protected int resolveKeyAction(int key)
	{
		switch(key)
		{
			case Mobile.KEY_NUM2: return UP_ACT;
			case Mobile.KEY_NUM8: return DOWN_ACT;
			case Mobile.KEY_NUM5: return FIRE_ACT;
		}
		if(Mobile.motorola)
		{
			switch(key)
			{
				case Mobile.MOTOROLA_UP: return UP_ACT;
				case Mobile.MOTOROLA_DOWN: return DOWN_ACT;
				case Mobile.MOTOROLA_LEFT: return LEFT_ACT;
				case Mobile.MOTOROLA_RIGHT: return RIGHT_ACT;
				case Mobile.MOTOROLA_FIRE: return FIRE_ACT;
				case Mobile.MOTOROLA_SOFT1: return LEFT_SOFT_ACT;
				case Mobile.MOTOROLA_SOFT2: return RIGHT_SOFT_ACT;
			}
		}
		else if(Mobile.siemens)
		{
			switch(key)
			{
				case Mobile.SIEMENS_UP: return UP_ACT;
				case Mobile.SIEMENS_DOWN: return DOWN_ACT;
				case Mobile.SIEMENS_LEFT: return LEFT_ACT;
				case Mobile.SIEMENS_RIGHT: return RIGHT_ACT;
				case Mobile.SIEMENS_FIRE: return FIRE_ACT;
				case Mobile.SIEMENS_SOFT1: return LEFT_SOFT_ACT;
				case Mobile.SIEMENS_SOFT2: return RIGHT_SOFT_ACT;
			}
		}
		else // Nokia and Standard share the Nokia codes
		{
			switch(key)
			{
				case Mobile.NOKIA_UP: return UP_ACT;
				case Mobile.NOKIA_DOWN: return DOWN_ACT;
				case Mobile.NOKIA_LEFT: return LEFT_ACT;
				case Mobile.NOKIA_RIGHT: return RIGHT_ACT;
				case Mobile.NOKIA_SOFT3: return FIRE_ACT;
				case Mobile.NOKIA_SOFT1: return LEFT_SOFT_ACT;
				case Mobile.NOKIA_SOFT2: return RIGHT_SOFT_ACT;
			}
		}
		return 0;
	}

	// logical key actions used by Form/List/Canvas command handling
	protected static final int UP_ACT = 1;
	protected static final int DOWN_ACT = 2;
	protected static final int LEFT_ACT = 3;
	protected static final int RIGHT_ACT = 4;
	protected static final int FIRE_ACT = 5;
	protected static final int LEFT_SOFT_ACT = 6;
	protected static final int RIGHT_SOFT_ACT = 7;

	protected void doLeftCommand()
	{
		if(commands.size()>2)
		{
			if(listCommands == true)
			{
				doCommand(currentCommand);
			}
			else
			{
				listCommands = true;
				currentCommand = 0;
				render();
			}
			return;
		}
		else
		{
			if(commands.size()>0 && commands.size()<=2)
			{
				doCommand(leftSoftIndex());
			}
		}
	}

	/* Index of the command bound to the LEFT soft key: a Back/Exit/Cancel/
	   Stop command goes there, otherwise the first command in the list. */
	private int leftSoftIndex()
	{
		if(commands.size()==2)
		{
			int t = commands.get(1).getCommandType();
			int t0 = commands.get(0).getCommandType();
			// second command is the "positive" one (OK/Item/Screen) while the
			// first is negative (Back/Exit/Cancel/Stop) -> swap sides
			if(isNegativeType(t0) && !isNegativeType(t)) { return 1; }
		}
		return 0;
	}

	/* Index of the command bound to the RIGHT soft key: the positive
	   (OK/Item/Screen/Help) one, otherwise the second command. */
	private int rightSoftIndex()
	{
		if(commands.size()==2)
		{
			int t = commands.get(1).getCommandType();
			int t0 = commands.get(0).getCommandType();
			if(isNegativeType(t0) && !isNegativeType(t)) { return 0; }
		}
		return Math.min(1, commands.size()-1);
	}

	private boolean isNegativeType(int t)
	{
		return t==Command.BACK || t==Command.EXIT || t==Command.CANCEL || t==Command.STOP;
	}

	protected void doRightCommand()
	{
		if(listCommands==true)
		{
			listCommands = false;
			currentCommand = 0;
			render();
		}
		else
		{
			if(commands.size()>0 && commands.size()<=2)
			{
				doCommand(rightSoftIndex());
			}
		}
	}
}
