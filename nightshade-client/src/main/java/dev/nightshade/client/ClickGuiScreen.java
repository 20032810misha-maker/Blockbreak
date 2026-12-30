package dev.nightshade.client;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import net.minecraft.network.chat.Component;

public final class ClickGuiScreen extends Screen {
 private final ModuleManager modules;
 private Module.Category category=Module.Category.RENDER;
 private final int px=28,py=36,pw=310;
 private static final int[] COLORS={0xFFB987FF,0xFF62D8FF,0xFFFF78A8,0xFF8CF0A4};
 private static final String[] BLOCK_IDS={"minecraft:diamond_ore","minecraft:deepslate_diamond_ore","minecraft:ancient_debris"};
 private static final String[] BLOCK_LABELS={"Diamond ore","Deepslate diamond","Ancient debris"};

 public ClickGuiScreen(ModuleManager modules){super(Component.literal("Nightshade"));this.modules=modules;}

 @Override public void render(GuiGraphics g,int mx,int my,float delta){
  g.fill(0,0,width,height,0x99080010);
  g.fill(px,py,px+pw,py+34,0xFF21172C);
  g.fill(px,py+34,px+pw,py+390,0xEE100D16);
  g.drawString(font,"NIGHTSHADE",px+12,py+12,0xFFD8B5FF,false);
  g.drawString(font,"CLIENT / 0.2.0",px+205,py+13,0xFF9C83B5,false);
  int y=py+48;
  for(Module.Category c:Module.Category.values()){
   g.drawString(font,c.name(),px+12,y,c==category?0xFFB77CFF:0xFF8D8297,false);y+=19;
  }
  y=py+48;
  for(Module m:modules.in(category)){
   int x=px+112;boolean h=mx>=x&&mx<=px+pw-10&&my>=y-5&&my<=y+22;
   g.fill(x,y-5,px+pw-10,y+22,h?0xFF30223D:0xFF201A28);
   g.drawString(font,m.name(),x+9,y+3,0xFFE9E1F0,false);
   g.drawString(font,m.enabled()?"ON":"OFF",px+pw-42,y+3,m.enabled()?0xFFB88BFF:0xFF827889,false);
   y+=34;
  }
  if(category==Module.Category.RENDER){
   y+=5;
   g.drawString(font,"BLOCK ESP SETTINGS",px+112,y,0xFFB987FF,false);y+=21;
   g.drawString(font,"Scan range: "+BlockEspModule.range()+" blocks",px+116,y,0xFFE9E1F0,false);y+=23;
   g.drawString(font,"Highlight color: "+colorName(),px+116,y,BlockEspModule.color(),false);y+=23;
   for(int i=0;i<BLOCK_IDS.length;i++){
    boolean selected=BlockEspModule.selectedBlocks().contains(Identifier.parse(BLOCK_IDS[i]));
    g.drawString(font,BLOCK_LABELS[i]+": "+(selected?"ON":"OFF"),px+116,y,selected?0xFFB88BFF:0xFF827889,false);
    y+=21;
   }
  } else if(category==Module.Category.MOVEMENT){
   y+=5;
   g.drawString(font,"FREECAM SETTINGS",px+112,y,0xFFB987FF,false);y+=21;
   g.drawString(font,"Movement speed: "+String.format(java.util.Locale.ROOT,"%.2f",FreecamModule.speed())+" (click)",px+116,y,0xFFE9E1F0,false);
  }
  g.drawString(font,"RIGHT SHIFT  -  CLOSE",px+12,py+368,0xFF796D83,false);
  super.render(g,mx,my,delta);
 }

 private static int colorIndex(){
  int current=BlockEspModule.color();
  for(int i=0;i<COLORS.length;i++)if(COLORS[i]==current)return i;
  return -1;
 }

 private static String colorName(){
  return switch(colorIndex()){
   case 0 -> "Violet";
   case 1 -> "Cyan";
   case 2 -> "Rose";
   case 3 -> "Mint";
   default -> "Custom";
  };
 }

 @Override public boolean mouseClicked(MouseButtonEvent click, boolean doubled){
  double mx=click.x(),my=click.y();
  if(click.button()!=GLFW.GLFW_MOUSE_BUTTON_1)return super.mouseClicked(click,doubled);
  int y=py+48;
  for(Module.Category c:Module.Category.values()){
   if(mx>=px+8&&mx<=px+100&&my>=y-5&&my<=y+12){category=c;return true;}y+=19;
  }
  y=py+48;
  for(Module m:modules.in(category)){
   if(mx>=px+108&&mx<=px+pw-10&&my>=y-5&&my<=y+22){m.toggle();return true;}y+=34;
  }
  if(category==Module.Category.RENDER){
   y+=5+21;
   if(mx>=px+108&&mx<=px+pw-10&&my>=y-4&&my<=y+17){
    BlockEspModule.setRange(BlockEspModule.range()>=32?8:BlockEspModule.range()+4);return true;
   }
   y+=23;
   if(mx>=px+108&&mx<=px+pw-10&&my>=y-4&&my<=y+17){
    int next=(colorIndex()+1)%COLORS.length;
    BlockEspModule.setColor(COLORS[next]);return true;
   }
   y+=23;
   for(String id:BLOCK_IDS){
    if(mx>=px+108&&mx<=px+pw-10&&my>=y-4&&my<=y+17){
     boolean selected=BlockEspModule.selectedBlocks().contains(Identifier.parse(id));
     BlockEspModule.setSelected(id,!selected);return true;
    }
    y+=21;
   }
  } else if(category==Module.Category.MOVEMENT){
   y+=5+21;
   if(mx>=px+108&&mx<=px+pw-10&&my>=y-4&&my<=y+17){
    FreecamModule.cycleSpeed();return true;
   }
  }
  return super.mouseClicked(click,doubled);
 }
 @Override public boolean isPauseScreen(){return false;}
}
