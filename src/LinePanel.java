import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.QuadCurve2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * The stage. It draws one Step of the list as a line of Kochari dancers:
 *   - every node is a dancer, and its element decides the name and the costume;
 *   - the arm on the right is the node's next reference, the arm on the left is its prev;
 *     the hand rests on the shoulder of the node that the reference points to;
 *   - a node with a null element (header, trailer, removed node) is a grey figure;
 *   - a node that is not linked from both sides stands one step forward;
 *   - a removed node (both references null) waits in the bottom row.
 * Dancers and hands glide to their new places, so a changed reference is seen as a moving arm.
 */
public class LinePanel extends JPanel {
  /** Tells the application which dancer was clicked. */
  public interface ClickListener {
    void clicked(Position<Dancer> p);
  }

  //---------------- nested Sprite class ----------------
  /** Where one dancer is drawn right now, and where it is going. */
  private static class Sprite {
    double x, y;                                  // current place (middle, top of the head)
    double targetX, targetY;                      // place it is moving to
    double nextX, nextY;                          // current place of the hand of the next arm
    double prevX, prevY;                          // current place of the hand of the prev arm
    float alpha = 0f;                             // 0 = invisible, 1 = fully drawn
    String lastName = "";                         // remembered for removed dancers
  } //----------- end of nested Sprite class -----------

  private static final int SPACING = 122;         // distance between two neighbours
  private static final int MARGIN = 95;           // free space at the two ends of the line
  private static final int LINE_Y = 205;          // top of the heads of the dancers in the line
  private static final int FORWARD = 78;          // how far a half linked dancer steps forward
  private static final int GONE_Y = LINE_Y + 318; // top of the heads in the bottom row
  private static final int SCENE_HEIGHT = GONE_Y + 222;
  private static final Color GOLD = new Color(0xF2B21B);
  private static final Color INK = new Color(0x2A2320);

  private Map<Position<Dancer>, Sprite> sprites = new LinkedHashMap<>();
  private Step<Dancer> step = null;               // the picture being shown
  private Step<Dancer> previous = null;           // the picture before it (to find what changed)
  private Position<Dancer> selected = null;       // the position the user calls p
  private boolean labels = true;                  // write next / prev next to the arms
  private int sceneWidth = 600;
  private double scale = 1;
  private double offsetX = 0;
  private double offsetY = 0;
  private ClickListener listener = null;

  public LinePanel() {
    setBackground(new Color(0xFFF6E3));
    addMouseListener(new MouseAdapter() {
      public void mousePressed(MouseEvent e) {
        Position<Dancer> hit = find(e.getX() / scale - offsetX, e.getY() / scale - offsetY);
        if (hit != null && listener != null)
          listener.clicked(hit);
      }
    });
    new Timer(16, e -> { advance(); repaint(); }).start();   // about 60 small moves per second
  }

  public void setClickListener(ClickListener l) { listener = l; }
  public void setLabels(boolean b) { labels = b; repaint(); }

  /** Shows the given step; before is the step shown just before it in the operation. */
  public void show(Step<Dancer> now, Step<Dancer> before, Position<Dancer> p) {
    step = now;
    previous = before;
    selected = p;
    arrange();
    repaint();
  }

  /** Jumps to the end of all movements (used when steps are skipped). */
  public void settle() {
    for (int j = 0; j < 300; j++)
      advance();
    repaint();
  }

  // ---------------- deciding where everybody stands ----------------
  /** Follows next (or prev) references inside the picture, starting from a sentinel. */
  private List<Position<Dancer>> chain(String startRole, boolean forward) {
    List<Position<Dancer>> result = new ArrayList<>();
    Step.NodeView<Dancer> walk = step.findRole(startRole);
    while (walk != null && !result.contains(walk.position)) {
      result.add(walk.position);
      Position<Dancer> following = forward ? walk.next : walk.prev;
      walk = (following == null) ? null : step.find(following);
    }
    return result;
  }

  /** Computes the target place of every dancer in the current step. */
  private void arrange() {
    List<Position<Dancer>> fromHeader = chain("header", true);
    List<Position<Dancer>> fromTrailer = chain("trailer", false);
    List<Position<Dancer>> order = new ArrayList<>(fromHeader);   // left to right order
    List<Position<Dancer>> gone = new ArrayList<>();              // removed nodes
    for (Step.NodeView<Dancer> v : step.nodes) {
      if (order.contains(v.position)) continue;
      if (v.prev == null && v.next == null)
        gone.add(v.position);
      else if (v.prev != null && order.contains(v.prev))
        order.add(order.indexOf(v.prev) + 1, v.position);         // stands after its prev
      else if (v.next != null && order.contains(v.next))
        order.add(order.indexOf(v.next), v.position);             // or before its next
      else
        order.add(v.position);
    }
    sceneWidth = 2 * MARGIN + (Math.max(4, Math.max(order.size(), gone.size())) - 1) * SPACING;
    boolean first = sprites.isEmpty();
    Map<Position<Dancer>, Sprite> updated = new LinkedHashMap<>();
    for (int j = 0; j < order.size(); j++) {
      Position<Dancer> p = order.get(j);
      boolean linked = fromHeader.contains(p) && fromTrailer.contains(p);
      place(updated, p, MARGIN + j * SPACING, LINE_Y + (linked ? 0 : FORWARD), first);
    }
    for (int j = 0; j < gone.size(); j++)
      place(updated, gone.get(j), MARGIN + j * SPACING, GONE_Y, first);
    sprites = updated;                                            // forgets nodes that are not in the picture
  }

  private void place(Map<Position<Dancer>, Sprite> updated, Position<Dancer> p, double x, double y, boolean first) {
    Sprite s = sprites.get(p);
    if (s == null) {                                              // a new dancer walks in from below
      s = new Sprite();
      s.x = x;
      s.y = first ? y : y + 110;
      s.alpha = first ? 1f : 0f;
      s.nextX = s.x + 30;
      s.prevX = s.x - 30;
      s.nextY = s.prevY = s.y + 118;
    }
    s.targetX = x;
    s.targetY = y;
    Dancer d = step.find(p).element;
    if (d != null)
      s.lastName = d.getName();
    updated.put(p, s);
  }

  /** Moves every dancer and every hand a little closer to where it should be. */
  private void advance() {
    if (step == null) return;
    for (Map.Entry<Position<Dancer>, Sprite> entry : sprites.entrySet()) {
      Sprite s = entry.getValue();
      s.x += (s.targetX - s.x) * 0.16;
      s.y += (s.targetY - s.y) * 0.16;
      s.alpha = Math.min(1f, s.alpha + 0.07f);
    }
    for (Map.Entry<Position<Dancer>, Sprite> entry : sprites.entrySet()) {
      Sprite s = entry.getValue();
      Step.NodeView<Dancer> v = step.find(entry.getKey());
      double[] hand = handTarget(s, v.next, true);
      s.nextX += (hand[0] - s.nextX) * 0.2;
      s.nextY += (hand[1] - s.nextY) * 0.2;
      hand = handTarget(s, v.prev, false);
      s.prevX += (hand[0] - s.prevX) * 0.2;
      s.prevY += (hand[1] - s.prevY) * 0.2;
    }
  }

  /** Returns where the hand of an arm should rest: on the target's shoulder, or down if null. */
  private double[] handTarget(Sprite owner, Position<Dancer> target, boolean isNext) {
    Sprite t = (target == null) ? null : sprites.get(target);
    if (t == null)
      return new double[] {owner.x + (isNext ? 31 : -31), owner.y + 116};
    double side = (t.x >= owner.x) ? -1 : 1;                      // the shoulder nearer to the owner
    return new double[] {t.x + side * 18, t.y + (isNext ? 60 : 70)};
  }

  /** Returns the dancer drawn at the given point of the scene (or null). */
  private Position<Dancer> find(double x, double y) {
    for (Map.Entry<Position<Dancer>, Sprite> entry : sprites.entrySet()) {
      Sprite s = entry.getValue();
      if (Math.abs(x - s.x) <= 36 && y >= s.y - 4 && y <= s.y + 196)
        return entry.getKey();
    }
    return null;
  }

  // ---------------- painting ----------------
  @Override
  protected void paintComponent(Graphics g0) {
    super.paintComponent(g0);
    Graphics2D g = (Graphics2D) g0.create();
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    int w = getWidth(), h = getHeight();
    g.setPaint(new GradientPaint(0, 0, new Color(0x9FD3F2), 0, h * 0.55f, new Color(0xFDF4DD)));   // the sky
    g.fillRect(0, 0, w, h);
    if (step == null) { g.dispose(); return; }

    scale = Math.min(1.25, Math.min(w / (double) sceneWidth, h / (double) SCENE_HEIGHT));
    offsetX = (w / scale - sceneWidth) / 2;
    offsetY = Math.max(0, (h / scale - SCENE_HEIGHT) / 2);          // keeps the scene in the middle
    g.scale(scale, scale);
    g.translate(offsetX, offsetY);
    paintStage(g);

    for (Map.Entry<Position<Dancer>, Sprite> entry : sprites.entrySet()) {     // 1: bodies
      Sprite s = entry.getValue();
      Step.NodeView<Dancer> v = step.find(entry.getKey());
      g.setComposite(AlphaComposite.SrcOver.derive(s.alpha));
      if (entry.getKey() == selected) {
        g.setColor(new Color(242, 178, 27, 150));
        g.fill(new Ellipse2D.Double(s.x - 40, s.y + 148, 80, 26));
        g.setColor(GOLD.darker());
        g.setStroke(new BasicStroke(2f));
        g.draw(new Ellipse2D.Double(s.x - 40, s.y + 148, 80, 26));
      } else {
        g.setColor(new Color(90, 60, 20, 45));
        g.fill(new Ellipse2D.Double(s.x - 30, s.y + 154, 60, 14));
      }
      DancerPainter.paintBody(g, s.x, s.y, v.element);
    }
    g.setComposite(AlphaComposite.SrcOver);
    for (Map.Entry<Position<Dancer>, Sprite> entry : sprites.entrySet())       // 2: arms
      paintArms(g, entry.getKey(), entry.getValue());
    for (Map.Entry<Position<Dancer>, Sprite> entry : sprites.entrySet()) {     // 3: heads and texts
      Sprite s = entry.getValue();
      Step.NodeView<Dancer> v = step.find(entry.getKey());
      g.setComposite(AlphaComposite.SrcOver.derive(s.alpha));
      DancerPainter.paintHead(g, s.x, s.y, v.element);
      paintTexts(g, entry.getKey(), s, v);
    }
    g.dispose();
  }

  /** Paints the landscape: sun, clouds, Mount Ararat, hills, trees, the meadow and the bottom row. */
  private void paintStage(Graphics2D g) {
    double ground = LINE_Y + 150;                                  // where the meadow begins
    double mid = sceneWidth / 2.0;
    Random random = new Random(7);                                 // same "random" landscape every time

    g.setColor(new Color(255, 236, 150, 70));                      // the sun with a soft glow
    g.fill(new Ellipse2D.Double(mid - 520, 8, 130, 130));
    g.setColor(new Color(0xFFE48A));
    g.fill(new Ellipse2D.Double(mid - 490, 38, 70, 70));
    cloud(g, mid - 300, 60, 1.0);
    cloud(g, mid + 330, 42, 1.25);
    cloud(g, mid + 30, 22, 0.8);
    cloud(g, mid - 720, 95, 1.1);
    cloud(g, mid + 700, 100, 0.9);

    Path2D sis = mountain(mid - 250, ground, 215, 165);            // Little Ararat (Sis)
    Path2D masis = mountain(mid + 95, ground, 370, 285);           // Great Ararat (Masis)
    g.setPaint(new GradientPaint(0, (float) ground - 165, new Color(0x7FA3D1), 0, (float) ground, new Color(0xC5D9EE)));
    g.fill(sis);
    g.setPaint(new GradientPaint(0, (float) ground - 285, new Color(0x5F88C0), 0, (float) ground, new Color(0xC5D9EE)));
    g.fill(masis);
    java.awt.Shape all = g.getClip();                              // snow on the two peaks
    g.setColor(new Color(0xFDFEFF));
    g.clip(snowLine(mid - 250, ground - 118, 70));
    g.fill(sis);
    g.setClip(all);
    g.clip(snowLine(mid + 95, ground - 195, 130));
    g.fill(masis);
    g.setClip(all);

    g.setColor(new Color(0xA9CC8B));                               // far hills
    g.fill(hills(ground - 34, 26, 260, 0.6));
    for (int j = -9; j <= 9; j++)                                   // trees along the far hills
      tree(g, mid + j * 118 + random.nextInt(50), ground - 30 - random.nextInt(8), 0.75, j % 3 == 0);
    g.setColor(new Color(0x93BF72));                               // near hills
    g.fill(hills(ground - 12, 14, 190, 2.1));
    for (int j = -7; j <= 7; j++)
      tree(g, mid + j * 170 + 61 + random.nextInt(40), ground - 6 - random.nextInt(6), 1.0, j % 2 == 0);

    g.setPaint(new GradientPaint(0, (float) ground, new Color(0xA5D07E), 0, (float) ground + 116, new Color(0x86BC62)));
    g.fill(new Rectangle2D.Double(-4000, ground, 8000, 116));       // the meadow where the line dances
    Color[] petals = {new Color(0xD8262E), new Color(0xFFD23F), Color.WHITE, new Color(0xD8262E)};
    for (int j = 0; j < 260; j++) {                                // grass and flowers
      double x = mid - 1300 + random.nextInt(2600);
      double y = ground + 6 + random.nextInt(106);
      if (j % 2 == 0) {
        g.setColor(new Color(0x6FA650));
        g.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new QuadCurve2D.Double(x, y, x - 1, y - 5, x - 3, y - 8));
        g.draw(new QuadCurve2D.Double(x, y, x + 1, y - 6, x + 3, y - 8));
      } else {
        g.setColor(petals[j % 4]);
        g.fill(new Ellipse2D.Double(x - 2.5, y - 2.5, 5, 5));
        g.setColor(new Color(0x7A4B12));
        g.fill(new Ellipse2D.Double(x - 0.9, y - 0.9, 1.8, 1.8));
      }
    }

    g.setColor(new Color(0xDDD2BC));                               // where removed dancers wait
    g.fill(new Rectangle2D.Double(-4000, GONE_Y - 52, 8000, 4000));
    g.setColor(new Color(0x7A9B5A));
    g.fill(new Rectangle2D.Double(-4000, GONE_Y - 52, 8000, 3));
    g.setColor(new Color(0x5E554B));
    g.setFont(new Font("SansSerif", Font.BOLD, 14));
    g.drawString("Left the dance: removed nodes. Their positions are invalid (next == null).",
        (float) (MARGIN - 60), GONE_Y - 28);
  }

  private Path2D mountain(double cx, double base, double halfWidth, double height) {
    Path2D p = new Path2D.Double();
    p.moveTo(cx - halfWidth, base);
    p.curveTo(cx - halfWidth * 0.55, base - height * 0.25, cx - halfWidth * 0.18, base - height, cx, base - height);
    p.curveTo(cx + halfWidth * 0.18, base - height, cx + halfWidth * 0.55, base - height * 0.25, cx + halfWidth, base);
    p.closePath();
    return p;
  }

  /** The uneven lower edge of the snow: everything above this zigzag line. */
  private Path2D snowLine(double cx, double y, double halfWidth) {
    Path2D p = new Path2D.Double();
    p.moveTo(cx - halfWidth, y - 400);
    p.lineTo(cx - halfWidth, y + 6);
    for (int j = 1; j <= 8; j++)
      p.lineTo(cx - halfWidth + j * halfWidth / 4, y + (j % 2 == 0 ? 6 : -12) + (j % 3) * 5);
    p.lineTo(cx + halfWidth, y - 400);
    p.closePath();
    return p;
  }

  /** A row of soft green hills across the whole picture. */
  private Path2D hills(double y, double height, double length, double shift) {
    Path2D p = new Path2D.Double();
    p.moveTo(-4000, y + 200);
    for (int x = -4000; x <= 4000; x += 20)
      p.lineTo(x, y - height * Math.sin(x / length + shift));
    p.lineTo(4000, y + 200);
    p.closePath();
    return p;
  }

  private void cloud(Graphics2D g, double x, double y, double size) {
    g.setColor(new Color(255, 255, 255, 215));
    g.fill(new Ellipse2D.Double(x, y + 12 * size, 70 * size, 26 * size));
    g.fill(new Ellipse2D.Double(x + 14 * size, y, 40 * size, 34 * size));
    g.fill(new Ellipse2D.Double(x + 40 * size, y + 8 * size, 56 * size, 30 * size));
  }

  /** A tree standing at (x, y): a tall poplar or a round apricot tree. */
  private void tree(Graphics2D g, double x, double y, double size, boolean poplar) {
    g.setColor(new Color(0x7A5230));
    g.fill(new Rectangle2D.Double(x - 2 * size, y - 16 * size, 4 * size, 18 * size));
    if (poplar) {
      g.setColor(new Color(0x4F8F4A));
      g.fill(new Ellipse2D.Double(x - 9 * size, y - 70 * size, 18 * size, 60 * size));
      g.setColor(new Color(0x64A65C));
      g.fill(new Ellipse2D.Double(x - 8 * size, y - 68 * size, 10 * size, 50 * size));
    } else {
      g.setColor(new Color(0x5C9C4E));
      g.fill(new Ellipse2D.Double(x - 19 * size, y - 44 * size, 38 * size, 32 * size));
      g.setColor(new Color(0x74B463));
      g.fill(new Ellipse2D.Double(x - 16 * size, y - 43 * size, 24 * size, 20 * size));
      g.setColor(new Color(0xF2A03D));                               // apricots
      g.fill(new Ellipse2D.Double(x - 8 * size, y - 30 * size, 4 * size, 4 * size));
      g.fill(new Ellipse2D.Double(x + 5 * size, y - 36 * size, 4 * size, 4 * size));
      g.fill(new Ellipse2D.Double(x + 1 * size, y - 23 * size, 4 * size, 4 * size));
    }
  }

  /** Paints the two arms of one dancer: next on the right, prev on the left. */
  private void paintArms(Graphics2D g, Position<Dancer> p, Sprite s) {
    Step.NodeView<Dancer> v = step.find(p);
    Step.NodeView<Dancer> old = (previous == null) ? null : previous.find(p);
    boolean isNew = (previous != null && old == null);
    boolean nextChanged = isNew || (old != null && old.next != v.next);
    boolean prevChanged = isNew || (old != null && old.prev != v.prev);
    Color sleeve = DancerPainter.sleeve(v.element);
    g.setComposite(AlphaComposite.SrcOver.derive(s.alpha));
    if (!"header".equals(v.role) || v.prev != null)
      paintArm(g, s.x - 20, s.y + 70, s.prevX, s.prevY, 15, sleeve, prevChanged, v.prev == null, "prev");
    if (!"trailer".equals(v.role) || v.next != null)
      paintArm(g, s.x + 20, s.y + 64, s.nextX, s.nextY, -15, sleeve, nextChanged, v.next == null, "next");
    if ("header".equals(v.role))                                   // a sentinel has one reference that is always null
      paintArm(g, s.x - 20, s.y + 70, s.prevX, s.prevY, 0, sleeve, false, true, "prev");
    if ("trailer".equals(v.role))
      paintArm(g, s.x + 20, s.y + 64, s.nextX, s.nextY, 0, sleeve, false, true, "next");
  }

  private void paintArm(Graphics2D g, double fromX, double fromY, double handX, double handY, double bend,
                        Color sleeve, boolean changed, boolean isNull, String name) {
    if (isNull) bend = 0;
    double midX = (fromX + handX) / 2, midY = (fromY + handY) / 2 + bend;
    QuadCurve2D arm = new QuadCurve2D.Double(fromX, fromY, midX, midY + bend, handX, handY);
    if (changed) {                                                 // glow around a reference that has just changed
      g.setColor(new Color(242, 178, 27, 190));
      g.setStroke(new BasicStroke(21f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
      g.draw(arm);
    }
    g.setColor(sleeve.darker().darker());
    g.setStroke(new BasicStroke(11.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
    g.draw(arm);
    g.setColor(sleeve);
    g.setStroke(new BasicStroke(9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
    g.draw(arm);
    g.setColor(sleeve == DancerPainter.GHOST ? DancerPainter.GHOST : DancerPainter.SKIN);
    g.fill(new Ellipse2D.Double(handX - 6.5, handY - 6.5, 13, 13));
    g.setColor(new Color(0, 0, 0, 90));
    g.setStroke(new BasicStroke(1f));
    g.draw(new Ellipse2D.Double(handX - 6.5, handY - 6.5, 13, 13));
    if (labels || changed) {
      String text = isNull ? name + " = null" : name;
      g.setFont(new Font("SansSerif", changed ? Font.BOLD : Font.PLAIN, 11));
      g.setColor(changed ? new Color(0x8A5A00) : new Color(0x3F3A36));
      FontMetrics fm = g.getFontMetrics();
      float tx = (float) (isNull ? handX - fm.stringWidth(text) / 2.0 : midX - fm.stringWidth(text) / 2.0);
      float ty = (float) (isNull ? handY + 19 : midY + (bend < 0 ? -9 : 17));
      g.drawString(text, tx, ty);
    }
  }

  /** Paints the name under the dancer and the variable names above the head. */
  private void paintTexts(Graphics2D g, Position<Dancer> p, Sprite s, Step.NodeView<Dancer> v) {
    String title, small = null;
    if (v.role != null) {
      title = v.role;
      small = "sentinel, element = null";
    } else if (v.element != null) {
      title = v.element.getName();
    } else {
      title = "invalid";
      small = "was " + s.lastName;
    }
    Step.NodeView<Dancer> old = (previous == null) ? null : previous.find(p);
    boolean elementChanged = old != null && old.element != v.element && v.element != null;
    g.setFont(new Font("SansSerif", v.element != null ? Font.BOLD : Font.ITALIC, 15));
    FontMetrics fm = g.getFontMetrics();
    int width = fm.stringWidth(title);
    if (elementChanged) {
      g.setColor(GOLD);
      g.fill(new RoundRectangle2D.Double(s.x - width / 2.0 - 7, s.y + 171, width + 14, 22, 10, 10));
    }
    g.setColor(v.element != null ? INK : new Color(0x4E463D));
    g.drawString(title, (float) (s.x - width / 2.0), (float) (s.y + 187));
    if (small != null) {
      g.setFont(new Font("SansSerif", Font.PLAIN, 10));
      fm = g.getFontMetrics();
      g.drawString(small, (float) (s.x - fm.stringWidth(small) / 2.0), (float) (s.y + 201));
    }

    String tag = "";                                               // names of the variables that refer to this node
    for (Map.Entry<String, Object> var : step.vars.entrySet())
      if (var.getValue() == p)
        tag += (tag.isEmpty() ? "" : ", ") + var.getKey();
    if (p == selected && !step.vars.containsKey("p"))
      tag = tag.isEmpty() ? "p" : "p, " + tag;
    if (!tag.isEmpty()) {
      g.setFont(new Font("Monospaced", Font.BOLD, 13));
      fm = g.getFontMetrics();
      width = fm.stringWidth(tag);
      RoundRectangle2D box = new RoundRectangle2D.Double(s.x - width / 2.0 - 7, s.y - 22, width + 14, 21, 10, 10);
      g.setColor(new Color(0x1B2540));
      g.fill(box);
      g.fill(triangle(s.x, s.y + 4));
      g.setColor(Color.WHITE);
      g.drawString(tag, (float) (s.x - width / 2.0), (float) (s.y - 7));
    }
  }

  private Path2D triangle(double x, double y) {
    Path2D t = new Path2D.Double();
    t.moveTo(x - 6, y - 6);
    t.lineTo(x + 6, y - 6);
    t.lineTo(x, y);
    t.closePath();
    return t;
  }
}
