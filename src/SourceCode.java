import java.util.HashMap;
import java.util.Map;

/**
 * The text shown in the code panel: the source of every method, an explanation
 * for each of its lines, and one summary sentence per operation.
 * In the explanations, {name} is replaced by the value of the variable name.
 */
public class SourceCode {
  private static Map<String, String[]> code = new HashMap<>();
  private static Map<String, String[]> notes = new HashMap<>();
  private static Map<String, String> summaries = new HashMap<>();
  private static Map<String, String> owners = new HashMap<>();

  /** Returns the source lines of a method (or null, if unknown). */
  public static String[] getCode(String method) { return code.get(method); }

  /** Returns where the method lives, e.g. LinkedPositionalList. */
  public static String getOwner(String method) { return owners.get(method); }

  /** Returns the summary sentence of an operation. */
  public static String getSummary(String method) { return summaries.get(method); }

  /** Returns the explanation of one line of a method (or an empty string). */
  public static String getNote(String method, int line) {
    String[] all = notes.get(method);
    if (all == null || line < 0 || line >= all.length || all[line] == null)
      return "";
    return all[line];
  }

  private static void add(String method, String owner, String summary, String[] lines, String[] explain) {
    code.put(method, lines);
    notes.put(method, explain);
    summaries.put(method, summary);
    owners.put(method, owner);
  }

  static {
    String list = "LinkedPositionalList";
    String insertion = "Done in O(1) time: one new node was created and two references were changed, "
        + "no matter how long the line is.";
    String accessor = "Done in O(1) time: only one reference was followed.";

    add("addFirst", list, insertion, new String[] {
      "public Position<E> addFirst(E e) {",
      "  return addBetween(e, header, header.getNext());",
      "}"
    }, new String[] {
      null,
      "addFirst({e}): the new dancer must stand just after the header, so it goes between "
          + "{pred} and {succ}. addBetween will do the linking."
    });

    add("addLast", list, insertion, new String[] {
      "public Position<E> addLast(E e) {",
      "  return addBetween(e, trailer.getPrev(), trailer);",
      "}"
    }, new String[] {
      null,
      "addLast({e}): the new dancer must stand just before the trailer, so it goes between "
          + "{pred} and {succ}. addBetween will do the linking."
    });

    add("addBefore", list, insertion, new String[] {
      "public Position<E> addBefore(Position<E> p, E e) {",
      "  Node<E> node = validate(p);",
      "  return addBetween(e, node.getPrev(), node);",
      "}"
    }, new String[] {
      "addBefore(p, {e}) is called with p = {p}. First the position has to be validated.",
      null,
      "p is valid. The new dancer goes between {pred} (the one before p) and {succ} (p itself)."
    });

    add("addAfter", list, insertion, new String[] {
      "public Position<E> addAfter(Position<E> p, E e) {",
      "  Node<E> node = validate(p);",
      "  return addBetween(e, node, node.getNext());",
      "}"
    }, new String[] {
      "addAfter(p, {e}) is called with p = {p}. First the position has to be validated.",
      null,
      "p is valid. The new dancer goes between {pred} (p itself) and {succ} (the one after p)."
    });

    add("addBetween", list, insertion, new String[] {
      "private Position<E> addBetween(E e, Node<E> pred, Node<E> succ) {",
      "  Node<E> newest = new Node<>(e, pred, succ);",
      "  pred.setNext(newest);",
      "  succ.setPrev(newest);",
      "  size++;",
      "  return newest;",
      "}"
    }, new String[] {
      null,
      "A new node is created for {e}. Its prev already points to {pred} and its next to {succ}, "
          + "but nobody in the line points to it yet, so it stands one step forward.",
      "pred.setNext(newest): {pred} moves the next arm from {succ} to the new dancer.",
      "succ.setPrev(newest): {succ} moves the prev arm to the new dancer. "
          + "Now the new dancer is linked from both sides and steps into the line.",
      "size++: the line now has {size} dancer(s).",
      "The new node is returned as a Position, so the user can refer to this dancer later."
    });

    add("validate", list, "", new String[] {
      "private Node<E> validate(Position<E> p) {",
      "  if (!(p instanceof Node))",
      "    throw new IllegalArgumentException(\"Invalid p\");",
      "  Node<E> node = (Node<E>) p;             // safe cast",
      "  if (node.getNext() == null)             // defunct node",
      "    throw new IllegalArgumentException(\"p is no longer in the list\");",
      "  return node;",
      "}"
    }, new String[] {
      null, null, null,
      "validate(p): p is a Node, so it is cast. Next question: is it still in the list? "
          + "The convention is that a removed node has next == null.",
      null,
      "The next of {p} is null: this dancer has already left the line. "
          + "The position is invalid, so an IllegalArgumentException is thrown.",
      "{node} still has a next reference, so the position is valid and is returned as a Node."
    });

    add("set", list, "Done in O(1) time: only the element changed. The position and its links are the same.",
      new String[] {
      "public E set(Position<E> p, E e) {",
      "  Node<E> node = validate(p);",
      "  E answer = node.getElement();",
      "  node.setElement(e);",
      "  return answer;",
      "}"
    }, new String[] {
      "set(p, {e}) is called with p = {p}. First the position has to be validated.",
      null,
      "The old element {answer} is saved in answer, so that it can be returned.",
      "node.setElement(e): the node now stores {e}. The arms did not move, only the element changed.",
      "The old element {return} is returned."
    });

    add("remove", list, "Done in O(1) time: two references were changed around the leaving dancer. "
        + "The position is now invalid: click the grey dancer below and try any operation with it.",
      new String[] {
      "public E remove(Position<E> p) {",
      "  Node<E> node = validate(p);",
      "  Node<E> predecessor = node.getPrev();",
      "  Node<E> successor = node.getNext();",
      "  predecessor.setNext(successor);",
      "  successor.setPrev(predecessor);",
      "  size--;",
      "  E answer = node.getElement();",
      "  node.setElement(null);        // help with garbage collection",
      "  node.setNext(null);           // convention for defunct node",
      "  node.setPrev(null);",
      "  return answer;",
      "}"
    }, new String[] {
      "remove(p) is called with p = {p}. First the position has to be validated.",
      null, null,
      "The two neighbours of the leaving dancer are found: predecessor = {predecessor}, "
          + "successor = {successor}.",
      "predecessor.setNext(successor): {predecessor} moves the next arm over to {successor}, "
          + "skipping the leaving dancer, who steps out of the line.",
      "successor.setPrev(predecessor): {successor} moves the prev arm to {predecessor}. "
          + "Nobody in the line points to the leaving dancer any more.",
      "size--: the line now has {size} dancer(s).",
      null,
      "The element {answer} is saved in answer, then the node's element is set to null.",
      "node.setNext(null): this is the convention for a defunct node. "
          + "From now on validate will reject this position.",
      "node.setPrev(null): the removed node keeps no reference into the list.",
      "The removed element {return} is returned."
    });

    add("first", list, accessor, new String[] {
      "public Position<E> first() {",
      "  return position(header.getNext());",
      "}"
    }, new String[] {
      null,
      "header.getNext() is {node}. The method position() never shows a sentinel to the user "
          + "(it gives null instead), so the result is {return}."
    });

    add("last", list, accessor, new String[] {
      "public Position<E> last() {",
      "  return position(trailer.getPrev());",
      "}"
    }, new String[] {
      null,
      "trailer.getPrev() is {node}. The method position() never shows a sentinel to the user "
          + "(it gives null instead), so the result is {return}."
    });

    add("before", list, accessor, new String[] {
      "public Position<E> before(Position<E> p) {",
      "  Node<E> node = validate(p);",
      "  return position(node.getPrev());",
      "}"
    }, new String[] {
      "before(p) is called with p = {p}. First the position has to be validated.",
      null,
      "node.getPrev() is {prev}. The method position() never shows a sentinel to the user "
          + "(it gives null instead), so the result is {return}."
    });

    add("after", list, accessor, new String[] {
      "public Position<E> after(Position<E> p) {",
      "  Node<E> node = validate(p);",
      "  return position(node.getNext());",
      "}"
    }, new String[] {
      "after(p) is called with p = {p}. First the position has to be validated.",
      null,
      "node.getNext() is {next}. The method position() never shows a sentinel to the user "
          + "(it gives null instead), so the result is {return}."
    });

    add("size", list, "Done in O(1) time: nobody was counted.", new String[] {
      "public int size() { return size; }"
    }, new String[] {
      "The list keeps the number of elements in the variable size, so nobody has to be counted: {return}."
    });

    add("isEmpty", list, "Done in O(1) time: nobody was counted.", new String[] {
      "public boolean isEmpty() { return size == 0; }"
    }, new String[] {
      "The list is empty exactly when size is 0. Here size = {size}, so the answer is {return}."
    });

    add("getElement", "Node (a Position)", "Done in O(1) time.", new String[] {
      "public E getElement() throws IllegalStateException {",
      "  if (next == null)             // convention for defunct node",
      "    throw new IllegalStateException(\"Position no longer valid\");",
      "  return element;",
      "}"
    }, new String[] {
      null,
      "p.getElement() is called with p = {p}. The node first checks whether it is still in the list, "
          + "that is, whether its next is not null.",
      "next is null: this dancer has left the line, so an IllegalStateException is thrown.",
      "The node is valid and its element {return} is returned."
    });

    add("traverse", "Code that uses the list", "Done in O(n) time: every dancer was visited exactly once.",
      new String[] {
      "Position<Dancer> cursor = line.first();",
      "while (cursor != null) {",
      "  System.out.println(cursor.getElement());",
      "  cursor = line.after(cursor);    // advance to the next position",
      "}"
    }, new String[] {
      "The cursor starts at first(): {cursor}.",
      "cursor is null, so there are no more dancers and the loop stops.",
      "cursor is not null, so this dancer is visited: {printed} is printed.",
      "cursor = line.after(cursor): the cursor moves one step to the right and is now {cursor}."
    });
  }
}
