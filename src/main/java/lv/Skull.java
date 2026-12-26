package lv;
import net.minecraft.client.render.VertexConsumer;
import org.joml.Matrix4f;
public class Skull {
  static final int W=80,H=108;
  static boolean el(double x,double y,double cx,double cy,double rx,double ry){double a=(x-cx)/rx,b=(y-cy)/ry;return a*a+b*b<1;}
  static double line(double y,double[][] p){
    for(int i=1;i<p.length;i++) if(y<=p[i][1]) return p[i-1][0]+(p[i][0]-p[i-1][0])*(y-p[i-1][1])/(p[i][1]-p[i-1][1]);
    return p[p.length-1][0];
  }
  static final int W_=0xFFF6F6F6, G=0xFFBDBDBD;
  static int pixel(double x,double y,float hp){
    double ax=Math.abs(x-357);
    boolean head=y<=185?el(ax,y,0,185,233,175):y<=638&&ax<line(y,new double[][]{{233,185},{215,240},{192,300},{190,340},{178,395},{160,420},{150,450},{142,520},{130,560},{100,600},{65,625},{30,638}});
    if(!head)return 0;
    if(el(ax,y-(ax-92)*.1,92,312,57,51))return 0;
    double n=Math.min(1,(y-352)/70);
    if(y>352+(ax-7)*1.3&&y<448-Math.max(0,ax-28)&&ax>7&&ax<10+32*n)return 0;
    if(hp<=12){
      boolean big=hp<=5;
      double end=big?345:120;
      if(y<end){
        double c=line(y,new double[][]{{400,10},{362,60},{402,105},{352,170},{388,225},{345,285},{365,345}});
        double half=big?17*(1-y/400):5, d=Math.abs(x-c);
        if(d<half)return 0;
        if(d<half+6)return G;
      }
      if(big){
        double l=line(x,new double[][]{{150,128},{205,190},{175,245},{215,300}});
        if(x>128&&x<300&&Math.abs(y-l)<6)return 0;
        double r=line(x,new double[][]{{105,385},{160,445},{130,500},{200,585}});
        if(x>385&&Math.abs(y-r)<6)return 0;
      }
    }
    if(y>482&&y<566&&ax<98&&(Math.abs(y-521)<4||y<489||y>559||(ax+12)%24<5))return G;
    return W_;
  }
  public static void skull(VertexConsumer buf,Matrix4f m,float hp,Module mod){
    float s=.0065f*mod.scale;
    for(int j=0;j<H;j++){
      for(int i=0;i<W;){
        int c=pixel(124+(i+.5)*466/W,10+(j+.5)*630/H,hp), k=i+1;
        while(k<W&&pixel(124+(k+.5)*466/W,10+(j+.5)*630/H,hp)==c)k++;
        if(c!=0){
          float x=(i-W/2f)*s,x2=(k-W/2f)*s,y=(H/2f-j-1)*s;
          v(buf,m,x,y,c);v(buf,m,x2,y,c);v(buf,m,x2,y+s,c);v(buf,m,x,y+s,c);
        }
        i=k;
      }
    }
  }
  static void v(VertexConsumer b,Matrix4f m,float x,float y,int c){b.vertex(m,x,y,.75f).color(c);}
}
