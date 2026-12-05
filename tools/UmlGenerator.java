import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.font.TextAttribute;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Helper tool, NOT part of MS Classroom. It draws the UML class diagrams of the project as PNG images.
 * The attributes and operations in the boxes are read from the compiled classes (Java reflection),
 * so the diagrams always match the code. Only the position of each box and the arrows between the
 * boxes are written by hand below.
 *
 * How to run it (from the project folder, after compiling the app into "out"):
 *   javac -d out -cp out tools/UmlGenerator.java
 *   java -cp out UmlGenerator docs/uml out
 */
public class UmlGenerator {

    // ======================= drawing settings =======================
    private static final int SCALE = 2;                 // 2 = sharp image (each pixel drawn as 2x2)
    private static final Font NAME_FONT = new Font("Segoe UI", Font.BOLD, 14);
    private static final Font STEREO_FONT = new Font("Segoe UI", Font.ITALIC, 11);
    private static final Font MEMBER_FONT = new Font("Segoe UI", Font.PLAIN, 12);
    private static final Font LABEL_FONT = new Font("Segoe UI", Font.ITALIC, 11);
    private static final Font TITLE_FONT = new Font("Segoe UI", Font.BOLD, 22);
    private static final Color INK = new Color(0x1F2937);
    private static final Color LINE = new Color(0x4B5563);
    private static final Color HEADER_MODEL = new Color(0xDBEAFE);
    private static final Color HEADER_DATA = new Color(0xDCFCE7);
    private static final Color HEADER_VIEW = new Color(0xEDE9FE);
    private static final Color HEADER_UI = new Color(0xFEF3C7);
    private static final Color HEADER_ENUM = new Color(0xFCE7F3);
    private static final int LINE_H = 17;
    private static final int PAD = 8;

    enum Detail { FULL, NAME }

    enum Kind { EXTENDS, IMPLEMENTS, ASSOC, COMPOSE, DEPEND }

    /** One class box on the diagram. */
    static class Box {
        final String className;
        final int x;
        final int y;
        final Detail detail;
        final Color header;
        String title;
        String stereotype;
        boolean italicTitle;
        final List<Member> fields = new ArrayList<>();
        final List<Member> methods = new ArrayList<>();
        int w;
        int h;

        Box(String className, int x, int y, Detail detail, Color header) {
            this.className = className;
            this.x = x;
            this.y = y;
            this.detail = detail;
            this.header = header;
        }

        double cx() {
            return x + w / 2.0;
        }

        double cy() {
            return y + h / 2.0;
        }
    }

    /** One line inside a box, e.g. "- name : String". */
    static class Member {
        final String text;
        final boolean isStatic;
        final boolean isAbstract;
        final boolean note;

        Member(String text, boolean isStatic, boolean isAbstract, boolean note) {
            this.text = text;
            this.isStatic = isStatic;
            this.isAbstract = isAbstract;
            this.note = note;
        }
    }

    /** One arrow. Waypoints (x, y pairs) let a line go around boxes. */
    static class Edge {
        final String from;
        final String to;
        final Kind kind;
        final String label;
        final String fromMult;
        final String toMult;
        final int[] via;

        Edge(String from, String to, Kind kind, String label, String fromMult, String toMult, int... via) {
            this.from = from;
            this.to = to;
            this.kind = kind;
            this.label = label;
            this.fromMult = fromMult;
            this.toMult = toMult;
            this.via = via;
        }
    }

    /** A titled frame drawn behind a group of boxes (a UML package). */
    static class Frame {
        final String title;
        final int x;
        final int y;
        final int w;
        final int h;

        Frame(String title, int x, int y, int w, int h) {
            this.title = title;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }
    }

    /** One complete diagram. */
    static class Diagram {
        final String title;
        final Map<String, Box> boxes = new LinkedHashMap<>();
        final List<Edge> edges = new ArrayList<>();
        final List<Frame> frames = new ArrayList<>();

        Diagram(String title) {
            this.title = title;
        }

        void box(String className, int x, int y, Detail d, Color header) {
            boxes.put(simple(className), new Box(className, x, y, d, header));
        }

        void edge(String from, String to, Kind kind) {
            edges.add(new Edge(from, to, kind, null, null, null));
        }

        void edge(String from, String to, Kind kind, String label, String fromMult, String toMult, int... via) {
            edges.add(new Edge(from, to, kind, label, fromMult, toMult, via));
        }
    }

    // ======================= the two diagrams =======================

    /** Diagram 1: the model classes and the data layer, with all attributes and operations. */
    static Diagram domainDiagram() {
        Diagram d = new Diagram("MS Classroom - class diagram 1: model and data layer");
        d.frames.add(new Frame("mockdb", 20, 60, 560, 1420));
        d.frames.add(new Frame("model", 610, 60, 1500, 1420));
        d.box("mockdb.IDataStore", 40, 100, Detail.FULL, HEADER_DATA);
        d.box("mockdb.impl.DataStoreImpl", 40, 900, Detail.FULL, HEADER_DATA);
        d.box("mockdb.impl.DataStoreImpl$Database", 40, 1240, Detail.FULL, HEADER_DATA);

        d.box("model.User", 990, 100, Detail.FULL, HEADER_MODEL);
        d.box("model.enums.Role", 1490, 100, Detail.FULL, HEADER_ENUM);
        d.box("model.enums.SemesterEnum", 1790, 100, Detail.FULL, HEADER_ENUM);
        d.box("model.Admin", 650, 510, Detail.FULL, HEADER_MODEL);
        d.box("model.Teacher", 990, 510, Detail.FULL, HEADER_MODEL);
        d.box("model.Student", 1330, 510, Detail.FULL, HEADER_MODEL);
        d.box("model.Course", 650, 680, Detail.FULL, HEADER_MODEL);
        d.box("model.Announcement", 650, 1110, Detail.FULL, HEADER_MODEL);
        d.box("model.Assignment", 1090, 800, Detail.FULL, HEADER_MODEL);
        d.box("model.Submission", 1650, 680, Detail.FULL, HEADER_MODEL);
        d.box("model.Note", 1690, 300, Detail.FULL, HEADER_MODEL);

        d.edge("Admin", "User", Kind.EXTENDS);
        d.edge("Teacher", "User", Kind.EXTENDS);
        d.edge("Student", "User", Kind.EXTENDS);
        d.edge("User", "Role", Kind.DEPEND, "getRole()", null, null);
        d.edge("DataStoreImpl", "IDataStore", Kind.IMPLEMENTS);
        d.edge("DataStoreImpl", "DataStoreImpl.Database", Kind.COMPOSE, "db", "1", "1");
        d.edge("Course", "Teacher", Kind.ASSOC, "taught by (teacherId)", "*", "0..1");
        d.edge("Course", "Student", Kind.ASSOC, "enrolls (studentIds)", "*", "*", 1380, 740);
        d.edge("Announcement", "Course", Kind.ASSOC, "posted in (courseId)", "*", "1");
        d.edge("Assignment", "Course", Kind.ASSOC, "set for (courseId)", "*", "1");
        d.edge("Submission", "Assignment", Kind.ASSOC, "answers (assignmentId)", "*", "1");
        d.edge("Submission", "Student", Kind.ASSOC, "handed in by (studentId)", "*", "1");
        d.edge("Note", "User", Kind.ASSOC, "written by (userId)", "*", "1", 1390, 330);
        return d;
    }

    /** Diagram 2: the user interface classes (names only) and how they depend on each other. */
    static Diagram viewDiagram() {
        Diagram d = new Diagram("MS Classroom - class diagram 2: user interface (view layer)");
        d.frames.add(new Frame("view", 280, 60, 960, 485));
        d.frames.add(new Frame("view.components", 1270, 60, 760, 485));
        d.frames.add(new Frame("view.panels", 20, 560, 2010, 730));
        d.box("Main", 40, 100, Detail.FULL, HEADER_VIEW);
        d.box("mockdb.IDataStore", 47, 470, Detail.NAME, HEADER_DATA);
        d.box("view.LoginFrame", 310, 100, Detail.FULL, HEADER_VIEW);
        d.box("view.MainFrame", 620, 100, Detail.FULL, HEADER_VIEW);
        d.box("view.Theme", 1060, 110, Detail.NAME, HEADER_VIEW);
        d.box("view.AppMenuBar", 1030, 230, Detail.NAME, HEADER_VIEW);
        d.box("view.TabOrder", 1030, 340, Detail.NAME, HEADER_VIEW);

        String[] comps = {"AppDialog", "AppIcon", "Card", "Chip", "CourseCard", "DataTable", "HintField", "Icons",
                "ModernComboUI", "ModernScrollBarUI", "ObjectTableModel", "ReaderCard", "RoundedBorder",
                "RoundedButton"};
        for (int i = 0; i < comps.length; i++) {
            d.box("view.components." + comps[i], 1295 + (i % 3) * 245, 110 + (i / 3) * 66, Detail.NAME, HEADER_UI);
        }

        // BasePanel on the left; its subclasses in a column, joined by one vertical line (x = 390)
        d.box("view.panels.BasePanel", 40, 620, Detail.FULL, HEADER_VIEW);
        String[] direct = {"DashboardPanel", "UsersPanel", "CoursesPanel", "TeacherCoursesPanel", "StudentCoursesPanel",
                "CalendarPanel"};
        for (int i = 0; i < direct.length; i++) {
            int y = 600 + i * 50;
            d.box("view.panels." + direct[i], 420, y, Detail.NAME, HEADER_VIEW);
            d.edge(direct[i], "BasePanel", Kind.EXTENDS, null, null, null, 390, y + 16, 390, 697);
        }
        // CoursePickerPanel and the four teacher screens, joined by one vertical line (x = 1190)
        d.box("view.panels.CoursePickerPanel", 820, 600, Detail.FULL, HEADER_VIEW);
        String[] teacher = {"TeacherStudentsPanel", "TeacherCourseInfoPanel", "TeacherAnnouncementsPanel",
                "TeacherAssignmentsPanel"};
        for (int i = 0; i < teacher.length; i++) {
            int y = 600 + i * 50;
            d.box("view.panels." + teacher[i], 1220, y, Detail.NAME, HEADER_VIEW);
            d.edge(teacher[i], "CoursePickerPanel", Kind.EXTENDS, null, null, null, 1190, y + 16, 1190, 705);
        }
        // StudentCoursePanel and the three student screens, joined by one vertical line (x = 1190)
        d.box("view.panels.StudentCoursePanel", 820, 960, Detail.FULL, HEADER_VIEW);
        String[] student = {"StudentAnnouncementsPanel", "StudentAssignmentsPanel", "StudentGradesPanel"};
        for (int i = 0; i < student.length; i++) {
            int y = 980 + i * 50;
            d.box("view.panels." + student[i], 1220, y, Detail.NAME, HEADER_VIEW);
            d.edge(student[i], "StudentCoursePanel", Kind.EXTENDS, null, null, null, 1190, y + 16, 1190, 1100);
        }
        d.box("view.panels.GradingDialog", 1580, 750, Detail.NAME, HEADER_VIEW);
        d.box("view.panels.SubmitDialog", 1640, 1030, Detail.NAME, HEADER_VIEW);

        d.edge("CoursePickerPanel", "BasePanel", Kind.EXTENDS, null, null, null, 970, 585, 390, 585, 390, 697);
        d.edge("StudentCoursePanel", "BasePanel", Kind.EXTENDS, null, null, null, 390, 1100, 390, 697);
        d.edge("Main", "LoginFrame", Kind.DEPEND, "opens", null, null);
        d.edge("LoginFrame", "MainFrame", Kind.DEPEND, "opens after login", null, null);
        d.edge("MainFrame", "BasePanel", Kind.COMPOSE, "screens", "1", "1..*");
        d.edge("MainFrame", "AppMenuBar", Kind.COMPOSE, "menu bar", "1", "1");
        d.edge("MainFrame", "TabOrder", Kind.DEPEND, "Tab key order", null, null);
        d.edge("TeacherAssignmentsPanel", "GradingDialog", Kind.DEPEND, "opens", null, null);
        d.edge("StudentAssignmentsPanel", "SubmitDialog", Kind.DEPEND, "opens", null, null);
        // the calendar opens both dialogs; its lines go below CoursePickerPanel (y = 935)
        d.edge("CalendarPanel", "GradingDialog", Kind.DEPEND, "opens", null, null, 790, 866, 790, 935, 1540, 935);
        d.edge("CalendarPanel", "SubmitDialog", Kind.DEPEND, null, null, null, 790, 866, 790, 935, 1600, 935);
        d.edge("BasePanel", "IDataStore", Kind.DEPEND, "uses", null, null);
        d.edge("Main", "IDataStore", Kind.DEPEND, "creates DataStoreImpl", null, null);
        return d;
    }

    // ======================= reading the classes =======================

    private static final Set<String> SKIP = new HashSet<>(Arrays.asList("serialVersionUID", "$VALUES"));

    static String simple(String className) {
        String s = className.substring(className.lastIndexOf('.') + 1);
        return s.replace('$', '.');
    }

    /** "java.util.List<model.Course>" -> "List<Course>". */
    static String typeName(Type t) {
        return t.getTypeName().replaceAll("([a-zA-Z_][\\w]*\\.)+", "").replace('$', '.');
    }

    static String visibility(int mod) {
        if (Modifier.isPublic(mod)) {
            return "+ ";
        }
        if (Modifier.isProtected(mod)) {
            return "# ";
        }
        if (Modifier.isPrivate(mod)) {
            return "- ";
        }
        return "~ ";
    }

    static String params(Parameter[] ps, Type[] types) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < ps.length; i++) {
            out.add(typeName(types[i]));
        }
        return String.join(", ", out);
    }

    /** Fills the box from the compiled class. */
    static void read(Box b, ClassLoader loader) throws Exception {
        Class<?> c = Class.forName(b.className, false, loader);
        b.title = simple(b.className);
        if (c.isInterface()) {
            b.stereotype = "«interface»";
        } else if (c.isEnum()) {
            b.stereotype = "«enumeration»";
        } else if (Modifier.isAbstract(c.getModifiers())) {
            b.stereotype = "«abstract»";
            b.italicTitle = true;
        }
        if (b.detail == Detail.NAME) {
            return;
        }
        if (c.isEnum()) {
            for (Object constant : c.getEnumConstants()) {
                b.fields.add(new Member(((Enum<?>) constant).name(), false, false, false));
            }
        }
        for (Field f : c.getDeclaredFields()) {
            if (f.isSynthetic() || f.isEnumConstant() || SKIP.contains(f.getName())) {
                continue;
            }
            int m = f.getModifiers();
            b.fields.add(new Member(visibility(m) + f.getName() + " : " + typeName(f.getGenericType()),
                    Modifier.isStatic(m), false, false));
        }
        Set<String> inherited = new HashSet<>();
        for (Class<?> i : c.getInterfaces()) {
            for (Method m : i.getMethods()) {
                inherited.add(m.getName() + Arrays.toString(m.getParameterTypes()));
            }
        }
        if (!c.isInterface() && !c.isEnum()) {
            for (Constructor<?> k : c.getDeclaredConstructors()) {
                if (k.isSynthetic()) {
                    continue;
                }
                b.methods.add(new Member(visibility(k.getModifiers()) + simple(c.getName())
                        + "(" + params(k.getParameters(), k.getGenericParameterTypes()) + ")", false, false, false));
            }
        }
        List<Method> methods = Stream.of(c.getDeclaredMethods())
                .filter(m -> !m.isSynthetic() && !m.isBridge() && !m.getName().startsWith("lambda$"))
                .filter(m -> !(c.isEnum() && (m.getName().equals("values") || m.getName().equals("valueOf"))))
                .collect(Collectors.toList());
        int hidden = 0;
        for (Method m : orderAsInSource(c, methods)) {
            if (inherited.contains(m.getName() + Arrays.toString(m.getParameterTypes()))) {
                hidden++;               // shown once, in the interface box
                continue;
            }
            int mod = m.getModifiers();
            boolean abs = Modifier.isAbstract(mod) && !c.isInterface();
            b.methods.add(new Member(visibility(mod) + m.getName() + "(" + params(m.getParameters(),
                    m.getGenericParameterTypes()) + ") : " + typeName(m.getGenericReturnType()),
                    Modifier.isStatic(mod), abs, false));
        }
        if (hidden > 0) {
            b.methods.add(new Member("(+ the " + hidden + " operations of IDataStore)", false, false, true));
        }
    }

    /** Reflection returns methods in no fixed order; this keeps the order of the source file when it can. */
    static List<Method> orderAsInSource(Class<?> c, List<Method> methods) {
        String src = sourceText.getOrDefault(c.getName().replace('$', '.'), "");
        methods.sort((a, b) -> {
            int ia = src.indexOf(" " + a.getName() + "(");
            int ib = src.indexOf(" " + b.getName() + "(");
            return Integer.compare(ia < 0 ? Integer.MAX_VALUE : ia, ib < 0 ? Integer.MAX_VALUE : ib);
        });
        return methods;
    }

    static final Map<String, String> sourceText = new LinkedHashMap<>();

    static void loadSources(Path srcRoot) throws Exception {
        if (!Files.isDirectory(srcRoot)) {
            return;
        }
        try (Stream<Path> files = Files.walk(srcRoot)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".java")).collect(Collectors.toList())) {
                String rel = srcRoot.relativize(p).toString().replace(File.separatorChar, '.');
                String name = rel.substring(0, rel.length() - ".java".length());
                String text = Files.readString(p);
                sourceText.put(name, text);
                // nested classes share the file of their outer class
                for (String line : text.split("\n")) {
                    String t = line.trim();
                    if (t.matches("(private |public |protected )?(static )?class \\w+.*") && !t.contains("class " + simple(name) + " ")) {
                        String inner = t.replaceAll(".*class (\\w+).*", "$1");
                        sourceText.put(name + "." + inner, text);
                    }
                }
            }
        }
    }

    // ======================= drawing =======================

    static int textWidth(Graphics2D g, Font f, String s) {
        return g.getFontMetrics(f).stringWidth(s);
    }

    static void measure(Graphics2D g, Box b) {
        int w = textWidth(g, NAME_FONT, b.title) + 2 * PAD + 20;
        if (b.stereotype != null) {
            w = Math.max(w, textWidth(g, STEREO_FONT, b.stereotype) + 2 * PAD + 20);
        }
        for (Member m : b.fields) {
            w = Math.max(w, textWidth(g, MEMBER_FONT, m.text) + 2 * PAD);
        }
        for (Member m : b.methods) {
            w = Math.max(w, textWidth(g, MEMBER_FONT, m.text) + 2 * PAD);
        }
        b.w = Math.max(w, b.detail == Detail.NAME ? 150 : 170);
        int header = (b.stereotype != null ? 16 : 0) + 26;
        if (b.detail == Detail.NAME) {
            b.h = header + 6;
        } else {
            b.h = header + sectionHeight(b.fields) + sectionHeight(b.methods);
        }
    }

    static int sectionHeight(List<Member> list) {
        return list.size() * LINE_H + 10;
    }

    static void drawBox(Graphics2D g, Box b) {
        g.setColor(Color.WHITE);
        g.fillRect(b.x, b.y, b.w, b.h);
        int header = (b.stereotype != null ? 16 : 0) + 26;
        g.setColor(b.header);
        g.fillRect(b.x, b.y, b.w, b.detail == Detail.NAME ? b.h : header);
        g.setColor(LINE);
        g.setStroke(new BasicStroke(1.2f));
        g.drawRect(b.x, b.y, b.w, b.h);

        int y = b.y + 4;
        if (b.stereotype != null) {
            g.setFont(STEREO_FONT);
            g.setColor(INK);
            y += 13;
            centered(g, b.stereotype, b.x, b.w, y);
        }
        Font nf = b.italicTitle ? NAME_FONT.deriveFont(Font.BOLD | Font.ITALIC) : NAME_FONT;
        g.setFont(nf);
        g.setColor(INK);
        y += 18;
        centered(g, b.title, b.x, b.w, y);
        if (b.detail == Detail.NAME) {
            return;
        }
        y = b.y + header;
        g.setColor(LINE);
        g.drawLine(b.x, y, b.x + b.w, y);
        y = drawMembers(g, b, b.fields, y);
        g.setColor(LINE);
        g.drawLine(b.x, y, b.x + b.w, y);
        drawMembers(g, b, b.methods, y);
    }

    static int drawMembers(Graphics2D g, Box b, List<Member> list, int top) {
        int y = top + 5;
        for (Member m : list) {
            Font f = MEMBER_FONT;
            Map<TextAttribute, Object> attrs = new LinkedHashMap<>();
            if (m.isStatic) {
                attrs.put(TextAttribute.UNDERLINE, TextAttribute.UNDERLINE_ON);   // UML: static = underlined
            }
            if (m.isAbstract || m.note) {
                attrs.put(TextAttribute.POSTURE, TextAttribute.POSTURE_OBLIQUE);  // UML: abstract = italic
            }
            g.setFont(f.deriveFont(attrs));
            g.setColor(m.note ? new Color(0x6B7280) : INK);
            g.drawString(m.text, b.x + PAD, y + 13);
            y += LINE_H;
        }
        return top + sectionHeight(list);
    }

    static void centered(Graphics2D g, String s, int x, int w, int baseline) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(s, x + (w - fm.stringWidth(s)) / 2, baseline);
    }

    /** Where the line from the centre of the box towards (tx, ty) leaves the box. */
    static Point2D border(Box b, double tx, double ty) {
        double dx = tx - b.cx();
        double dy = ty - b.cy();
        if (dx == 0 && dy == 0) {
            return new Point2D.Double(b.cx(), b.cy());
        }
        double sx = dx == 0 ? Double.MAX_VALUE : (b.w / 2.0) / Math.abs(dx);
        double sy = dy == 0 ? Double.MAX_VALUE : (b.h / 2.0) / Math.abs(dy);
        double s = Math.min(sx, sy);
        return new Point2D.Double(b.cx() + dx * s, b.cy() + dy * s);
    }

    static void drawEdge(Graphics2D g, Diagram d, Edge e) {
        Box a = d.boxes.get(e.from);
        Box b = d.boxes.get(e.to);
        if (a == null || b == null) {
            throw new IllegalStateException("Arrow uses an unknown box: " + e.from + " -> " + e.to);
        }
        List<Point2D> pts = new ArrayList<>();
        List<Point2D> via = new ArrayList<>();
        for (int i = 0; i + 1 < e.via.length; i += 2) {
            via.add(new Point2D.Double(e.via[i], e.via[i + 1]));
        }
        Point2D firstTarget = via.isEmpty() ? new Point2D.Double(b.cx(), b.cy()) : via.get(0);
        Point2D lastSource = via.isEmpty() ? new Point2D.Double(a.cx(), a.cy()) : via.get(via.size() - 1);
        pts.add(border(a, firstTarget.getX(), firstTarget.getY()));
        pts.addAll(via);
        pts.add(border(b, lastSource.getX(), lastSource.getY()));

        boolean dashed = e.kind == Kind.IMPLEMENTS || e.kind == Kind.DEPEND;
        g.setColor(LINE);
        g.setStroke(dashed ? new BasicStroke(1.3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10,
                new float[]{6, 4}, 0) : new BasicStroke(1.3f));
        for (int i = 0; i + 1 < pts.size(); i++) {
            g.draw(new Line2D.Double(pts.get(i), pts.get(i + 1)));
        }
        g.setStroke(new BasicStroke(1.3f));
        Point2D end = pts.get(pts.size() - 1);
        Point2D beforeEnd = pts.get(pts.size() - 2);
        Point2D start = pts.get(0);
        Point2D afterStart = pts.get(1);
        switch (e.kind) {
            case EXTENDS:
            case IMPLEMENTS:
                head(g, beforeEnd, end, 16, 9, true, Color.WHITE);
                break;
            case DEPEND:
                openHead(g, beforeEnd, end);
                break;
            case COMPOSE:
                diamond(g, afterStart, start);
                break;
            default:
                break;
        }
        if (e.label != null) {
            int mid = (pts.size() - 1) / 2;
            Point2D p = pts.get(mid);
            Point2D q = pts.get(mid + 1);
            label(g, e.label, (p.getX() + q.getX()) / 2, (p.getY() + q.getY()) / 2);
        }
        if (e.fromMult != null) {
            mult(g, e.fromMult, start, afterStart);
        }
        if (e.toMult != null) {
            mult(g, e.toMult, end, beforeEnd);
        }
    }

    static void head(Graphics2D g, Point2D from, Point2D to, double len, double half, boolean closed, Color fill) {
        double ang = Math.atan2(to.getY() - from.getY(), to.getX() - from.getX());
        double bx = to.getX() - len * Math.cos(ang);
        double by = to.getY() - len * Math.sin(ang);
        Polygon p = new Polygon();
        p.addPoint((int) Math.round(to.getX()), (int) Math.round(to.getY()));
        p.addPoint((int) Math.round(bx + half * Math.sin(ang)), (int) Math.round(by - half * Math.cos(ang)));
        p.addPoint((int) Math.round(bx - half * Math.sin(ang)), (int) Math.round(by + half * Math.cos(ang)));
        g.setColor(fill);
        g.fillPolygon(p);
        g.setColor(LINE);
        g.drawPolygon(p);
    }

    static void openHead(Graphics2D g, Point2D from, Point2D to) {
        double ang = Math.atan2(to.getY() - from.getY(), to.getX() - from.getX());
        for (double side : new double[]{-1, 1}) {
            double a = ang + side * Math.toRadians(28);
            g.draw(new Line2D.Double(to.getX(), to.getY(), to.getX() - 12 * Math.cos(a), to.getY() - 12 * Math.sin(a)));
        }
    }

    static void diamond(Graphics2D g, Point2D from, Point2D tip) {
        double ang = Math.atan2(tip.getY() - from.getY(), tip.getX() - from.getX());
        double cx = tip.getX() - 9 * Math.cos(ang);
        double cy = tip.getY() - 9 * Math.sin(ang);
        Polygon p = new Polygon();
        p.addPoint((int) Math.round(tip.getX()), (int) Math.round(tip.getY()));
        p.addPoint((int) Math.round(cx + 6 * Math.sin(ang)), (int) Math.round(cy - 6 * Math.cos(ang)));
        p.addPoint((int) Math.round(tip.getX() - 18 * Math.cos(ang)), (int) Math.round(tip.getY() - 18 * Math.sin(ang)));
        p.addPoint((int) Math.round(cx - 6 * Math.sin(ang)), (int) Math.round(cy + 6 * Math.cos(ang)));
        g.setColor(LINE);
        g.fillPolygon(p);
    }

    static void label(Graphics2D g, String text, double x, double y) {
        g.setFont(LABEL_FONT);
        FontMetrics fm = g.getFontMetrics();
        int w = fm.stringWidth(text) + 8;
        g.setColor(new Color(255, 255, 255, 230));
        g.fillRect((int) (x - w / 2.0), (int) (y - 9), w, 17);
        g.setColor(INK);
        g.drawString(text, (int) (x - w / 2.0) + 4, (int) y + 4);
    }

    static void mult(Graphics2D g, String text, Point2D at, Point2D toward) {
        double ang = Math.atan2(toward.getY() - at.getY(), toward.getX() - at.getX());
        double x = at.getX() + 18 * Math.cos(ang) + 10 * Math.sin(ang);
        double y = at.getY() + 18 * Math.sin(ang) - 10 * Math.cos(ang);
        g.setFont(MEMBER_FONT.deriveFont(Font.BOLD));
        g.setColor(INK);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, (int) (x - fm.stringWidth(text) / 2.0), (int) (y + 5));
    }

    static void drawFrame(Graphics2D g, Frame f) {
        g.setColor(new Color(0xF8FAFC));
        g.fillRect(f.x, f.y, f.w, f.h);
        g.setColor(new Color(0x94A3B8));
        g.setStroke(new BasicStroke(1f));
        g.drawRect(f.x, f.y, f.w, f.h);
        g.setFont(NAME_FONT.deriveFont(12f));
        int tw = g.getFontMetrics().stringWidth(f.title) + 16;
        g.setColor(new Color(0xE2E8F0));
        g.fillRect(f.x, f.y, tw, 20);
        g.setColor(new Color(0x94A3B8));
        g.drawRect(f.x, f.y, tw, 20);
        g.setColor(INK);
        g.drawString(f.title, f.x + 8, f.y + 15);
    }

    static void render(Diagram d, ClassLoader loader, File out) throws Exception {
        BufferedImage probe = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        Graphics2D pg = probe.createGraphics();
        int maxX = 0;
        int maxY = 0;
        for (Box b : d.boxes.values()) {
            read(b, loader);
            measure(pg, b);
            maxX = Math.max(maxX, b.x + b.w);
            maxY = Math.max(maxY, b.y + b.h);
        }
        for (Frame f : d.frames) {
            maxX = Math.max(maxX, f.x + f.w);
            maxY = Math.max(maxY, f.y + f.h);
        }
        pg.dispose();
        int width = maxX + 30;
        int height = maxY + 50;
        BufferedImage img = new BufferedImage(width * SCALE, height * SCALE, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.scale(SCALE, SCALE);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, width, height);
        g.setFont(TITLE_FONT);
        g.setColor(INK);
        g.drawString(d.title, 20, 38);
        for (Frame f : d.frames) {
            drawFrame(g, f);
        }
        for (Edge e : d.edges) {
            drawEdge(g, d, e);
        }
        for (Box b : d.boxes.values()) {
            drawBox(g, b);
        }
        legend(g, height);
        g.dispose();
        ImageIO.write(img, "png", out);
        System.out.println("Wrote " + out + " (" + width + " x " + height + ")");
    }

    static void legend(Graphics2D g, int height) {
        g.setFont(LABEL_FONT);
        g.setColor(new Color(0x6B7280));
        g.drawString("+ public   - private   # protected   ~ package    underlined = static    italic = abstract    "
                + "hollow triangle = inheritance (dashed: implements)    filled diamond = composition    "
                + "dashed open arrow = uses / depends on", 20, height - 16);
    }

    /** Warns about classes of the project that are on no diagram (for example a newly added screen). */
    static void checkCoverage(Path classesDir, List<Diagram> diagrams) throws Exception {
        Set<String> shown = new HashSet<>();
        for (Diagram d : diagrams) {
            for (Box b : d.boxes.values()) {
                shown.add(b.className);
            }
        }
        try (Stream<Path> files = Files.walk(classesDir)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".class")).collect(Collectors.toList())) {
                String name = classesDir.relativize(p).toString().replace(File.separatorChar, '.');
                name = name.substring(0, name.length() - ".class".length());
                boolean projectClass = name.startsWith("model.") || name.startsWith("mockdb.")
                        || name.startsWith("view.") || name.equals("Main");
                if (projectClass && !name.contains("$") && !shown.contains(name)) {
                    System.out.println("WARNING: " + name + " is not on any diagram");
                }
            }
        }
    }

    public static void main(String[] args) throws Exception {
        File outDir = new File(args.length > 0 ? args[0] : "docs/uml");
        Path classes = Path.of(args.length > 1 ? args[1] : "out");
        outDir.mkdirs();
        loadSources(Path.of("src"));
        ClassLoader loader = UmlGenerator.class.getClassLoader();
        Diagram domain = domainDiagram();
        Diagram view = viewDiagram();
        render(domain, loader, new File(outDir, "class_diagram_1_model_and_data.png"));
        render(view, loader, new File(outDir, "class_diagram_2_view.png"));
        checkCoverage(classes, List.of(domain, view));
    }
}
