# Command pattern in a Java text editor

The **Command pattern** is a behavioral design pattern that turns a request into an object. In this Swing editor, each click on Copy, Cut, or Paste creates a command. The editor can execute all three through the same method and save individual operations for Undo.

The key idea is that **each command object can remember what the text looked like before it ran**. That gives the editor enough information to reverse a sequence of edits.

## What problem does this solve?

Imagine putting all the editing logic directly in one class.

```java
class Editor {
    void copy() { /* Copy the selection */ }
    void cut() { /* Remove the selection */ }
    void paste() { /* Insert clipboard text */ }
    void undo() { /* Which edit ran last, and what did it change? */ }
}
```

Every new feature, such as Delete or Replace, adds another operation to the editor. To support Undo, the editor also needs a record of what each operation changed. Packaging a request as an object lets the editor keep that record alongside the code that performed the edit. Commands can also be passed around or queued for later execution. This example runs them immediately.

## Where to start

```text
command/
├── Main.java
├── commands/
│   ├── Command.java
│   ├── CommandHistory.java
│   ├── CopyCommand.java
│   ├── CutCommand.java
│   └── PasteCommand.java
└── editor/
    └── Editor.java
```


[Main.java](Main.java) creates an `Editor` and calls `init()`. To follow the pattern, start with the button listeners in [Editor.java](editor/Editor.java#L29). You can skip the Swing layout code on the first pass.

| Pattern role | Code | Responsibility |
| --- | --- | --- |
| Client | [Main.java](Main.java) and `Editor.init()` | Set up the editor and wire each button to its action. |
| Invoker | [Editor.executeCommand()](editor/Editor.java#L64) | Run a command and decide whether to keep it. |
| Command | [Command.java](commands/Command.java) | Define `execute()` and share the backup and undo logic. |
| Concrete commands | [CopyCommand](commands/CopyCommand.java), [CutCommand](commands/CutCommand.java), [PasteCommand](commands/PasteCommand.java) | Implement individual editing operations. |
| Receiver | [Editor](editor/Editor.java) and its `JTextArea` | Hold the clipboard and text that commands operate on. |
| History | [CommandHistory.java](commands/CommandHistory.java) | Store commands in the order they ran and retrieve the most recent one first. |

The editor plays several roles here. It creates commands in its listeners, invokes them, and provides access to the text and clipboard.

### Class relationships

```mermaid
classDiagram
    class Command {
        <<abstract>>
        +Editor editor
        -String backup
        ~backup()
        +undo()
        +execute() boolean
    }
    class Editor {
        +JTextArea textField
        +String clipboard
        -CommandHistory history
        +init()
        -executeCommand(Command)
        -undo()
    }
    class CommandHistory {
        -Stack~Command~ history
        +push(Command)
        +pop() Command
        +isEmpty() boolean
    }
    Main --> Editor : creates
    Editor --> Command : executes
    Editor *-- CommandHistory
    CommandHistory o-- Command : stores
    Command --> Editor : accesses
    Command <|-- CopyCommand
    Command <|-- CutCommand
    Command <|-- PasteCommand
```

### What every command inherits

[Command.java](commands/Command.java) is abstract. Its constructor and execution contract look like this inside the class.

```java
public Editor editor;

Command(Editor editor) {
    this.editor = editor;
}

public abstract boolean execute();
```

Each subclass calls `super(editor)` to initialize the inherited editor reference. All commands share the same editor, while each instance has its own private `backup` field. The abstract method requires every concrete command to supply its own execution logic.

## Follow one click through the code

Suppose the text is `Hello World`. Select `World` and click the button labeled **Ctrl+X**.

### 1. The listener creates a command

The [Cut listener](editor/Editor.java#L36) runs this line.

```java
executeCommand(new CutCommand(editor));
```

The constructor calls `super(editor)`, so the command has a reference to the same editor you're using. Creating the object prepares the request. Calling `execute()` performs the edit.

### 2. The editor invokes the command

```java
private void executeCommand(Command command) {
    if (command.execute()) {
        history.push(command);
    }
}
```

The parameter has type `Command`. Java uses the object's actual type to choose which implementation of `execute()` runs. In this case, it calls `CutCommand.execute()`. This is **runtime polymorphism**.

The boolean answers one question in this project — **should the editor save this command for Undo?** A successful Copy returns `false` because it leaves the document text unchanged. Other implementations of the Command pattern can use a different return type.

### 3. Cut saves the original text and removes the selection

After checking the selection, [CutCommand.execute()](commands/CutCommand.java#L13) runs these lines.

```java
backup();
String source = editor.textField.getText();
editor.clipboard = editor.textField.getSelectedText();
editor.textField.setText(cutString(source));
return true;
```

- `backup()` saves the entire string `"Hello World"` in this command object.
- The editor's clipboard receives `"World"`.
- `cutString()` joins the text before the selection (`"Hello "`) with the text after it (`""`). The trailing space remains.
- Returning `true` tells the editor to push this exact `CutCommand` object onto the history stack.

Here is how [cutString()](commands/CutCommand.java#L24) uses the selection boundaries.

```java
private String cutString(String source) {
    String start = source.substring(0, editor.textField.getSelectionStart());
    String end = source.substring(editor.textField.getSelectionEnd());
    return start + end;
}
```

For `"Hello World"`, the selection starts at index 6 and ends at 11. Java excludes the end index, so `substring(0, 6)` keeps the space at index 5. For a selection in the middle of a sentence, the second substring preserves everything after the selection.

### 4. Undo restores the saved text

The **Ctrl+Z** button calls [Editor.undo()](editor/Editor.java#L72) directly.

```java
private void undo() {
    if (history.isEmpty())
        return;

    Command command = history.pop();
    if (command != null)
        command.undo();
}
```

The editor pops the most recent command. That object inherits the following methods from [Command.java](commands/Command.java#L5).

```java
private String backup;

void backup() {
    backup = editor.textField.getText();
}

public void undo() {
    editor.textField.setText(backup);
}
```

The text is now `"Hello World"` again. The clipboard still contains `"World"` because the backup only stores document text.

## How Copy, Cut, and Paste differ

| Button | What the command does | When it enters history |
| --- | --- | --- |
| [Ctrl+C](commands/CopyCommand.java) | Assigns the selected text to `editor.clipboard`. | Never. Copy returns `false`. |
| [Ctrl+X](commands/CutCommand.java) | Saves the text, copies the selection, and removes it from the document. | After cutting a selection. |
| [Ctrl+V](commands/PasteCommand.java) | Saves the text and inserts the clipboard contents at the current caret position. | After inserting text. A null or empty clipboard returns `false`. |

These labels refer to the on-screen buttons. The listeners in `Editor.init()` handle button clicks. The example uses its own clipboard field.

### Copy and Paste side by side

The listeners pass each new object to the same method.

```java
// Copy button
executeCommand(new CopyCommand(editor));

// Paste button
executeCommand(new PasteCommand(editor));
```

[CopyCommand.execute()](commands/CopyCommand.java#L12) only needs two lines.

```java
public boolean execute() {
    editor.clipboard = editor.textField.getSelectedText();
    return false;
}
```

Select `World` in `"Hello World"` and click Copy. The clipboard now holds `"World"`, the text remains `"Hello World"`, and the history stays unchanged.

[PasteCommand.execute()](commands/PasteCommand.java#L13) checks the clipboard before saving a snapshot.

```java
public boolean execute() {
    if (editor.clipboard == null || editor.clipboard.isEmpty())
        return false;

    backup();
    editor.textField.insert(editor.clipboard, editor.textField.getCaretPosition());
    return true;
}
```

If the document contains `"Hello "` and the caret is at position 6, Paste saves `"Hello "` and inserts `"World"` at that position. The result is `"Hello World"`.

### How history stores the result

```java
public class CommandHistory {
    private Stack<Command> history = new Stack<>();

    public void push(Command c) {
        history.push(c);
    }

    public Command pop() {
        return history.pop();
    }

    public boolean isEmpty() {
        return history.isEmpty();
    }
}
```

`push()` adds the command that just ran. Before Undo calls `pop()`, it checks `isEmpty()` to avoid removing an item from an empty stack. Popping removes and returns the command, so the next Undo reaches the previous edit.

## Why create a new command for every click?

Try this sequence with the cursor at the end for each Paste. The history column lists the oldest command first. The rightmost command is the next one Undo will pop.

| Action | Editor text | History |
| --- | --- | --- |
| Type the starting text | `"Hello World"` | Empty |
| Cut `World` | `"Hello "` | Cut |
| Paste once | `"Hello World"` | Cut → Paste 1 |
| Paste again | `"Hello WorldWorld"` | Cut → Paste 1 → Paste 2 |
| Undo | `"Hello World"` | Cut → Paste 1 |
| Undo | `"Hello "` | Cut |
| Undo | `"Hello World"` | Empty |

[CommandHistory](commands/CommandHistory.java) uses a `Stack<Command>`, which follows **last in, first out (LIFO)**. Just before the first Undo, the stack holds three objects.

```text
Top     Paste 2    backup = "Hello World"
        Paste 1    backup = "Hello "
Bottom  Cut        backup = "Hello World"
```

Consider what would happen if the listener reused a single instance.

```java
PasteCommand paste = new PasteCommand(editor);
executeCommand(paste);
executeCommand(paste);
```

If both Paste clicks reused one `PasteCommand` instance, both stack entries would point to the same object. The second call to `backup()` would overwrite the first snapshot. With a fresh object per click, each Paste keeps its own snapshot.

## Adding a Clear All command

As an exercise, imagine adding this class in the `commands` package. It uses the same backup mechanism as Cut and Paste.

```java
package com.kunal.designpatterns.behavioral.command.commands;

import com.kunal.designpatterns.behavioral.command.editor.Editor;

public class ClearCommand extends Command {
    public ClearCommand(Editor editor) {
        super(editor);
    }

    @Override
    public boolean execute() {
        if (editor.textField.getText().isEmpty())
            return false;

        backup();
        editor.textField.setText("");
        return true;
    }
}
```

Inside `Editor.init()`, after the local `editor` variable is declared, the button could be wired like this.

```java
JButton clearButton = new JButton("Clear All");
clearButton.addActionListener(e -> executeCommand(new ClearCommand(editor)));
buttons.add(clearButton);
```

The new action works with the existing `executeCommand()`, history stack, and `undo()`. This illustrates the **Open/Closed Principle** in the execution and history code. Adding an operation requires a new command and UI wiring while the shared execution logic stays unchanged.

## Limitations of this example

- **Cut with no selection can throw an exception.** [CutCommand.java](commands/CutCommand.java#L14) calls `isEmpty()` on the result of `getSelectedText()`, which can be `null`. A safer guard would be the following.

  ```java
  String selectedText = editor.textField.getSelectedText();
  if (selectedText == null || selectedText.isEmpty())
      return false;
  ```

- **Typing bypasses command history.** If you paste, type more text, and then click Undo, the editor restores the entire pre-paste snapshot. That also removes the later typing.
- **Backups contain only text.** Undo does not restore the clipboard, caret, or selection. Keeping a full text snapshot for every edit can also use substantial memory for large documents.

The pattern's main benefit here is that the editor can run and undo different actions through a shared contract. Each command knows how to perform its own action and carries the state needed to reverse that particular edit.

## Interview recap

> The Command pattern turns a request into an object. In this editor, Copy, Cut, and Paste implement the same execute method. Cut and Paste save the previous text before editing it. The editor keeps those command objects on a stack, so Undo can pop the most recent edit and restore its snapshot.

| Concept | Where to see it |
| --- | --- |
| Encapsulation | Each concrete command groups an operation with its state. |
| Abstraction | The abstract `Command` class defines the shared contract. |
| Polymorphism | `command.execute()` runs the implementation chosen at runtime. |
| Loose coupling | The button listeners choose concrete commands. The execution and history methods only depend on `Command`. |
| Undo and LIFO | The last command pushed is the first one popped and undone. |
| Extensibility | `ClearCommand` can use the same execution and undo code. |
