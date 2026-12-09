package dev.trophies.client;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
public final class TrophiesScreen extends Screen {
 private final List<Trophy> trophies = new ArrayList<>();
 private TextFieldWidget search;
 private int scroll;
 private String status = "Your journey starts here";
 public TrophiesScreen() {
  super(Text.translatable("screen.trophies.title"));
  trophies.add(new Trophy("first_steps","First Steps","Join a world for the first time.",Trophy.Rarity.BRONZE,5,true));
  trophies.add(new Trophy("wood","Getting Wood","Break your first log.",Trophy.Rarity.BRONZE,10,false));
  trophies.add(new Trophy("stone","Stone Age","Mine stone with a pickaxe.",Trophy.Rarity.BRONZE,15,false));
  trophies.add(new Trophy("iron","Acquire Hardware","Smelt an iron ingot.",Trophy.Rarity.SILVER,25,false));
  trophies.add(new Trophy("diamonds","DIAMONDS!","Find your first diamond.",Trophy.Rarity.GOLD,50,false));
  trophies.add(new Trophy("dragon","The End?","Enter the End dimension.",Trophy.Rarity.GOLD,100,false));
  trophies.add(new Trophy("complete","A New Beginning","Unlock every other built-in trophy.",Trophy.Rarity.PLATINUM,250,false));
 }
 @Override protected void init() {
  int w=Math.min(360,width-30), x=(width-w)/2;
  search=new TextFieldWidget(textRenderer,x+16,48,w-32,20,Text.literal("Search"));
  search.setPlaceholder(Text.literal("Search trophies...")); addDrawableChild(search);
  addDrawableChild(ButtonWidget.builder(Text.literal("All"),b->scroll=0).dimensions(x+16,74,76,20).build());
  addDrawableChild(ButtonWidget.builder(Text.literal("Unlocked"),b->status="Showing unlocked trophies").dimensions(x+98,74,90,20).build());
  addDrawableChild(ButtonWidget.builder(Text.literal("Close"),b->close()).dimensions(x+w-92,height-34,76,20).build());
 }
 @Override public void render(DrawContext c,int mx,int my,float delta) {
  renderBackground(c,mx,my,delta);
  int w=Math.min(360,width-30), x=(width-w)/2;
  c.fill(x,20,x+w,height-20,0xEE151923);
  c.drawCenteredTextWithShadow(textRenderer,"TROPHIES",width/2,27,0xFFFFD76A);
  super.render(c,mx,my,delta);
  String q=search==null?"":search.getText().toLowerCase(Locale.ROOT);
  int y=106,shown=0;
  for(Trophy t:trophies) {
   if(!q.isBlank()&&!t.title().toLowerCase(Locale.ROOT).contains(q)&&!t.description().toLowerCase(Locale.ROOT).contains(q)) continue;
   if(shown++<scroll) continue;
   if(y>height-64) break;
   int color=switch(t.rarity()){case BRONZE->0xFFB77A45;case SILVER->0xFFC8D0DA;case GOLD->0xFFFFD34E;case PLATINUM->0xFF76DDE8;};
   c.fill(x+14,y-4,x+w-14,y+43,0xFF252D3B); c.fill(x+14,y-4,x+19,y+43,color);
   c.drawTextWithShadow(textRenderer,t.title(),x+27,y,color);
   c.drawText(textRenderer,t.description(),x+27,y+13,0xFFD0D5DE,false);
   c.drawText(textRenderer,t.rarity().name()+"  •  +"+t.reward()+" XP",x+27,y+28,0xFF9DA8B8,false);
   c.drawTextWithShadow(textRenderer,t.unlocked()?"✓":"○",x+w-34,y+10,t.unlocked()?0xFF69E39A:0xFF7D8795);
   y+=51;
  }
  if(shown==0)c.drawCenteredTextWithShadow(textRenderer,"No trophies found",width/2,125,0xFFFFFFFF);
  c.drawCenteredTextWithShadow(textRenderer,status,width/2,height-49,0xFF9DA8B8);
 }
 @Override public boolean mouseScrolled(double mx,double my,double h,double v){scroll=Math.max(0,Math.min(trophies.size()-1,scroll+(v<0?1:-1)));return true;}
 @Override public boolean shouldPause(){return false;}
}
