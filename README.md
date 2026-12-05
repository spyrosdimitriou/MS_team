# MS Classroom

A desktop course-management system (a simple Moodle) written in plain Java Swing.
Final team project for **ITC 2205 Software Engineering Practices**, Fall 2026, DEREE - The American College of Greece.

**Team (MS team):** Spyridon Dimitriou, Melina Rosca  -  **Instructor:** Evgenia Vagianou

## What it does

| Role | Can do |
|---|---|
| Administrator | Create and delete users, reset passwords, create courses, assign a teacher, enrol students |
| Teacher | See the students of each course, write the course info, post announcements, set assignments, grade work with feedback |
| Student | Read course info and announcements, hand in assignments, see grades and feedback |
| Teacher and student | **Calendar** of the assignment deadlines of their courses, coloured by status, plus personal notes on any day (the team's own extra feature) |

All data is saved automatically to one file, `ms-classroom-data.ser`, in the folder the program is started from.

## Run it (ready-made jar)

You need **Java 17 or newer** installed (check with `java -version`).

```
java -jar dist/MS_Classroom.jar
```

On Windows you can usually also double-click `MS_Classroom.jar`. If that does not open it, use the command
above, because the double-click depends on how Java was installed.

### First login

| Username | Password | Role |
|---|---|---|
| `admin` | `admin123` | Administrator |
| `Evgenia` | `evgenia123` | Teacher (sample data) |
| `spyridon`, `melina` | `student123` | Students (sample data) |

The first time the program starts (no data file yet), it creates these accounts, three courses, one announcement
and one assignment. To start again from the beginning, close the program and delete `ms-classroom-data.ser`.
Usernames are not case-sensitive.

## Build it yourself

### With the build script (Windows PowerShell)
```
.\build.ps1
```
The script compiles the code, **runs the 50 automatic checks** and, only if they all pass, creates
`dist/MS_Classroom.jar`. If PowerShell refuses to run scripts, use:
```
powershell -ExecutionPolicy Bypass -File .\build.ps1
```

### In IntelliJ IDEA
1. Open this folder as a project (`src` and `test` are already source folders).
2. Run `Main` to start the application.
3. Run `SelfTest` to run the automatic checks - it must print `ALL TESTS PASSED`.

### By hand (any OS)
```
mkdir build
javac -encoding UTF-8 -d build $(find src -name "*.java")             # macOS / Linux
jar --create --file MS_Classroom.jar --main-class Main -C build .
```

## Tests

`test/SelfTest.java` walks through the whole system (login, users, courses, announcements, assignments,
calendar and notes, submissions, grading, saving and loading, deleting) and prints PASS or FAIL for each of its 50
checks. It needs no testing library.

## Project structure

```
src/
  Main.java                start of the program
  model/                   User (Admin, Teacher, Student), Course, Announcement, Assignment, Submission, enums
  mockdb/                  IDataStore - every data operation the screens may use
  mockdb/impl/             DataStoreImpl - data in memory, saved to the file after every change
  view/                    LoginFrame, MainFrame, Theme (colours, fonts, helpers)
  view/panels/             one class per screen, plus GradingDialog and SubmitDialog
  view/components/         reusable widgets (tables, buttons, cards, icons, dialogs)
test/SelfTest.java         automatic checks
tools/UmlGenerator.java    draws the UML class diagrams from the compiled code (not part of the app)
docs/                      technical documentation, UML diagrams, AI assistance log
build.ps1                  builds dist/MS_Classroom.jar
```

The screens use only the `IDataStore` interface, never the storage class directly, so the storage could be
replaced (for example by a SQL database) without changing any screen.

## Documentation

- [Technical documentation](docs/Technical_Documentation.md) - architecture, classes, rules, testing
- [Class diagram 1 - model and data layer](docs/uml/class_diagram_1_model_and_data.png)
- [Class diagram 2 - user interface](docs/uml/class_diagram_2_view.png)

## Technologies

Java 17 (tested with JDK 25), Swing, Java serialization, SHA-256 password hashing. No external libraries.
