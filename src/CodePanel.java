import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JPanel;

/** Shows the source code of the method that is running and highlights the current line. */
public class CodePanel extends JPanel {
  private static final int ROW = 21;              // height of one line of code
  private String method = null;                   // method whose code is shown
  private int line = -1;                          // highlighted line (-1 for none)
  private boolean error = false;                  // highlight in red instead of yellow

  public CodePanel() {
    setBackground(new Color(0xFFFDF7));
    setPreferredSize(new Dimension(560, 13 * ROW + 60));
    setMinimumSize(new Dimension(300, 13 * ROW + 60));
  }

  public void show(String m, int l, boolean e) {
    method = m;
    line = l;
    error = e;
    repaint();
  }

  @Override
  protected void paintComponent(Graphics g0) {
    super.paintComponent(g0);
    Graphics2D g = (Graphics2D) g0;
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    String[] code = (method == null) ? null : SourceCode.getCode(method);
    g.setFont(new Font("SansSerif", Font.BOLD, 13));
    g.setColor(new Color(0x7C0D15));
    if (code == null) {
      g.drawString("Choose an operation to see its code here.", 14, 38);
      return;
    }
    g.drawString(SourceCode.getOwner(method) + "  >  " + method, 14, 38);
    g.setFont(new Font("Monospaced", Font.PLAIN, 12));
    for (int j = 0; j < code.length; j++) {
      int y = 50 + j * ROW;
      if (j == line) {
        g.setColor(error ? new Color(0xF8C4C0) : new Color(0xFFE08A));
        g.fillRoundRect(6, y - 1, getWidth() - 12, ROW, 8, 8);
        g.setColor(error ? new Color(0xB8141F) : new Color(0xC98A00));
        g.fillRect(6, y - 1, 4, ROW);
      }
      g.setColor(new Color(0xA79E92));
      g.drawString(String.format("%2d", j + 1), 14, y + 15);
      g.setColor(new Color(0x2A2320));
      g.drawString(code[j], 40, y + 15);
    }
  }
}
