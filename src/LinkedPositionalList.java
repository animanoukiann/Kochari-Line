import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * Implementation of a positional list stored as a doubly linked list.
 *
 * This is the class from the lectures. The only additions are the snap(...) calls:
 * each one takes a picture of the list after the line next to it, so that the
 * application can show the operation one line at a time.
 */
public class LinkedPositionalList<E> implements PositionalList<E> {
  //---------------- nested Node class ----------------
  private static class Node<E> implements Position<E> {
    private E element;                            // reference to the element stored at this node
    private Node<E> prev;                         // reference to the previous node in the list
    private Node<E> next;                         // reference to the subsequent node in the list
    public Node(E e, Node<E> p, Node<E> n) {
      element = e;
      prev = p;
      next = n;
    }
    public E getElement() throws IllegalStateException {
      if (next == null)                           // convention for defunct node
        throw new IllegalStateException("Position no longer valid");
      return element;
    }
    public Node<E> getPrev() { return prev; }
    public Node<E> getNext() { return next; }
    public void setElement(E e) { element = e; }
    public void setPrev(Node<E> p) { prev = p; }
    public void setNext(Node<E> n) { next = n; }
  } //----------- end of nested Node class -----------

  // instance variables of the LinkedPositionalList
  private Node<E> header;                         // header sentinel
  private Node<E> trailer;                        // trailer sentinel
  private int size = 0;                           // number of elements in the list
  private Tracer<E> tracer = null;                // receives the pictures (may be null)

  /** Constructs a new empty list. */
  public LinkedPositionalList() {
    header = new Node<>(null, null, null);        // create header
    trailer = new Node<>(null, header, null);     // trailer is preceded by header
    header.setNext(trailer);                      // header is followed by trailer
  }

  // private utilities
  /** Validates the position and returns it as a node. */
  private Node<E> validate(Position<E> p) throws IllegalArgumentException {
    if (!(p instanceof Node)) throw new IllegalArgumentException("Invalid p");
    Node<E> node = (Node<E>) p;                   // safe cast
    snap("validate", 3, "p", p);
    if (node.getNext() == null) {                 // convention for defunct node
      snap("validate", 5, "p", p);
      throw new IllegalArgumentException("p is no longer in the list");
    }
    snap("validate", 6, "node", node);
    return node;
  }

  /** Returns the given node as a Position (or null, if it is a sentinel). */
  private Position<E> position(Node<E> node) {
    if (node == header || node == trailer)
      return null;                                // do not expose user to the sentinels
    return node;
  }

  // public accessor methods
  /** Returns the number of elements in the linked list. */
  public int size() {
    snap("size", 0, "return", size);
    return size;
  }

  /** Tests whether the linked list is empty. */
  public boolean isEmpty() {
    snap("isEmpty", 0, "return", size == 0);
    return size == 0;
  }

  /** Returns the first Position in the linked list (or null, if empty). */
  public Position<E> first() {
    Position<E> answer = position(header.getNext());
    snap("first", 1, "node", header.getNext(), "return", answer);
    return answer;
  }

  /** Returns the last Position in the linked list (or null, if empty). */
  public Position<E> last() {
    Position<E> answer = position(trailer.getPrev());
    snap("last", 1, "node", trailer.getPrev(), "return", answer);
    return answer;
  }

  /** Returns the Position immediately before Position p (or null, if p is first). */
  public Position<E> before(Position<E> p) throws IllegalArgumentException {
    snap("before", 0, "p", p);
    Node<E> node = validate(p);
    Position<E> answer = position(node.getPrev());
    snap("before", 2, "p", p, "prev", node.getPrev(), "return", answer);
    return answer;
  }

  /** Returns the Position immediately after Position p (or null, if p is last). */
  public Position<E> after(Position<E> p) throws IllegalArgumentException {
    snap("after", 0, "p", p);
    Node<E> node = validate(p);
    Position<E> answer = position(node.getNext());
    snap("after", 2, "p", p, "next", node.getNext(), "return", answer);
    return answer;
  }

  // private utilities
  /** Adds element e to the linked list between the given nodes. */
  private Position<E> addBetween(E e, Node<E> pred, Node<E> succ) {
    Node<E> newest = new Node<>(e, pred, succ);   // create and link a new node
    snap("addBetween", 1, "pred", pred, "succ", succ, "newest", newest, "e", e);
    pred.setNext(newest);
    snap("addBetween", 2, "pred", pred, "succ", succ, "newest", newest);
    succ.setPrev(newest);
    snap("addBetween", 3, "pred", pred, "succ", succ, "newest", newest);
    size++;
    snap("addBetween", 4, "newest", newest);
    snap("addBetween", 5, "return", newest);
    return newest;
  }

  // public update methods
  /** Inserts element e at the front of the linked list and returns its new Position. */
  public Position<E> addFirst(E e) {
    snap("addFirst", 1, "pred", header, "succ", header.getNext(), "e", e);
    return addBetween(e, header, header.getNext());         // just after the header
  }

  /** Inserts element e at the back of the linked list and returns its new Position. */
  public Position<E> addLast(E e) {
    snap("addLast", 1, "pred", trailer.getPrev(), "succ", trailer, "e", e);
    return addBetween(e, trailer.getPrev(), trailer);       // just before the trailer
  }

  /** Inserts element e immediately before Position p, and returns its new Position. */
  public Position<E> addBefore(Position<E> p, E e) throws IllegalArgumentException {
    snap("addBefore", 0, "p", p, "e", e);
    Node<E> node = validate(p);
    snap("addBefore", 2, "pred", node.getPrev(), "succ", node, "e", e);
    return addBetween(e, node.getPrev(), node);
  }

  /** Inserts element e immediately after Position p, and returns its new Position. */
  public Position<E> addAfter(Position<E> p, E e) throws IllegalArgumentException {
    snap("addAfter", 0, "p", p, "e", e);
    Node<E> node = validate(p);
    snap("addAfter", 2, "pred", node, "succ", node.getNext(), "e", e);
    return addBetween(e, node, node.getNext());
  }

  /** Replaces the element stored at Position p and returns the replaced element. */
  public E set(Position<E> p, E e) throws IllegalArgumentException {
    snap("set", 0, "p", p, "e", e);
    Node<E> node = validate(p);
    E answer = node.getElement();
    snap("set", 2, "node", node, "answer", answer, "e", e);
    node.setElement(e);
    snap("set", 3, "node", node, "answer", answer, "e", e);
    snap("set", 4, "return", answer);
    return answer;
  }

  /** Removes the element stored at Position p and returns it (invalidating p). */
  public E remove(Position<E> p) throws IllegalArgumentException {
    snap("remove", 0, "p", p);
    Node<E> node = validate(p);
    Node<E> predecessor = node.getPrev();
    Node<E> successor = node.getNext();
    snap("remove", 3, "node", node, "predecessor", predecessor, "successor", successor);
    predecessor.setNext(successor);
    snap("remove", 4, "node", node, "predecessor", predecessor, "successor", successor);
    successor.setPrev(predecessor);
    snap("remove", 5, "node", node, "predecessor", predecessor, "successor", successor);
    size--;
    snap("remove", 6, "node", node);
    E answer = node.getElement();
    node.setElement(null);                        // help with garbage collection
    snap("remove", 8, "node", node, "answer", answer);
    node.setNext(null);                           // and convention for defunct node
    snap("remove", 9, "node", node, "answer", answer);
    node.setPrev(null);
    snap("remove", 10, "node", node, "answer", answer);
    snap("remove", 11, "return", answer);
    return answer;
  }

  //---------------- nested PositionIterator class ----------------
  private class PositionIterator implements Iterator<Position<E>> {
    private Position<E> cursor = first();         // position of the next element to report
    private Position<E> recent = null;            // position of last reported element
    /** Tests whether the iterator has a next object. */
    public boolean hasNext() { return (cursor != null); }
    /** Returns the next position in the iterator. */
    public Position<E> next() throws NoSuchElementException {
      if (cursor == null) throw new NoSuchElementException("nothing left");
      recent = cursor;                            // element at this position might later be removed
      cursor = after(cursor);
      return recent;
    }
    /** Removes the element returned by most recent call to next. */
    public void remove() throws IllegalStateException {
      if (recent == null) throw new IllegalStateException("nothing to remove");
      LinkedPositionalList.this.remove(recent);   // remove from outer list
      recent = null;                              // do not allow remove again until next is called
    }
  } //------------ end of nested PositionIterator class ------------

  //---------------- nested PositionIterable class ----------------
  private class PositionIterable implements Iterable<Position<E>> {
    public Iterator<Position<E>> iterator() { return new PositionIterator(); }
  } //------------ end of nested PositionIterable class ------------

  /** Returns an iterable representation of the list's positions. */
  public Iterable<Position<E>> positions() {
    return new PositionIterable();                // create a new instance of the inner class
  }

  //---------------- nested ElementIterator class ----------------
  /* This class adapts the iteration produced by positions() to return elements. */
  private class ElementIterator implements Iterator<E> {
    Iterator<Position<E>> posIterator = new PositionIterator();
    public boolean hasNext() { return posIterator.hasNext(); }
    public E next() { return posIterator.next().getElement(); }   // return element!
    public void remove() { posIterator.remove(); }
  } //------------ end of nested ElementIterator class ------------

  /** Returns an iterator of the elements stored in the list. */
  public Iterator<E> iterator() { return new ElementIterator(); }

  //---------------- support for the visualization ----------------
  /** Sets the object that will receive the pictures of the list. */
  public void setTracer(Tracer<E> t) { tracer = t; }

  /**
   * Takes a picture of every node and sends it to the tracer.
   *
   * @param method  name of the method that is running
   * @param line    line of that method which has just been executed
   * @param vars    local variables to show, given as name, value, name, value, ...
   */
  @SuppressWarnings("unchecked")
  public void snap(String method, int line, Object... vars) {
    if (tracer == null) return;                   // nobody is watching
    Step<E> step = new Step<>(method, line, size);
    for (Node<E> walk = header; walk != null; walk = walk.next)   // nodes reachable from the header
      step.nodes.add(view(walk));
    for (int j = 0; j + 1 < vars.length; j += 2) {
      step.vars.put((String) vars[j], vars[j + 1]);
      if (vars[j + 1] instanceof Node && step.find((Node<E>) vars[j + 1]) == null)
        step.nodes.add(view((Node<E>) vars[j + 1]));              // a node that is not linked in
    }
    tracer.step(step);
  }

  /** Copies the current content of one node. */
  private Step.NodeView<E> view(Node<E> node) {
    String role = null;
    if (node == header) role = "header";
    if (node == trailer) role = "trailer";
    return new Step.NodeView<>(node, node.element, node.prev, node.next, role);
  }
}
