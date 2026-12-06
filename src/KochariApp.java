import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Kochari Line: a visualization of the doubly linked positional list.
 *
 * The window owns one LinkedPositionalList of dancers. When the user chooses an
 * operation, the real method of the list is run to the end at once, and the list
 * records a Step (a picture of all nodes) after every line. The window then plays
 * those steps: one at a time, automatically, or skipping straight to the last one.
 */
public class KochariApp extends JFrame implements Tracer<Dancer> {
  /** An operation of the list, written so that it can be handed to perform(). */
  private interface Operation {
    Object run();
  }

  private static final String[] WOMEN = {"Ani", "Maria", "Anahit", "Nare", "Lilit", "Gayane", "Shushan",
      "Mane", "Astghik", "Sona", "Mariam", "Hasmik"};
  private static final String[] MEN = {"Aram", "Tigran", "Hayk", "Davit", "Narek", "Vahe", "Gor",
      "Armen", "Levon", "Sasun", "Vardan", "Ara"};
  private static final Object NOTHING = new Object();             // result of an operation that returns nothing

  // the data structure and the recorded steps
  private LinkedPositionalList<Dancer> line;                      // the list that is visualized
  private List<Step<Dancer>> steps = new ArrayList<>();           // steps of the current operation
  private int current = 0;                                        // index of the step on the screen
  private Step<Dancer> before = null;                             // last step of the previous operation
  private boolean recording = false;                              // steps are kept only while this is true
  private Map<Position<Dancer>, Step.NodeView<Dancer>> known = new LinkedHashMap<>();   // every node ever seen
  private Position<Dancer> selected = null;                       // the position the user calls p
  private int dancersMade = 0;
  private Random random = new Random();

  // the parts of the window
  private LinePanel stage = new LinePanel();
  private CodePanel codePanel = new CodePanel();
  private JTextArea explanation = new JTextArea(4, 30);
  private JLabel variables = new JLabel(" ");
  private JTextArea history = new JTextArea(6, 30);
  private JTextField nameField = new JTextField(9);
  private JRadioButton womanButton = new JRadioButton("woman", true);
  private JRadioButton manButton = new JRadioButton("man");
  private JLabel selectedLabel = new JLabel("p = (click a dancer)");
  private JLabel stepLabel = new JLabel("Step 0 of 0");
  private JComboBox<String> modeBox = new JComboBox<>(new String[] {"Step by step", "Play automatically", "Skip all steps"});
  private JSlider speed = new JSlider(1, 10, 5);
  private JButton restartButton = new JButton("|<  Restart");
  private JButton backButton = new JButton("<  Back");
  private JButton nextButton = new JButton("Next step  >");
  private JButton skipButton = new JButton("Skip to end  >|");
  private JButton playButton = new JButton("Play");
  private List<JButton> needPosition = new ArrayList<>();         // buttons that need p to be chosen
  private Timer player;                                           // shows the next step again and again

  public KochariApp() {
    super("Kochari Line: a doubly linked positional list");
    buildWindow();
    player = new Timer(900, e -> {
      if (current < steps.size() - 1)
        showStep(current + 1);
      else
        stopPlaying();
    });
    modeBox.setSelectedIndex(1);                                  // an operation starts playing as soon as it is pressed
    reset();
  }

  // ---------------- recording ----------------
  /** Called by the list every time it takes a picture of itself. */
  public void step(Step<Dancer> s) {
    if (!recording) return;
    for (Step.NodeView<Dancer> v : s.nodes)
      known.put(v.position, v);
    for (Step.NodeView<Dancer> v : known.values())                // removed nodes are not reachable from the
      if (s.find(v.position) == null)                             // header any more, so they are added here
        s.nodes.add(v);
    steps.add(s);
  }

  /** Runs one operation of the list, records its steps and starts showing them. */
  private void perform(String call, String method, Operation operation) {
    stopPlaying();
    before = steps.isEmpty() ? null : steps.get(steps.size() - 1);
    steps = new ArrayList<>();
    recording = true;
    String outcome;
    boolean failed = false;
    try {
      Object result = operation.run();
      outcome = (result == NOTHING) ? call + " finished" : call + " returned " + describe(result, null);
      if (result instanceof Position && !method.startsWith("add"))
        selected = cast(result);                                  // like writing p = line.after(p)
    } catch (IllegalArgumentException | IllegalStateException ex) {
      failed = true;
      outcome = call + " threw " + ex.getClass().getSimpleName() + ": " + ex.getMessage();
    }
    line.snap(method, -1);                                        // the picture after the operation
    Step<Dancer> last = steps.get(steps.size() - 1);
    last.setError(failed);
    last.setMessage(outcome + ". " + (failed ? "The list was not changed." : SourceCode.getSummary(method)));
    recording = false;
    history.append(outcome + "\n");
    history.setCaretPosition(history.getDocument().getLength());

    String mode = (String) modeBox.getSelectedItem();
    if (mode.startsWith("Skip")) {
      showStep(steps.size() - 1);
      stage.settle();
    } else {
      current = 0;
      if (mode.startsWith("Play"))
        startPlaying();
      else
        showStep(0);
    }
  }

  @SuppressWarnings("unchecked")
  private Position<Dancer> cast(Object o) { return (Position<Dancer>) o; }

  /** Empties the line and starts again. */
  private void reset() {
    stopPlaying();
    line = new LinkedPositionalList<>();
    line.setTracer(this);
    known.clear();
    selected = null;
    before = null;
    steps = new ArrayList<>();
    recording = true;
    line.snap("", -1);
    recording = false;
    steps.get(0).setMessage("The line is empty: only the two sentinels are here. The header's next arm rests on the "
        + "trailer and the trailer's prev arm rests on the header. Add a dancer to start.");
    history.setText("");
    suggestDancer();
    showStep(0);
    stage.settle();
  }

  /** Fills the line with a few dancers without showing the steps. */
  private void demo() {
    reset();
    line.addLast(new Dancer("Ani", true, dancersMade++));
    line.addLast(new Dancer("Aram", false, dancersMade++));
    line.addLast(new Dancer("Maria", true, dancersMade++));
    line.addLast(new Dancer("Tigran", false, dancersMade++));
    line.addLast(new Dancer("Nare", true, dancersMade++));
    steps = new ArrayList<>();
    recording = true;
    line.snap("", -1);
    recording = false;
    suggestDancer();
    steps.get(0).setMessage("Five dancers joined with addLast. Click a dancer to choose the position p, "
        + "then pick an operation.");
    history.setText("demo line created with five calls of addLast\n");
    showStep(0);
    stage.settle();
  }

  // ---------------- showing ----------------
  /** Puts the step with the given index on the screen. */
  private void showStep(int index) {
    current = index;
    Step<Dancer> s = steps.get(current);
    Step<Dancer> earlier = (current > 0) ? steps.get(current - 1) : before;
    stage.show(s, earlier, selected);
    codePanel.show(s.method, s.line, s.isError() || isThrowLine(s));

    String text = (s.getMessage() != null) ? s.getMessage() : fill(SourceCode.getNote(s.method, s.line), s);
    if (current == 0 && steps.size() > 1 && !player.isRunning())
      text += "\n\n>> The operation has only started. Press Next step (or Play) to continue.";
    explanation.setText(text);
    explanation.setCaretPosition(0);
    boolean red = s.isError() || isThrowLine(s);
    explanation.setBackground(red ? new Color(0xFBDAD6) : new Color(0xFFF3C4));

    String vars = "size = " + s.size;
    for (Map.Entry<String, Object> var : s.vars.entrySet())
      vars += "    " + var.getKey() + " = " + describe(var.getValue(), s);
    variables.setText(vars);

    stepLabel.setText("Step " + (current + 1) + " of " + steps.size());
    restartButton.setEnabled(current > 0);
    backButton.setEnabled(current > 0);
    nextButton.setEnabled(current < steps.size() - 1);
    skipButton.setEnabled(current < steps.size() - 1);
    playButton.setEnabled(current < steps.size() - 1 || player.isRunning());
    selectedLabel.setText("p = " + (selected == null ? "(click a dancer)" : describe(selected, s)));
    for (JButton b : needPosition)
      b.setEnabled(selected != null);
  }

  /** Tests whether the step shows a line that throws an exception. */
  private boolean isThrowLine(Step<Dancer> s) {
    return (s.method.equals("validate") && s.line == 5) || (s.method.equals("getElement") && s.line == 2);
  }

  /** Replaces every {name} of an explanation by the value of that variable. */
  private String fill(String note, Step<Dancer> s) {
    note = note.replace("{size}", "" + s.size);
    for (Map.Entry<String, Object> var : s.vars.entrySet())
      note = note.replace("{" + var.getKey() + "}", describe(var.getValue(), s));
    return note;
  }

  /** Describes a value in words; nodes are described by the dancer standing there. */
  private String describe(Object value, Step<Dancer> s) {
    if (value == null) return "null";
    if (!(value instanceof Position)) return value.toString();
    Step.NodeView<Dancer> v = (s == null) ? null : s.find(cast(value));
    if (v == null) v = known.get(value);
    if (v == null) return "a position";
    if (v.role != null) return "the " + v.role;
    if (v.element != null) return v.element.getName();
    return "the removed dancer";
  }

  private void startPlaying() {
    player.setDelay(2200 - 200 * speed.getValue());
    player.setInitialDelay(player.getDelay());
    player.start();
    playButton.setText("Pause");
    showStep(current);                                            // refreshes the texts and the buttons
  }

  private void stopPlaying() {
    if (player != null) player.stop();
    playButton.setText("Play");
    if (!steps.isEmpty())
      showStep(current);                                          // refreshes the texts and the buttons
  }

  // ---------------- the operations behind the buttons ----------------
  /** Creates the dancer described by the name field and the woman / man choice. */
  private Dancer newDancer() {
    String name = nameField.getText().trim();
    if (name.isEmpty())
      name = randomName(womanButton.isSelected());
    if (name.length() > 12)
      name = name.substring(0, 12);
    Dancer d = new Dancer(name, womanButton.isSelected(), dancersMade++);
    suggestDancer();
    return d;
  }

  /** Prepares the name field for the next dancer: the other costume and a new name. */
  private void suggestDancer() {
    boolean woman = (dancersMade % 2 == 0);
    womanButton.setSelected(woman);
    manButton.setSelected(!woman);
    nameField.setText(randomName(woman));
  }

  private String randomName(boolean woman) {
    String[] names = woman ? WOMEN : MEN;
    String name = names[random.nextInt(names.length)];
    for (int tries = 0; tries < 30 && isUsed(name); tries++)      // prefer a name nobody in the line has
      name = names[random.nextInt(names.length)];
    return name;
  }

  /** Tests whether some dancer of the line already has this name. */
  private boolean isUsed(String name) {
    for (Step.NodeView<Dancer> v : known.values())
      if (v.element != null && v.element.getName().equals(name))
        return true;
    return false;
  }

  private void addFirst() {
    Dancer d = newDancer();
    perform("addFirst(" + d + ")", "addFirst", () -> line.addFirst(d));
  }

  private void addLast() {
    Dancer d = newDancer();
    perform("addLast(" + d + ")", "addLast", () -> line.addLast(d));
  }

  private void addBefore() {
    Position<Dancer> p = selected;
    Dancer d = newDancer();
    perform("addBefore(p, " + d + ")", "addBefore", () -> line.addBefore(p, d));
  }

  private void addAfter() {
    Position<Dancer> p = selected;
    Dancer d = newDancer();
    perform("addAfter(p, " + d + ")", "addAfter", () -> line.addAfter(p, d));
  }

  private void set() {
    Position<Dancer> p = selected;
    Dancer d = newDancer();
    perform("set(p, " + d + ")", "set", () -> line.set(p, d));
  }

  private void remove() {
    Position<Dancer> p = selected;
    perform("remove(p)", "remove", () -> line.remove(p));
  }

  private void getElement() {
    Position<Dancer> p = selected;
    perform("p.getElement()", "getElement", () -> {
      line.snap("getElement", 1, "p", p);
      try {
        Dancer d = p.getElement();
        line.snap("getElement", 3, "p", p, "return", d);
        return d;
      } catch (IllegalStateException ex) {
        line.snap("getElement", 2, "p", p);
        throw ex;
      }
    });
  }

  /** Walks through the line exactly as the loop from the lecture does. */
  private void traverse() {
    perform("traversal", "traverse", () -> {
      String printed = "";
      recording = false;                                          // the steps inside first() are not shown here
      Position<Dancer> cursor = line.first();
      recording = true;
      line.snap("traverse", 0, "cursor", cursor);
      while (cursor != null) {
        printed += (printed.isEmpty() ? "" : ", ") + cursor.getElement();
        line.snap("traverse", 2, "cursor", cursor, "printed", cursor.getElement());
        recording = false;
        cursor = line.after(cursor);                              // advance to the next position (if any)
        recording = true;
        line.snap("traverse", 3, "cursor", cursor);
      }
      line.snap("traverse", 1, "cursor", cursor);
      history.append("printed: " + (printed.isEmpty() ? "(nothing)" : printed) + "\n");
      return NOTHING;
    });
  }

  /** Called when a dancer is clicked on the stage. */
  private void choose(Position<Dancer> p) {
    Step.NodeView<Dancer> v = steps.get(steps.size() - 1).find(p);
    if (v != null && v.role != null) {
      JOptionPane.showMessageDialog(this, "The " + v.role + " is a sentinel. It stores no element and the user of the list\n"
          + "never gets it as a Position: the method position() returns null instead.\n"
          + "So it cannot be chosen as p.", "Sentinel", JOptionPane.INFORMATION_MESSAGE);
      return;
    }
    selected = p;
    showStep(current);
  }

  // ---------------- building the window ----------------
  private void buildWindow() {
    setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    setLayout(new BorderLayout());
    stage.setPreferredSize(new Dimension(900, 620));
    stage.setClickListener(p -> choose(p));
    add(stage, BorderLayout.CENTER);
    add(buildSide(), BorderLayout.EAST);
    add(buildControls(), BorderLayout.SOUTH);
    pack();
    setLocationRelativeTo(null);
  }

  /** The right side: code, explanation, variables and history. */
  private JPanel buildSide() {
    JPanel side = new JPanel();
    side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
    side.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

    codePanel.setBorder(BorderFactory.createTitledBorder("Code that is running"));
    side.add(codePanel);

    explanation.setLineWrap(true);
    explanation.setWrapStyleWord(true);
    explanation.setEditable(false);
    explanation.setFont(new Font("SansSerif", Font.PLAIN, 15));
    explanation.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
    JScrollPane explanationScroll = new JScrollPane(explanation);
    explanationScroll.setBorder(BorderFactory.createTitledBorder("What just happened"));
    side.add(explanationScroll);

    JPanel variablesPanel = new JPanel(new BorderLayout());
    variablesPanel.setBorder(BorderFactory.createTitledBorder("Variables"));
    variables.setFont(new Font("Monospaced", Font.PLAIN, 12));
    variablesPanel.add(variables, BorderLayout.CENTER);
    variablesPanel.setMaximumSize(new Dimension(2000, 52));
    side.add(variablesPanel);

    history.setEditable(false);
    history.setFont(new Font("Monospaced", Font.PLAIN, 12));
    JScrollPane historyScroll = new JScrollPane(history);
    historyScroll.setBorder(BorderFactory.createTitledBorder("History of operations"));
    side.add(historyScroll);
    side.setPreferredSize(new Dimension(580, 620));
    return side;
  }

  /** The bottom: the new dancer, the operations and the step controls. */
  private JPanel buildControls() {
    JPanel controls = new JPanel(new GridLayout(3, 1));

    JPanel update = row("Update methods");
    update.add(new JLabel("new dancer e:"));
    update.add(nameField);
    ButtonGroup group = new ButtonGroup();
    group.add(womanButton);
    group.add(manButton);
    update.add(womanButton);
    update.add(manButton);
    update.add(new JLabel("   "));
    update.add(button("addFirst(e)", false, "Insert e at the front of the line", () -> addFirst()));
    update.add(button("addLast(e)", false, "Insert e at the back of the line", () -> addLast()));
    update.add(button("addBefore(p, e)", true, "Insert e immediately before position p", () -> addBefore()));
    update.add(button("addAfter(p, e)", true, "Insert e immediately after position p", () -> addAfter()));
    update.add(button("set(p, e)", true, "Replace the element stored at position p by e", () -> set()));
    update.add(button("remove(p)", true, "Remove the element at position p (p becomes invalid)", () -> remove()));
    controls.add(update);

    JPanel access = row("Accessor methods");
    selectedLabel.setFont(new Font("Monospaced", Font.BOLD, 13));
    selectedLabel.setPreferredSize(new Dimension(230, 22));
    access.add(selectedLabel);
    access.add(button("first()", false, "Position of the first dancer (or null)", () ->
        perform("first()", "first", () -> line.first())));
    access.add(button("last()", false, "Position of the last dancer (or null)", () ->
        perform("last()", "last", () -> line.last())));
    access.add(button("before(p)", true, "Position just before p (or null); p moves there", () -> {
      Position<Dancer> p = selected;
      perform("before(p)", "before", () -> line.before(p));
    }));
    access.add(button("after(p)", true, "Position just after p (or null); p moves there", () -> {
      Position<Dancer> p = selected;
      perform("after(p)", "after", () -> line.after(p));
    }));
    access.add(button("p.getElement()", true, "The element stored at position p", () -> getElement()));
    access.add(button("size()", false, "Number of dancers in the line", () ->
        perform("size()", "size", () -> line.size())));
    access.add(button("isEmpty()", false, "Is the line empty?", () ->
        perform("isEmpty()", "isEmpty", () -> line.isEmpty())));
    access.add(button("Traverse the line", false, "Visit every dancer from first to last with a cursor", () -> traverse()));
    controls.add(access);

    JPanel playback = row("Steps");
    restartButton.addActionListener(e -> { stopPlaying(); showStep(0); });
    backButton.addActionListener(e -> { stopPlaying(); showStep(current - 1); });
    nextButton.addActionListener(e -> { stopPlaying(); showStep(current + 1); });
    skipButton.addActionListener(e -> { stopPlaying(); showStep(steps.size() - 1); });
    playButton.addActionListener(e -> {
      if (player.isRunning()) stopPlaying();
      else startPlaying();
    });
    speed.setPreferredSize(new Dimension(110, 24));
    speed.addChangeListener(e -> player.setDelay(2200 - 200 * speed.getValue()));
    nextButton.setFont(nextButton.getFont().deriveFont(Font.BOLD));
    stepLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
    stepLabel.setPreferredSize(new Dimension(105, 22));
    playback.add(stepLabel);
    playback.add(restartButton);
    playback.add(backButton);
    playback.add(nextButton);
    playback.add(skipButton);
    playback.add(playButton);
    playback.add(new JLabel("speed:"));
    playback.add(speed);
    playback.add(new JLabel("  new operations:"));
    playback.add(modeBox);
    JCheckBox labels = new JCheckBox("arm labels", true);
    labels.addActionListener(e -> stage.setLabels(labels.isSelected()));
    playback.add(labels);
    playback.add(button("Demo line", false, "Start again with five dancers", () -> demo()));
    playback.add(button("Reset", false, "Start again with an empty line", () -> reset()));
    playback.add(button("Help", false, "How to read the picture", () -> help()));
    controls.add(playback);
    return controls;
  }

  private JPanel row(String title) {
    JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
    panel.setBorder(BorderFactory.createTitledBorder(title));
    return panel;
  }

  private JButton button(String text, boolean needsPosition, String tip, Runnable action) {
    JButton b = new JButton(text);
    b.setToolTipText(tip);
    b.addActionListener(e -> action.run());
    if (needsPosition)
      needPosition.add(b);
    return b;
  }

  private void help() {
    JOptionPane.showMessageDialog(this,
        "HOW TO READ THE PICTURE\n"
        + "  dancer                         a node of the doubly linked list = a Position\n"
        + "  name and costume         the element stored in the node\n"
        + "  arm on the right              the node's next reference; the hand rests on the node it points to\n"
        + "  arm on the left                the node's prev reference\n"
        + "  grey figures at the ends   the header and trailer sentinels (element = null)\n"
        + "  dancer one step forward  a node that is not yet (or no longer) linked from both sides\n"
        + "  grey figure at the bottom  a removed node: its position is invalid\n"
        + "  glowing arm                    the reference changed by the line of code that has just run\n\n"
        + "HOW TO USE IT\n"
        + "  1. Type a name and choose woman or man: this is the element e.\n"
        + "  2. Click a dancer to choose the position p.\n"
        + "  3. Press an operation. Its real code is shown on the right.\n"
        + "  4. Use Next step and Back to move one line of code at a time, Play to watch it,\n"
        + "      or Skip to end to jump to the result.\n"
        + "  5. Remove a dancer, then click the grey figure at the bottom and try to use it:\n"
        + "      the list throws an exception because the position is no longer valid.\n\n"
        + "RUNNING TIMES (n dancers)\n"
        + "  size, isEmpty, first, last, before, after, addFirst, addLast,\n"
        + "  addBefore, addAfter, set, remove: all O(1).   Traversal: O(n).   Space: O(n).",
        "Kochari Line", JOptionPane.INFORMATION_MESSAGE);
  }

  public static void main(String[] args) {
    SwingUtilities.invokeLater(() -> new KochariApp().setVisible(true));
  }
}
