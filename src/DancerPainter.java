import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Draws one dancer in Armenian taraz. A dancer is drawn in two parts, the body and
 * the head, because the arms have to be painted between them.
 * All coordinates are relative to (cx, y): the middle of the dancer and the top of the head.
 */
public class DancerPainter {
  public static final Color SKIN = new Color(0xEDBE9A);
  private static final Color SKIN_LINE = new Color(0xB07C5C);
  private static final Color HAIR = new Color(0x2B1B17);
  private static final Color CREAM = new Color(0xF5E8CC);
  private static final Color NAVY = new Color(0x1B2540);
  private static final Color RED = new Color(0xB8141F);
  private static final Color DARK_RED = new Color(0x7C0D15);
  private static final Color SILVER = new Color(0xC9CCD3);
  private static final Color SHOE = new Color(0x4A2C1A);
  public static final Color GHOST = new Color(0xC4BEB5);
  private static final Color GHOST_LINE = new Color(0x8F8A83);
  private static final Color[] DRESS = {RED, new Color(0x8E1B4A), new Color(0x1F6B50), new Color(0x2B3F8C)};
  private static final Color[] VEST = {NAVY, new Color(0x6B3A1E), new Color(0x2E2E2E), new Color(0x1F5A4A)};

  /** Returns the colour of the dancer's sleeves (the arms are the links of the list). */
  public static Color sleeve(Dancer d) {
    if (d == null) return GHOST;
    if (d.isWoman()) return DRESS[d.getStyle() % DRESS.length];
    return CREAM;
  }

  /** Paints everything below the head. A null dancer is painted as a grey figure. */
  public static void paintBody(Graphics2D g0, double cx, double y, Dancer d) {
    Graphics2D g = (Graphics2D) g0.create();
    g.translate(cx, y);
    if (d == null)
      ghostBody(g);
    else if (d.isWoman())
      womanBody(g, DRESS[d.getStyle() % DRESS.length]);
    else
      manBody(g, VEST[d.getStyle() % VEST.length]);
    g.dispose();
  }

  /** Paints the head with its headwear. A null dancer gets a grey head without a face. */
  public static void paintHead(Graphics2D g0, double cx, double y, Dancer d) {
    Graphics2D g = (Graphics2D) g0.create();
    g.translate(cx, y);
    if (d == null)
      ghostHead(g);
    else if (d.isWoman())
      womanHead(g, DRESS[d.getStyle() % DRESS.length]);
    else
      manHead(g);
    g.dispose();
  }

  // ---------------- the woman ----------------
  private static void womanBody(Graphics2D g, Color dress) {
    Color dark = dress.darker();
    g.setColor(HAIR);                                       // long hair falling on one side
    g.fill(path(12, 30, 31, 62, 27, 112, 16, 96));
    g.setColor(Color.WHITE);                                // the veil behind the head
    g.fill(new Ellipse2D.Double(-30, 3, 60, 64));
    g.fill(path(-29, 40, -27, 80, -6, 60));
    g.setColor(new Color(0xD8D2C4));
    g.setStroke(new BasicStroke(1f));
    g.draw(new Ellipse2D.Double(-30, 3, 60, 64));
    g.setColor(SHOE);
    g.fill(new Ellipse2D.Double(-17, 156, 14, 8));
    g.fill(new Ellipse2D.Double(3, 156, 14, 8));
    Path2D robe = path(-21, 58, 21, 58, 33, 158, -33, 158);
    g.setColor(dress);
    g.fill(robe);
    g.setColor(CREAM);                                      // the light panel in the middle
    g.fill(path(-5, 58, 5, 58, 13, 158, -13, 158));
    g.setColor(dark);
    g.setStroke(new BasicStroke(1.6f));
    g.draw(path(-8, 58, -17, 158));
    g.draw(path(8, 58, 17, 158));
    g.setColor(CREAM);                                      // trim along the hem
    g.fill(path(-32, 149, 32, 149, 33, 158, -33, 158));
    for (int x = -26; x <= 26; x += 9)
      diamond(g, x, 153.5, 2.5, dress);
    diamond(g, 0, 76, 4, NAVY);                             // ornaments of the panel
    diamond(g, 0, 121, 7, NAVY);
    diamond(g, 0, 121, 3, RED);
    diamond(g, 0, 138, 3.5, RED);
    g.setColor(RED);
    g.setStroke(new BasicStroke(1.2f));
    g.draw(path(-9, 131, -4.5, 127, 0, 131, 4.5, 127, 9, 131));
    g.setColor(dark);
    g.setStroke(new BasicStroke(1.2f));
    g.draw(robe);
    g.setColor(SILVER);                                     // the silver belt
    g.fill(new RoundRectangle2D.Double(-27, 96, 54, 7, 4, 4));
    g.setColor(new Color(0x7D828C));
    g.draw(new RoundRectangle2D.Double(-27, 96, 54, 7, 4, 4));
    for (int x = -22; x <= 22; x += 6) {
      g.fill(new Ellipse2D.Double(x - 1, 98.5, 2, 2));
      g.fill(new Ellipse2D.Double(x - 1, 104, 2, 3));
    }
  }

  private static void womanHead(Graphics2D g, Color dress) {
    Ellipse2D face = new Ellipse2D.Double(-25, 7, 50, 50);
    g.setColor(SKIN);
    g.fill(face);
    g.setColor(HAIR);                                       // fringe
    g.fill(clip(face, -25, 7, 50, 19));
    g.setColor(SKIN);
    g.fill(new Ellipse2D.Double(-9, 20, 18, 12));
    Ellipse2D capShape = new Ellipse2D.Double(-26.5, 5.5, 53, 53);
    g.setColor(dress);                                      // the cap
    g.fill(clip(capShape, -27, 5, 54, 13));
    g.setColor(NAVY);                                       // the band with silver coins
    g.fill(clip(capShape, -27, 16, 54, 5));
    g.setColor(SILVER);
    for (int x = -18; x <= 18; x += 6)
      g.fill(new Ellipse2D.Double(x - 1.5, 20, 3, 4));
    g.setColor(SKIN_LINE);
    g.setStroke(new BasicStroke(0.8f));
    g.draw(clip(face, -25, 22, 50, 40));
    face(g);
  }

  // ---------------- the man ----------------
  private static void manBody(Graphics2D g, Color vest) {
    g.setColor(RED);                                        // the tail of the headband
    g.fill(path(17, 16, 29, 20, 37, 58, 29, 66, 25, 42));
    g.setColor(DARK_RED);
    g.fill(path(24, 30, 29, 66, 25, 42));
    g.setColor(SHOE);
    g.fill(new RoundRectangle2D.Double(-21, 156, 19, 9, 7, 7));
    g.fill(new RoundRectangle2D.Double(2, 156, 19, 9, 7, 7));
    g.setColor(NAVY);                                       // trousers with a decorated side stripe
    g.fill(new Rectangle2D.Double(-18, 116, 16, 43));
    g.fill(new Rectangle2D.Double(2, 116, 16, 43));
    g.setColor(CREAM);
    g.fill(new Rectangle2D.Double(-18, 122, 4.5, 37));
    g.fill(new Rectangle2D.Double(13.5, 122, 4.5, 37));
    for (int yy = 128; yy <= 154; yy += 8) {
      diamond(g, -15.7, yy, 1.8, RED);
      diamond(g, 15.7, yy, 1.8, RED);
    }
    g.setColor(CREAM);                                      // the shirt
    g.fill(new RoundRectangle2D.Double(-22, 58, 44, 60, 12, 12));
    g.setColor(new Color(0x8A6A3C));
    for (int yy = 68; yy <= 100; yy += 10)
      g.fill(new Ellipse2D.Double(-1.5, yy, 3, 3));
    g.setColor(vest);                                       // the open vest
    g.fill(path(-22, 62, -18, 58, -7, 58, -4, 112, -22, 112));
    g.fill(path(22, 62, 18, 58, 7, 58, 4, 112, 22, 112));
    g.setColor(CREAM);
    g.fill(path(-11, 58, -7, 58, -4, 112, -9, 112));
    g.fill(path(11, 58, 7, 58, 4, 112, 9, 112));
    for (int yy = 66; yy <= 106; yy += 10) {
      diamond(g, -8 + (yy - 58) * 0.03, yy, 1.8, RED);
      diamond(g, 8 - (yy - 58) * 0.03, yy, 1.8, RED);
    }
    g.setColor(RED);                                        // the sash
    g.fill(new RoundRectangle2D.Double(-23, 108, 46, 12, 4, 4));
    g.setColor(DARK_RED);
    g.fill(path(4, 120, 16, 120, 15, 147, 6, 142));
    g.setStroke(new BasicStroke(1f));
    g.draw(path(-23, 114, 23, 114));
  }

  private static void manHead(Graphics2D g) {
    Ellipse2D face = new Ellipse2D.Double(-25, 7, 50, 50);
    g.setColor(SKIN);
    g.fill(new Ellipse2D.Double(-29, 28, 8, 11));           // ears
    g.fill(new Ellipse2D.Double(21, 28, 8, 11));
    g.fill(face);
    g.setColor(HAIR);
    g.fill(new Ellipse2D.Double(-24, 2, 48, 24));
    g.fill(clip(face, -25, 7, 50, 18));
    g.fill(path(-14, 24, -6, 30, 0, 24));                   // a lock of hair on the forehead
    Ellipse2D band = new Ellipse2D.Double(-26.5, 5.5, 53, 53);
    g.setColor(RED);                                        // the headband
    g.fill(clip(band, -27, 11, 54, 11));
    g.setColor(DARK_RED);
    g.fill(clip(band, -27, 19.5, 54, 2.5));
    g.setColor(SKIN_LINE);
    g.setStroke(new BasicStroke(0.8f));
    g.draw(clip(face, -25, 24, 50, 40));
    face(g);
  }

  // ---------------- the grey figure (a node without an element) ----------------
  private static void ghostBody(Graphics2D g) {
    Path2D body = path(-20, 58, 20, 58, 27, 158, -27, 158);
    g.setColor(GHOST);
    g.fill(body);
    g.fill(new Ellipse2D.Double(-17, 156, 14, 8));
    g.fill(new Ellipse2D.Double(3, 156, 14, 8));
    g.setColor(GHOST_LINE);
    g.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[] {5f, 4f}, 0f));
    g.draw(body);
  }

  private static void ghostHead(Graphics2D g) {
    Ellipse2D head = new Ellipse2D.Double(-25, 7, 50, 50);
    g.setColor(GHOST);
    g.fill(head);
    g.setColor(GHOST_LINE);
    g.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[] {5f, 4f}, 0f));
    g.draw(head);
  }

  // ---------------- small helpers ----------------
  /** Smiling face with closed eyes, the same for everybody. */
  private static void face(Graphics2D g) {
    g.setColor(new Color(226, 120, 110, 110));
    g.fill(new Ellipse2D.Double(-19, 38, 9, 6));
    g.fill(new Ellipse2D.Double(10, 38, 9, 6));
    g.setColor(HAIR);
    g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
    g.drawArc(-16, 32, 10, 9, 20, 140);
    g.drawArc(6, 32, 10, 9, 20, 140);
    g.setColor(new Color(0xA8323A));
    g.drawArc(-6, 38, 12, 9, 205, 130);
  }

  /** Builds a closed polygon (or an open line, for two points) from x, y pairs. */
  private static Path2D path(double... xy) {
    Path2D p = new Path2D.Double();
    p.moveTo(xy[0], xy[1]);
    for (int j = 2; j < xy.length; j += 2)
      p.lineTo(xy[j], xy[j + 1]);
    if (xy.length > 4)
      p.closePath();
    return p;
  }

  /** Returns the part of the ellipse that lies inside the given rectangle. */
  private static Area clip(Ellipse2D e, double x, double y, double w, double h) {
    Area a = new Area(e);
    a.intersect(new Area(new Rectangle2D.Double(x, y, w, h)));
    return a;
  }

  private static void diamond(Graphics2D g, double cx, double cy, double r, Color c) {
    g.setColor(c);
    g.fill(path(cx, cy - r, cx + r, cy, cx, cy + r, cx - r, cy));
  }
}
