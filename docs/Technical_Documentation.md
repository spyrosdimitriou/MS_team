# MS Classroom - Technical Documentation

**Course:** ITC 2205 Software Engineering Practices, Fall 2026, DEREE - The American College of Greece
**Team:** MS team - Spyridon Dimitriou, Melina Rosca
**Instructor:** Evgenia Vagianou
**Deliverable:** Progress Monitoring #3 - code UML and technical documentation
**Version:** 1 November 2026

---

## 1. Purpose of the system

MS Classroom is a desktop course-management system, a simple version of platforms such as Moodle or
Blackboard. It lets a school run its courses in one place:

- the **administrator** creates user accounts and courses, assigns a teacher to every course and enrols students;
- the **teacher** writes the course information, posts announcements, sets assignments and grades the work handed in;
- the **student** reads course information and announcements, hands in assignments and sees grades and feedback;
- teachers and students have a **calendar** that shows the due dates of the assignments of their courses
  (the extra functionality chosen by the team, see section 8). The administrator does not hand in or grade
  work, so the administrator has no calendar.

All data is kept on the local computer in one file, so the program runs without a database server or an
internet connection.

## 2. Technologies

| Item | Choice | Why |
|---|---|---|
| Language | Java 17 (developed and tested with JDK 25) | Taught in the programme, object-oriented, runs on every OS |
| User interface | Java Swing (part of the JDK) | No external libraries to install |
| Storage | Java object serialization to the file `ms-classroom-data.ser` | Simple, no database server needed |
| Passwords | SHA-256 hash (`java.security.MessageDigest`) | Passwords are never stored as plain text |
| IDE | IntelliJ IDEA | |
| Tests | `SelfTest` - a self-written test program (no JUnit needed) | Runs with the plain JDK |

The project uses **no external libraries**; everything comes from the standard JDK.

## 3. How to build, run and test

### In IntelliJ IDEA
1. Open the folder `MS team` as a project. The folders `src` and `test` are already marked as source folders.
2. Run `Main` (the class in `src/Main.java`) to start the application.
3. Run `SelfTest` (in `test/SelfTest.java`) to run the automatic checks.

### From the command line (Windows PowerShell)
```powershell
mkdir out
javac -encoding UTF-8 -d out (Get-ChildItem -Recurse src,test -Filter *.java).FullName
java -cp out Main                                    # start the application
java "-Djava.awt.headless=true" -cp out SelfTest     # run the automatic checks
```

### Runnable jar (deployment)
`build.ps1` compiles the application, runs `SelfTest` and, only if every check passes, packages the
classes into `dist/MS_Classroom.jar` with `Main` as the main class. Users start it with
`java -jar dist/MS_Classroom.jar` (Java 17 or newer). The tests are not included in the jar.

### First start and login
- The data file `ms-classroom-data.ser` is created in the folder the program is started from.
- If the file does not exist, the program creates the first data (`DataStoreImpl.seedData`): the
  administrator account `admin` / `admin123`, and, when `LOAD_SAMPLE_DATA = true`, one teacher
  (`Evgenia` / `evgenia123`), two students (`spyridon`, `melina` / `student123`), three courses,
  one announcement and one assignment.
- To start again with fresh data, close the program and delete `ms-classroom-data.ser`.

## 4. Architecture

The code is organised in **three layers**. Each layer only talks to the layer directly below it.

```
 +--------------------------------------------------------------+
 |  view           LoginFrame, MainFrame, Theme                 |   what the user sees
 |  view.panels    one class per screen + dialogs               |
 |  view.components reusable Swing widgets                      |
 +------------------------------+-------------------------------+
                                | calls only the interface
                                v
 +--------------------------------------------------------------+
 |  mockdb         IDataStore (interface)                       |   data access
 |  mockdb.impl    DataStoreImpl (maps in memory + file)        |
 +------------------------------+-------------------------------+
                                | stores
                                v
 +--------------------------------------------------------------+
 |  model          User, Admin, Teacher, Student, Course,       |   the data itself
 |                 Announcement, Assignment, Submission, enums  |
 +--------------------------------------------------------------+
```

**Layering rule:** the screens use only the `IDataStore` interface and never `DataStoreImpl`.
Only `Main` creates the `DataStoreImpl` object and hands it to the login window. Because of this, the
storage could be replaced (for example by a real SQL database) by writing a new class that implements
`IDataStore`, without changing a single screen.

### Packages

| Package | Contents | Responsibility |
|---|---|---|
| (default) | `Main` | Starts the program: theme, data store, login window |
| `model` | `User` (abstract), `Admin`, `Teacher`, `Student`, `Course`, `Announcement`, `Assignment`, `Submission` | The data of the system and its business rules |
| `model.enums` | `Role`, `SemesterEnum` | Fixed lists of values |
| `mockdb` | `IDataStore` | The contract between screens and data: every operation the screens may perform |
| `mockdb.impl` | `DataStoreImpl` | Keeps the data in memory, saves it to the file after every change, deletes related data (cascade) |
| `view` | `LoginFrame`, `MainFrame`, `AppMenuBar`, `Theme` | The two windows and the shared colours, fonts and helper methods |
| `view.panels` | `BasePanel`, `CoursePickerPanel`, the screens, `GradingDialog`, `SubmitDialog` | One class per screen |
| `view.components` | `DataTable`, `ObjectTableModel`, `RoundedButton`, `RoundedBorder`, `Card`, `CourseCard`, `ReaderCard`, `Chip`, `HintField`, `Icons`, `AppDialog`, `AppIcon`, `ModernComboUI`, `ModernScrollBarUI` | Reusable, restyled Swing components |

## 5. Class diagrams

The diagrams are generated from the compiled code by `tools/UmlGenerator.java`, so the attributes and
operations shown are exactly the ones in the code (see section 12 for how to regenerate them).

Notation: `+` public, `-` private, `#` protected, `~` package; underlined = static; italic = abstract;
hollow triangle = inheritance (dashed = implements an interface); filled diamond = composition;
dashed open arrow = uses / depends on.

### 5.1 Model and data layer

![Class diagram 1 - model and data layer](uml/class_diagram_1_model_and_data.png)

**Main points**

- **Inheritance:** `Admin`, `Teacher` and `Student` extend the abstract class `User`. `User` holds what all
  users have in common (id, full name, username, password hash, password check). Each subclass only
  implements the abstract method `getRole()`. This is also **polymorphism**: `MainFrame` asks
  `user.getRole()` and builds the menu for that role without knowing the concrete class.
- **Encapsulation:** all attributes are private; they are changed only through methods that enforce the
  rules, e.g. `User.setPassword` always hashes, `Submission.grade` stores grade and feedback together,
  `Course.getStudentIds()` returns a read-only set.
- **Interface:** `DataStoreImpl` implements `IDataStore` (dashed arrow). The 42 operations are listed once,
  in the interface.
- **Composition:** `DataStoreImpl` owns one `Database` object (a private nested class). `Database` holds one
  map per kind of object plus the id counter, and is the single object that is written to the file.
- **Associations by id:** objects refer to each other by id (`Course.teacherId`, `Course.studentIds`,
  `Announcement.courseId`, `Assignment.courseId`, `Submission.assignmentId`, `Submission.studentId`).
  This keeps every object small, avoids duplicate copies when saving, and lets `DataStoreImpl` delete
  related objects reliably. The multiplicities are shown on the lines, e.g. a course has 0..1 teacher and
  many students; a submission belongs to exactly one assignment and one student.

### 5.2 User interface (view layer)

![Class diagram 2 - user interface](uml/class_diagram_2_view.png)

**Main points**

- **Template for screens:** every screen extends the abstract class `BasePanel`, which builds the common
  layout (title, button toolbar, content area) and declares the abstract method `refresh()`. `MainFrame`
  calls `refresh()` every time a screen is shown, so the data on screen is always current.
- **Second level of inheritance:** the four teacher screens extend `CoursePickerPanel`, which adds the
  "Course" drop-down with the teacher's own courses and calls `onCourseChanged()` when the selection changes.
  The chosen course is shared (`CoursePickerPanel.currentCourse`), so all four open with the same course.
- **Student menu:** Dashboard, *My courses* with the sub-items Announcements, Assignments and Grades, and
  Calendar. These three screens extend `StudentCoursePanel`, which adds a Course drop-down with
  "All courses" and the student's courses; the course selected in My courses (shared through
  `StudentCoursePanel.setCurrentCourse`) is the one they open with.
- **Teacher menu:** Dashboard, *Courses* (a list of the teacher's courses) with the sub-items Course info,
  Students, Announcements and Assignments, and Calendar. Clicking Courses opens and closes the sub-items
  (`MainFrame.addSub`, `setGroupOpen`); a course card on the dashboard opens Courses with that course selected.
- **Composition:** `MainFrame` owns the screens of the logged-in role (a `Map<String, BasePanel>`) and
  shows one at a time with a `CardLayout`. It also owns the `AppMenuBar` (File and Help).
- **Reusable components:** tables, buttons, status pills, dialogs and icons are separate classes in
  `view.components`, so the look of the whole application is changed in one place (`Theme`).

## 6. Description of the classes

### 6.1 model

| Class | Responsibility |
|---|---|
| `User` (abstract) | Common data of every account. Stores only the SHA-256 hash of the password; `checkPassword` hashes the typed password and compares. |
| `Admin`, `Teacher`, `Student` | Concrete users; each returns its `Role`. |
| `Course` | Name, optional teacher id, course information text (`description`) and the set of enrolled student ids. |
| `Announcement` | Message posted by a teacher to one course; the time is set automatically. `edit` corrects title and message. |
| `Assignment` | Title, description, due date and maximum grade of work set for a course. `edit` changes all four (also used when the teacher drags it in the calendar). `isOverdue()` is true after the due date. |
| `Note` | A personal note a user writes on a calendar day (user id, date, text). Only its writer sees it. `edit` changes the text and / or the day. |
| `Submission` | A student's answer to an assignment, the time it was handed in, and - after grading - the grade and feedback. `resubmit` changes the answer, `grade` stores the result. |
| `Role` | ADMIN, TEACHER, STUDENT with the name shown on screen. |
| `SemesterEnum` | Semester 1-4. Prepared for a future version (courses per semester); not used yet. |

### 6.2 mockdb

| Class | Responsibility |
|---|---|
| `IDataStore` | The 42 operations the screens need (including the edit operations `updateUser`, `changeRole`, `renameCourse`, `updateAnnouncement`, `updateAssignment`, `updateNote`): users (including the "forgot password" requests `requestPasswordReset` and `getPasswordResetRequests`), courses, enrolments, announcements, assignments (including `getAssignmentsDueBetween` for the calendar), personal calendar notes (`addNote`, `removeNote`, `getNotesBetween`), submissions, login (`authenticate`) and new ids (`nextId`). |
| `DataStoreImpl` | Implements `IDataStore`. Data is held in `LinkedHashMap`s (fast lookup by id, stable order). After every change `persist()` writes the whole `Database` to a temporary file and then moves it over the real file, so a crash while saving cannot leave a half-written data file. On start `load()` reads the file; if there is none, `seedData()` creates the first data. |

### 6.3 view and view.panels

| Class | Role | Responsibility |
|---|---|---|
| `LoginFrame` | all | Login form; on success opens `MainFrame` for that user. |
| `MainFrame` | all | Sidebar menu built from the user's role, the screens, user card and log out. |
| `TabOrder` | all | The order of the Tab key in the main window: the fields, list and buttons of the screen on show, then the menu on the left, then round again (`BasePanel.tabOrder`, `MainFrame.tabOrder`). |
| `AppMenuBar` | all | Menu bar at the top of the window: *File* (Log out Ctrl+L, Exit Ctrl+Q) and *Help* (How to use F1, About). *How to use* shows a short guide for the role of the user (each menu entry, its sub-items and the keyboard shortcuts) in a formatted window (`AppDialog.page`). Alt+F / Alt+H open the menus from the keyboard. It only calls actions given by `MainFrame`. |
| `Theme` | all | Colours, fonts, date formats, styled fields/tables/buttons, message and form dialogs. |
| `DashboardPanel` | all | Home screen. Administrator: numbers and a "needs attention" list. Teacher and student: a coloured card per course (students, work to grade / to hand in, average), the "to grade / to hand in" list, upcoming deadlines (teacher) and the latest announcements. Every card is clickable and opens the related screen. |
| `UsersPanel` | admin | Search and filter users, add users, edit name, username and role (confirmed first; not for the logged-in admin), reset passwords, delete users. `showRole` sets the role filter (used by the dashboard). The "Password" column shows "Reset requested" for users who used "Forgot your password?". |
| `CoursesPanel` | admin | Create, rename (Edit) and delete courses, assign a teacher, enrol students with check boxes. |
| `TeacherCoursesPanel` | teacher | *Courses*: the teacher's courses with students, assignments and grading status. The selected course becomes the current course for the four screens under Courses. |
| `TeacherStudentsPanel` | teacher | Students of the selected course with work handed in and average grade. |
| `TeacherCourseInfoPanel` | teacher | Edit the course information students read. |
| `TeacherAnnouncementsPanel` | teacher | Post, edit and delete announcements. |
| `TeacherAssignmentsPanel` | teacher | Create, edit and delete assignments (one shared form, `assignmentForm`), open grading. |
| `GradingDialog` | teacher | Grade the submissions of one assignment: list of students with filters, the answer, grade and feedback, quick-grade buttons and "Save & next". |
| `StudentCoursesPanel` | student | Enrolled courses and their information. `selectCourse` is used by the dashboard course cards. |
| `StudentCoursePanel` | student | Base class of Announcements, Assignments and Grades: the Course drop-down (one course or all courses), shared between the three screens. |
| `StudentAnnouncementsPanel` | student | Announcements from all the student's courses, newest first. |
| `StudentAssignmentsPanel` | student | All assignments with status (Not submitted, Submitted, Graded, Overdue). |
| `SubmitDialog` | student | Read an assignment and hand in or update the answer. |
| `StudentGradesPanel` | student | Grades, percentages, feedback and the overall average. |
| `CalendarPanel` | teacher, student | Notes and (for teachers) deadlines can be dragged to another day; notes also have *Edit*. Month calendar with the deadlines of the user's courses, coloured by status, and the user's own notes (purple); the selected day's deadlines are listed on the right with an Open / Grade button, followed by "My notes" with *+ Add note* and *Delete*. Double-clicking a day also adds a note. |

### 6.4 view.components (new in this version)

| Class | Responsibility |
|---|---|
| `CourseCard` | Dashboard tile of one course: coloured header with the name (colour from `Theme.courseColor`), a grey line and status pills; clicking it opens the course (Courses for a teacher, My courses for a student). |
| `ReaderCard` | White card that shows one text to read (title, grey info line, text). Used for announcements and course info. |
| `RoundedBorder` | Rounded outline used around every table and text box, so they match the rounded dashboard cards. |

## 7. Main scenarios (how the classes work together)

**Login**
1. `LoginFrame` calls `store.authenticate(username, password)`.
2. `DataStoreImpl` finds the user by username (not case-sensitive) and calls `User.checkPassword`.
3. On success, `LoginFrame` closes and opens `new MainFrame(store, user)`. `MainFrame` reads
   `user.getRole()` and creates only the screens of that role.

**Forgot password**
1. In `LoginFrame` the user clicks *Forgot your password?* and types the username.
2. `store.requestPasswordReset(username)` marks that user (`User.requestPasswordReset()`) and saves. An
   unknown username is ignored, and the message shown is the same in both cases, so the form cannot be used
   to find out which usernames exist.
3. The administrator sees the request at the top of *Needs attention* on the dashboard and as
   "Reset requested" in *Users*, selects the user and presses *Reset password*.
4. `User.setPassword` stores the new password and clears the request. The administrator tells the user the
   new password.

**Teacher sets an assignment**
1. In `TeacherAssignmentsPanel` the teacher presses *New assignment*; a form opens (`Theme.askForm`).
2. The form is validated (title required, date `yyyy-mm-dd`, maximum grade 1-1000) and stays open with an
   error message until the input is correct.
3. A new `Assignment` with id from `store.nextId("a")` is passed to `store.addAssignment`, which saves the file.

**Student hands in work**
1. In `StudentAssignmentsPanel` the student opens an assignment; `SubmitDialog` shows it.
2. *Hand in* creates a `Submission` (first time) or calls `resubmit` (later), then `store.saveSubmission`.

**Teacher grades**
1. `GradingDialog` lists the course's students and their status; "To grade" shows only ungraded work.
2. The grade must be a number from 0 to the maximum grade. `Submission.grade(grade, feedback)` stores it and
   `store.saveSubmission` saves it. The student sees the result in *Grades* and on the dashboard.

**Checking deadlines in the calendar**
1. `CalendarPanel.refresh()` finds the user's courses (own courses for a teacher, enrolled courses for a
   student).
2. It asks `store.getAssignmentsDueBetween(courseIds, firstDay, lastDay)` for the six weeks shown and groups
   the result by due date.
3. Each day box (`DayCell`) draws its deadlines as coloured bars. The colour comes from the status word
   (`Theme.chipColors`): for a student "Not submitted", "Due today", "Overdue", "Submitted" or "Graded";
   for a teacher "N to grade", "All graded" or "No submissions".
4. `store.getNotesBetween(userId, firstDay, lastDay)` returns the user's own notes, drawn after the
   deadlines as purple bars. *+ Add note* (or a double-click on a day) asks for the text (1-500 characters)
   and calls `store.addNote`; *Delete* calls `store.removeNote` after a confirmation.
5. Clicking a day lists its deadlines on the right. *Open* (student) opens `SubmitDialog`; *Grade* (teacher)
   opens `GradingDialog`. The dashboard also shows the deadlines of the next 14 days and opens the calendar
   when one is clicked.

## 8. The extra functionality: deadline calendar

The team chose a calendar of deadlines as its own functionality because users of course platforms most
often need to answer "what is due and when?". It reuses the existing data (no new model class was needed):
one new data operation (`getAssignmentsDueBetween`), one new screen (`CalendarPanel`) and a new dashboard
card. It is covered by four new automatic checks in `SelfTest` (deadline inside the range, on the last day of
the range, outside the range, and of a course the user does not belong to).

### Changes after user testing (13 November 2026)
- **Edit everywhere:** users (name, username), courses (name), announcements, assignments (title, description,
  due date, maximum grade) and calendar notes (text, day) can be corrected with an *Edit* button. The edit
  form is the create form filled in, with the same checks.
- **Drag and drop in the calendar:** a note can be dragged to another day; a teacher can also drag a deadline
  (after a confirmation, because students see the new date). The day under the mouse is highlighted.
- **Dashboard (administrator):** *Teachers* and *Students* open *Users* with that role already selected.
- **Keyboard:** Tab goes round one fixed loop and ends where it started: the fields of the screen
  (search, filters, course drop-down), the list row by row, the buttons of the screen, then the menu on the
  left, then back to the first field (`view.TabOrder`). Opening a screen puts the focus on its first field. This works the same for every role. On the
  dashboard Tab stops on every number card, course card and list row, and Enter opens it like a click
  (`Theme.keyboardClick`, blue ring from `Theme.paintFocusRing`). In the calendar Tab goes day by day and,
  after the last day of the month, on to the day's notes and buttons; the arrow keys move a day or a week
  and Enter adds a note (`CalendarPanel.gridKeys`).
  Inside a list Tab selects the next row and Shift+Tab the previous one (`Theme.tabThroughRows`). Before,
  a table kept the Tab key and moved between its cells in a loop. Text boxes pass Tab on instead of typing
  it; the focused button shows a blue ring and Enter presses it.
- **Student course cards** on the dashboard open *My courses* with that course selected and its info shown.
- **Course colours on every screen:** the colour of a course (`Theme.courseColor`) is shown as a dot next
  to the course name in all tables and in the teacher's course drop-down, and as the left edge of its
  deadlines in the calendar. The colours follow the course list (sorted by name): purple, red, blue,
  orange, then teal, green, pink and indigo (`Theme.setCourses`, refreshed each time a screen is shown).

### User interface improvements in the same version
- Dates are always shown in English (`Locale.ENGLISH`), also on computers set to Greek.
- New login window: logo, wrapped description, feature list, centred form and full-width sign-in button.
- "Light & airy" look: white sidebar with the app logo and a "MENU" heading, the active menu entry as a
  light blue pill, white cards with a soft shadow; the window is 1280 x 760.
- Dashboard shows today's date and, for teachers and students, a coloured card per course and the upcoming
  deadlines.
- Tables and text boxes have rounded borders; announcements and course info are read in a `ReaderCard`
  instead of an empty grey box.

## 9. Business rules

| Rule | Where it is enforced |
|---|---|
| Usernames are unique and not case-sensitive | `UsersPanel.addUser`, `DataStoreImpl.findUserByUsername` |
| Passwords have at least 4 characters and are stored only as a SHA-256 hash | `UsersPanel`, `User.hash` |
| The administrator cannot delete the account they are logged in with | `UsersPanel.deleteUser` |
| A "forgot password" request stays open until the administrator sets a new password; the login window never reveals whether a username exists | `User.setPassword`, `LoginFrame.forgotPassword` |
| A course has at most one teacher; teachers see only their own courses | `Course.teacherId`, `getCoursesByTeacher` |
| Students see only the courses they are enrolled in, and the announcements and assignments of those courses | `getCoursesByStudent` and the student screens |
| A student may change the answer until it is graded; graded work is locked | `SubmitDialog` |
| Work handed in after the due date is accepted but marked overdue | `Assignment.isOverdue`, `SubmitDialog` |
| A grade is between 0 and the assignment's maximum grade | `GradingDialog` |
| When an assignment is edited, its maximum grade cannot be lower than a grade already given | `TeacherAssignmentsPanel.assignmentForm` |
| Only the teacher can move a deadline (with a confirmation); everyone can move their own notes | `CalendarPanel.canMove`, `moveTo` |
| An edited username must still be unique | `UsersPanel.editUser` |
| Changing a role is confirmed; a former teacher's courses get no teacher, a former student leaves all courses and their submissions are deleted; the logged-in administrator cannot change their own role (so there is always an administrator) | `DataStoreImpl.changeRole`, `UsersPanel.editUser` |
| Deleting a student deletes their submissions and enrolments; deleting a teacher leaves their courses without a teacher | `DataStoreImpl.removeUser` |
| Deleting a course deletes its announcements, assignments and submissions; deleting an assignment deletes its submissions | `DataStoreImpl.removeCourse`, `removeAssignment` |
| Every change is saved to the file immediately | `DataStoreImpl.persist` |
| Calendar notes are private: only the user who wrote a note sees it; deleting a user deletes their notes | `getNotesBetween`, `DataStoreImpl.removeUser` |
| Teachers and students see in the calendar only the deadlines of their own courses | `CalendarPanel.courses`, `getAssignmentsDueBetween` |

## 10. Data storage

- All objects implement `Serializable` and have `serialVersionUID = 1L`, so adding a new field to a
  class does not make old data files unreadable (the new field is simply empty in old data; see
  `Course.getDescription`, which turns a missing value into an empty text).
- The file is written in two steps (temporary file, then move), see section 6.2.
- The notes map of `Database` is not `final` and is reached through `DataStoreImpl.notes()`: a data file
  saved before notes existed loads with `notes = null` (Java does not run field initialisers when it loads
  an object), and `notes()` then creates an empty map. Old data files therefore keep working.
- If the file cannot be read (for example it is damaged), the program reports it in the console and
  starts with fresh data.

## 11. Testing

`test/SelfTest.java` creates a data store with a temporary data file, runs the complete story of the
system and prints PASS or FAIL for each check. The 50 checks cover:

- login: correct password, wrong password, unknown user, username not case-sensitive;
- users and courses: teacher and student lists, a course without teacher is not shown to a teacher,
  the assigned teacher and the enrolled student see the course;
- announcements and assignments are visible to the right users, overdue rule;
- forgot password: a request is listed for the administrator, an unknown username is ignored, a new
  password closes the request;
- calendar: deadlines inside the range, on the last day, outside the range and of other courses;
- role change: teacher to student (course loses its teacher, same password) and student to teacher (leaves the course, submissions deleted);
- editing: rename a course, edit a user, an announcement, move an assignment's due date and a note's day;
- notes: shown to their writer, hidden from other users, deleted, kept after a restart, removed with the user;
- submissions: first submission, re-submission, grade and feedback stored;
- persistence: user, grade and enrolment are still there after the data is saved and loaded again;
- deletes: deleting a student, a teacher or a course removes or updates the related data.

Last run (13 November 2026, JDK 25): **50 of 50 passed - ALL TESTS PASSED.**
The user interface is tested manually with the three roles (test cases and screenshots are part of the
final report).

## 12. Regenerating the class diagrams

After changing the code, compile it into `out` and run the generator from the project folder:
```powershell
javac -encoding UTF-8 -d out (Get-ChildItem -Recurse src,test -Filter *.java).FullName
javac -encoding UTF-8 -cp out -d out tools/UmlGenerator.java
java -cp out UmlGenerator docs/uml out
```
The generator prints a warning for every class that is not on a diagram yet (for example a new screen);
its position is then added in `UmlGenerator.viewDiagram()` or `domainDiagram()`.

## 13. Known limitations and possible improvements

- Single computer: the data file is not shared over a network (a real database would allow that; only a new
  `IDataStore` implementation would be needed).
- Passwords are hashed without a salt; a production system would use a salted, slow hash such as PBKDF2.
- A username cannot be changed in the application.
- Answers are text only; file attachments are not supported.
- `SemesterEnum` is prepared but not used yet.
