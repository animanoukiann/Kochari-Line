import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One picture of the whole list, taken right after a single line of code has run.
 * The visualization never looks at the live list: it only shows these pictures,
 * which is why it can go forward, go back and skip to the end.
 */
public class Step<E> {
  //---------------- nested NodeView class ----------------
  /** A copy of what one node stored at the moment of the picture. */
  public static class NodeView<E> {
    public final Position<E> position;            // the node itself (used only as an identity)
    public final E element;                       // the element it stored
    public final Position<E> prev;                // the node its prev pointed to
    public final Position<E> next;                // the node its next pointed to
    public final String role;                     // "header", "trailer" or null for a normal node
    public NodeView(Position<E> position, E element, Position<E> prev, Position<E> next, String role) {
      this.position = position;
      this.element = element;
      this.prev = prev;
      this.next = next;
      this.role = role;
    }
  } //----------- end of nested NodeView class -----------

  public final String method;                     // name of the method that was running
  public final int line;                          // line of that method that has just run (-1 if finished)
  public final int size;                          // value of the size variable
  public final List<NodeView<E>> nodes = new ArrayList<>();
  public final Map<String, Object> vars = new LinkedHashMap<>();   // local variables worth showing
  private String message = null;                  // text for the final step of an operation
  private boolean error = false;                  // true if the operation threw an exception

  public Step(String method, int line, int size) {
    this.method = method;
    this.line = line;
    this.size = size;
  }

  /** Returns the view of the given node (or null, if it is not in this picture). */
  public NodeView<E> find(Position<E> p) {
    for (NodeView<E> v : nodes)
      if (v.position == p)
        return v;
    return null;
  }

  /** Returns the view of the header or of the trailer. */
  public NodeView<E> findRole(String role) {
    for (NodeView<E> v : nodes)
      if (role.equals(v.role))
        return v;
    return null;
  }

  public String getMessage() { return message; }
  public boolean isError() { return error; }
  public void setMessage(String m) { message = m; }
  public void setError(boolean e) { error = e; }
}
