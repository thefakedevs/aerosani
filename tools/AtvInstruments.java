// Run from the repository root with Java 21: java tools/AtvInstruments.java
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import javax.imageio.ImageIO;

class AtvInstruments {
    static final Path ROOT = Path.of("src/main/resources/assets/aerosani/textures");
    static final BufferedImage ATLAS = new BufferedImage(160, 96, BufferedImage.TYPE_INT_ARGB);
    static final Graphics2D g = ATLAS.createGraphics();
    static final int PAPER = 0xdcdcc7, BLACK = 0x182122, LCD = 0xb5ca9e, INK = 0x1e3324;
    static final String SYMBOLS = "0123456789NDRKMH/";
    static final String[] FONT = {
        "6999996","2622227","691268f","e11611e","26aaf22","f88e11e","688e996","f112244",
        "6996996","6997116","9ddbb99","e99999e","e99ea99","99aca99","9ff9999","999f999","1122448"
    };

    static void color(int rgb) { g.setColor(new Color(rgb)); }
    static void glyph(int x, int y, char c, int ink) {
        color(ink);
        String shape = FONT[SYMBOLS.indexOf(c)];
        for (int j = 0; j < shape.length(); j++) {
            int mask = Character.digit(shape.charAt(j), 16);
            for (int i = 0; i < 4; i++) if ((mask & (8 >> i)) != 0) g.fillRect(x + i, y + j, 1, 1);
        }
    }

    static int polar(double angle, double radius, boolean vertical) {
        return (int)Math.round(31.5 + radius * (vertical ? -Math.cos(angle) : Math.sin(angle)));
    }

    public static void main(String[] args) throws Exception {
        color(BLACK); g.fillRect(0,0,64,64);
        color(0x535e5b); g.fillOval(0,0,64,64);
        color(0x141c20); g.fillOval(2,2,60,60);
        for (int i = 0; i <= 24; i++) {
            double a = Math.toRadians(-135 + i * 11.25);
            int r = i % 3 == 0 ? 22 : 25;
            color(i > 19 ? 0xff613a : PAPER);
            g.drawLine(polar(a,28,false),polar(a,28,true),polar(a,r,false),polar(a,r,true));
            if (i % 6 == 0) glyph(polar(a,16,false)-2,polar(a,16,true)-3,(char)('0'+i/3),PAPER);
        }
        color(0x8caa93); g.fillRoundRect(22,45,20,11,3,3);
        color(BLACK); g.fillRect(72,0,72,36);
        color(0x647b61); g.fillRoundRect(73,1,70,34,6,6);
        color(LCD); g.fillRoundRect(74,2,68,32,5,5);
        color(INK); g.fillRect(78,11,60,1);
        for (int i = 0; i < 15; i++) {
            color(0x8c9f80); g.fillRect(78+4*i,5,3,4);
            color(INK); g.fillRect(78+4*i,42,3,4);
        }
        glyph(123,15,'K',INK);
        glyph(129,15,'M',INK);
        glyph(129,24,'/',INK);
        glyph(135,24,'H',INK);
        for (int i = 0; i < 13; i++) glyph(i*8+1,69,SYMBOLS.charAt(i),INK);
        color(0xffffff); g.fillRect(150,0,8,8);
        color(0xff542e); g.fillPolygon(new int[]{113,115,117,117,113}, new int[]{64,64,85,94,94}, 5);
        color(0xf4ddae); g.fillOval(111,86,8,8);
        color(0x442f25); g.fillOval(113,88,4,4);
        color(0xe4c488); g.fillRoundRect(0,80,28,14,4,4);
        color(0xffedb5); g.fillRect(1,81,26,12);
        color(0xfff9d5); g.fillRect(2,82,24,10);
        color(0xffebc3);
        for (int x=4;x<27;x+=5) g.fillRect(x,82,1,10);
        color(0xfffef3); g.fillRect(5,84,18,6);
        color(0xd2241d); g.fillRect(32,80,24,6);
        color(0xff5142); g.fillRect(33,81,22,4);
        color(0xff9b71);
        for (int x=34;x<55;x+=3) g.fillRect(x,82,2,2);
        g.dispose();
        ImageIO.write(ATLAS,"png",ROOT.resolve("bedrock/vehicle/atv_panel.png").toFile());

        BufferedImage icon = new BufferedImage(256,64,BufferedImage.TYPE_INT_ARGB);
        Graphics2D stamp = icon.createGraphics();
        String[] pixels = {"     ##          ", "      #      #   ", "      ##     #   ",
                           " ########## #### ", "####   ####  ### ", " ## ###########  ",
                           " ###  ##### ###  ", " ###        ###  "};
        stamp.setColor(Color.WHITE);
        for (int y=0;y<8;y++) for (int x=0;x<pixels[y].length();x++)
            if (pixels[y].charAt(x)=='#') stamp.fillRect(60+x*8,y*8,8,8);
        stamp.dispose();
        ImageIO.write(icon,"png",ROOT.resolve("vehicle_icon/atv_4x4_icon.png").toFile());
    }
}
