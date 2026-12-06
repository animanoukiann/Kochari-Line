/** Receives one Step every time the list takes a picture of itself. */
public interface Tracer<E> {
  void step(Step<E> s);
}
