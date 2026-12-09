package dev.trophies.client;
import dev.trophies.progress.TrophyDefinition;
import dev.trophies.progress.TrophySettings;
import dev.trophies.progress.TrophySnapshot;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;
import java.util.ArrayList;
import java.util.List;
public final class TrophiesSettingsScreen extends Screen {
 private final Screen parent; private final List<ClickableWidget> entries=new ArrayList<>(); private final List<Integer> baseY=new ArrayList<>(); private int scroll,contentHeight;
 public TrophiesSettingsScreen(Screen parent){super(Text.translatable("screen.trophies.settings"));this.parent=parent;}
 private Text state(String id){boolean disabled="all".equals(id)?TrophySettings.isDisabledAll():TrophySettings.isDisabled(id);return Text.translatable(disabled?"screen.trophies.state.off":"screen.trophies.state.on");}
 private Text globalLabel(){return Text.translatable("screen.trophies.disable_all",state("all"));}
 private Text label(TrophyDefinition t){return Text.translatable("screen.trophies.toggle_label",Text.literal(t.title==null?t.id:t.title),state(t.id));}
 @Override protected void init(){entries.clear();baseY.clear();int panel=Math.min(1480,width-40),left=(width-panel)/2,gap=18,colW=(panel-48-gap)/2;
 addDrawableChild(TrophyButtonWidget.trophyBuilder(globalLabel(),b->{TrophySettings.toggleAll();b.setMessage(globalLabel());refreshEntryLabels();}).dimensions(left+24,92,panel-48,36).build());
 TrophySnapshot data=TrophyClientData.get();if(data!=null&&data.trophies!=null){for(int i=0;i<data.trophies.size();i++){TrophyDefinition t=data.trophies.get(i);int col=i%2,row=i/2,x=left+24+col*(colW+gap),y=148+row*43;
 ButtonWidget b=addDrawableChild(TrophyButtonWidget.trophyBuilder(label(t),btn->{TrophySettings.toggle(t.id);btn.setMessage(label(t));}).dimensions(x,y,colW,34).build());entries.add(b);baseY.add(y);}contentHeight=((data.trophies.size()+1)/2)*43+8;}
 addDrawableChild(TrophyButtonWidget.trophyBuilder(Text.translatable("gui.done"),b->close()).dimensions(width/2-100,height-42,200,28).build());}
 private void refreshEntryLabels(){TrophySnapshot d=TrophyClientData.get();if(d==null||d.trophies==null)return;for(int i=0;i<Math.min(entries.size(),d.trophies.size());i++)((ButtonWidget)entries.get(i)).setMessage(label(d.trophies.get(i)));}
 @Override public void render(DrawContext c,int mx,int my,float delta){renderBackground(c,mx,my,delta);int panel=Math.min(1480,width-40),left=(width-panel)/2;c.fill(left,14,left+panel,height-12,0xF0101723);c.fill(left,14,left+panel,18,0xFFFFC857);c.drawCenteredTextWithShadow(textRenderer,Text.literal("TrophySettings"),width/2,34,0xFFFFD36B);c.drawCenteredTextWithShadow(textRenderer,Text.literal("Fine-tune your trophy experience"),width/2,52,0xFF9EADBE);
 int top=140,bottom=height-54,max=Math.max(0,contentHeight-(bottom-top));scroll=Math.max(0,Math.min(scroll,max));for(int i=0;i<entries.size();i++){ClickableWidget w=entries.get(i);int y=baseY.get(i)-scroll;w.setY(y);w.visible=y>=top&&y+w.getHeight()<=bottom;}super.render(c,mx,my,delta);}
 @Override public boolean mouseScrolled(double x,double y,double h,double amount){int max=Math.max(0,contentHeight-(height-194));scroll=Math.max(0,Math.min(max,scroll+(amount<0?42:-42)));return true;}
 @Override public void close(){if(client!=null)client.setScreen(parent);}@Override public boolean shouldPause(){return false;}
}