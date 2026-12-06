# Kochari Line

A visualization of the **positional list** implemented with a **doubly linked list**
(CS121 Data Structures, group project).

Group members: Ani Manukyan, Maria Musheghyan

The list is shown as a line of dancers of the Armenian folk dance Kochari.

| In the picture | In the data structure |
|---|---|
| a dancer | a node of the doubly linked list, which is also a `Position` |
| the dancer's name and taraz | the element stored in the node |
| the arm on the right | the node's `next` reference (the hand rests on the node it points to) |
| the arm on the left | the node's `prev` reference |
| the grey figures at the two ends | the `header` and `trailer` sentinels |
| a dancer standing one step forward | a node that is not linked from both sides yet (or any more) |
| a grey figure in the bottom row | a removed node; its position is invalid |
| a glowing arm | the reference changed by the line of code that has just run |

## Requirements

Java JDK 11 or newer (tested with OpenJDK 17). No other libraries are needed:
the application uses only Swing, which is part of the JDK.

Check with:

    java -version
    javac -version

## How to run

Linux / macOS:

    ./run.sh

Windows: double-click `run.bat`, or run it from the command prompt.

By hand, from this folder:

    mkdir out
    javac -d out src/*.java
    java -cp out KochariApp

## How to use

1. Press **Demo line** to start with five dancers, or add your own with `addFirst(e)` / `addLast(e)`.
   The new dancer `e` is described by the name field and the woman / man choice.
2. Click a dancer to choose the position `p` (a gold circle appears under it).
3. Press an operation. Its code appears on the right and the current line is highlighted.
4. Control the steps:
   - **Next step** / **Back**: one line of code at a time, in both directions
   - **Skip to end**: jump straight to the result
   - **Play** and the speed slider: watch the steps automatically
   - **Restart**: go back to the first step of the operation
   - the *new operations* box chooses what happens when an operation is pressed:
     step by step, play automatically, or skip all steps
5. To see an invalid position: remove a dancer, click the grey figure that appears in the bottom
   row and try any operation with it. `validate` throws `IllegalArgumentException`, and
   `p.getElement()` throws `IllegalStateException`.

Supported operations: `addFirst`, `addLast`, `addBefore`, `addAfter`, `set`, `remove`,
`first`, `last`, `before`, `after`, `getElement`, `size`, `isEmpty`, and a traversal of the
whole line with a cursor.

## Files

| File | What it is |
|---|---|
| `src/Position.java` | the Position interface from the lectures |
| `src/PositionalList.java` | the PositionalList interface from the lectures |
| `src/LinkedPositionalList.java` | the doubly linked implementation from the lectures, plus `snap(...)` calls that record a picture of the list after each line |
| `src/Step.java` | one recorded picture of all the nodes |
| `src/Tracer.java` | the interface through which the list hands out its pictures |
| `src/Dancer.java` | the element type stored in the list |
| `src/SourceCode.java` | the code and the explanations shown on the right |
| `src/DancerPainter.java` | draws a dancer in taraz |
| `src/LinePanel.java` | the stage: places the dancers, draws the arms, animates the changes |
| `src/CodePanel.java` | the code panel with the highlighted line |
| `src/KochariApp.java` | the window, the buttons and the step controls (contains `main`) |

## How it works

When an operation is pressed, the real method of `LinkedPositionalList` runs to the end.
After every line, the list takes a picture of all its nodes (a `Step`). The window then shows
these pictures one by one. Because the pictures are stored, the steps can be played forward,
backward, or skipped.
