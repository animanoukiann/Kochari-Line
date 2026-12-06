/** The element stored in the list: a Kochari dancer. */
public class Dancer {
  private String name;                            // name written under the dancer
  private boolean woman;                          // true for a woman's taraz, false for a man's
  private int style;                              // which colours the costume uses

  public Dancer(String n, boolean w, int s) {
    name = n;
    woman = w;
    style = s;
  }

  public String getName() { return name; }
  public boolean isWoman() { return woman; }
  public int getStyle() { return style; }
  public String toString() { return name; }
}
