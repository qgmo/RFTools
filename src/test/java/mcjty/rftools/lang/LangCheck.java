package mcjty.rftools.lang;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Checks of the lang files. Run by LangFilesTest (gradle test), the report goes to build/reports/lang-check.txt.
 * <ul>
 * <li>keys of en_us that are missing in a translation, and keys of a translation that en_us does not have</li>
 * <li>translations that are the same as the English text (the ones that are meant to be the same are listed,
 * with the reason, in src/test/resources/lang-same-as-english.txt)</li>
 * <li>translations with other format placeholders (%s, %1$s, ...) than the English text</li>
 * <li>lang keys that are used in the source code or in the .gui files but are not in en_us</li>
 * <li>texts in the .gui files that are not lang keys, and choices of text choice labels without a translation</li>
 * </ul>
 */
public class LangCheck {

    public static final String[] TRANSLATIONS = {"zh_cn", "zh_tw"};

    private static final Pattern PLACEHOLDER = Pattern.compile("%(\\d+\\$)?[-#+ 0,(]*\\d*(\\.\\d+)?[sdfxc]");
    private static final Pattern KEY_LITERAL = Pattern.compile("\"((?:gui|tooltip|msg|message|hud|screen|commands)\\.rftools\\.[a-z0-9_.]*[a-z0-9_])\"");
    private static final Pattern GUI_WIDGET = Pattern.compile("^\\s*([a-z]+)\\('([^']*)'\\)\\s*\\{\\s*$");
    private static final Pattern GUI_TEXTS = Pattern.compile("^\\s*(text|tooltips)\\((.*)\\)\\s*$");
    private static final Pattern GUI_CHOICE = Pattern.compile("^\\s*choice\\('([^']*)'\\).*$");
    private static final Pattern QUOTED = Pattern.compile("'([^']*)'");
    // A widget with its text as second argument: button('name','text') {
    private static final Pattern GUI_WIDGET_TEXT = Pattern.compile("^\\s*(button|label|togglebutton)\\('[^']*','([^']*)'\\)\\s*\\{?\\s*$");
    // The tags of the machine information (IMachineInformation), shown by the machine information screen module
    private static final Pattern TAG_ARRAY = Pattern.compile("String\\[\\]\\s+(TAGS|TAG_DESCRIPTIONS)\\s*=\\s*new\\s+String\\[\\]\\s*\\{(.*?)\\};", Pattern.DOTALL);
    private static final Pattern JAVA_STRING = Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"");

    public final Map<String, List<String>> missing = new LinkedHashMap<>();
    public final Map<String, List<String>> extra = new LinkedHashMap<>();
    public final Map<String, List<String>> sameAsEnglish = new LinkedHashMap<>();
    public final Map<String, List<String>> sameAllowed = new LinkedHashMap<>();
    public final Map<String, List<String>> placeholders = new LinkedHashMap<>();
    public final List<String> unknownKeys = new ArrayList<>();
    public final List<String> guiProblems = new ArrayList<>();
    public final List<String> unusedAllowed = new ArrayList<>();
    public final List<String> fileProblems = new ArrayList<>();
    public int englishKeys;
    public int usedKeys;

    /**
     * Read a lang file the way Forge does for files that start with #PARSE_ESCAPES
     */
    public static Map<String, String> load(InputStream stream) throws IOException {
        Properties properties = new Properties();
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        Map<String, String> map = new TreeMap<>();
        for (String key : properties.stringPropertyNames()) {
            map.put(key, properties.getProperty(key));
        }
        return map;
    }

    public static List<String> placeholdersOf(String value) {
        List<String> result = new ArrayList<>();
        Matcher m = PLACEHOLDER.matcher(value.replace("%%", ""));
        int index = 1;
        while (m.find()) {
            // %s and %1$s are the same thing for the first placeholder: compare the argument numbers
            String position = m.group(1);
            if (position == null) {
                result.add(String.valueOf(index));
                index++;
            } else {
                result.add(position.substring(0, position.length() - 1));
            }
        }
        Collections.sort(result);
        return result;
    }

    // A text without letters (numbers, symbols, only placeholders) does not need a translation
    public static boolean hasLetters(String value) {
        String text = PLACEHOLDER.matcher(value.replaceAll("§.", "")).replaceAll("");
        for (int i = 0; i < text.length(); i++) {
            if (Character.isLetter(text.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    public void checkTranslations(Map<String, String> english, Map<String, Map<String, String>> translations, Set<String> allowedSame) {
        englishKeys = english.size();
        Set<String> usedAllowed = new TreeSet<>();
        for (Map.Entry<String, Map<String, String>> entry : translations.entrySet()) {
            String language = entry.getKey();
            Map<String, String> translation = entry.getValue();
            List<String> miss = new ArrayList<>();
            List<String> same = new ArrayList<>();
            List<String> allowed = new ArrayList<>();
            List<String> place = new ArrayList<>();
            for (Map.Entry<String, String> e : english.entrySet()) {
                String key = e.getKey();
                String value = translation.get(key);
                if (value == null) {
                    miss.add(key);
                    continue;
                }
                if (value.equals(e.getValue()) && hasLetters(value)) {
                    if (allowedSame.contains(key)) {
                        allowed.add(key);
                        usedAllowed.add(key);
                    } else {
                        same.add(key + "=" + value.replace("\n", "\\n"));
                    }
                }
                if (!placeholdersOf(value).equals(placeholdersOf(e.getValue()))) {
                    place.add(key + ": " + placeholdersOf(e.getValue()) + " <> " + placeholdersOf(value));
                }
            }
            List<String> ext = translation.keySet().stream().filter(k -> !english.containsKey(k)).collect(Collectors.toList());
            missing.put(language, miss);
            extra.put(language, ext);
            sameAsEnglish.put(language, same);
            sameAllowed.put(language, allowed);
            placeholders.put(language, place);
        }
        for (String key : allowedSame) {
            if (!usedAllowed.contains(key)) {
                unusedAllowed.add(key);
            }
        }
    }

    /**
     * All the complete lang keys that are written as a literal in the Java sources must exist
     */
    public void checkSources(Path javaDir, Map<String, String> english) throws IOException {
        Set<String> used = new TreeSet<>();
        try (Stream<Path> files = Files.walk(javaDir)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).collect(Collectors.toList())) {
                String source = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
                checkMachineInformation(javaDir.relativize(file).toString(), source, english);
                Matcher m = KEY_LITERAL.matcher(source);
                while (m.find()) {
                    // A literal followed by + is the first part of a key that is made at runtime
                    int end = m.end();
                    while (end < source.length() && Character.isWhitespace(source.charAt(end))) {
                        end++;
                    }
                    if (end < source.length() && source.charAt(end) == '+') {
                        continue;
                    }
                    String key = m.group(1);
                    used.add(key);
                    if (!english.containsKey(key)) {
                        unknownKeys.add(javaDir.relativize(file) + ": " + key);
                    }
                }
            }
        }
        usedKeys += used.size();
    }

    /**
     * The tag names and descriptions of the machine information are English in the source. The machine
     * information screen module shows them as choices (gui.rftools.choice.monitortag.[tag]) with a tooltip
     * (gui.rftools.en.[description])
     */
    public void checkMachineInformation(String file, String source, Map<String, String> english) {
        Matcher m = TAG_ARRAY.matcher(source);
        while (m.find()) {
            boolean tags = "TAGS".equals(m.group(1));
            Matcher q = JAVA_STRING.matcher(m.group(2));
            while (q.find()) {
                String text = q.group(1);
                String key = tags ? "gui.rftools.choice.monitortag." + choiceKey(text) : "gui.rftools.en." + choiceKey(text.replaceAll("§.", ""));
                usedKeys++;
                if (!english.containsKey(key)) {
                    unknownKeys.add(file + ": " + key + " (machine information '" + text + "')");
                }
            }
        }
    }

    /**
     * A lang file must be UTF-8 without BOM, start with #PARSE_ESCAPES (without it \\n and values of several
     * lines are broken) and have every key only once (Properties silently keeps the last one)
     */
    public void checkLangFile(String name, byte[] content) {
        if (content.length >= 3 && (content[0] & 0xff) == 0xef && (content[1] & 0xff) == 0xbb && (content[2] & 0xff) == 0xbf) {
            fileProblems.add(name + ": starts with a BOM");
        }
        String text = new String(content, StandardCharsets.UTF_8);
        if (!java.util.Arrays.equals(text.getBytes(StandardCharsets.UTF_8), content)) {
            fileProblems.add(name + ": is not valid UTF-8");
        }
        if (text.indexOf('\r') >= 0) {
            fileProblems.add(name + ": has carriage returns");
        }
        String[] lines = text.split("\n", -1);
        if (!"#PARSE_ESCAPES".equals(lines[0])) {
            fileProblems.add(name + ": the first line is not #PARSE_ESCAPES");
        }
        Set<String> keys = new TreeSet<>();
        boolean continued = false;
        for (String line : lines) {
            boolean isContinuation = continued;
            // An odd number of backslashes at the end: the value goes on at the next line
            int backslashes = 0;
            while (backslashes < line.length() && line.charAt(line.length() - 1 - backslashes) == '\\') {
                backslashes++;
            }
            continued = backslashes % 2 == 1;
            String trimmed = line.replace("\ufeff", "").trim();
            if (isContinuation || trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("!")) {
                continue;
            }
            int eq = trimmed.indexOf('=');
            if (eq < 0) {
                fileProblems.add(name + ": line without '=': " + trimmed);
                continue;
            }
            String key = trimmed.substring(0, eq).trim();
            if (!keys.add(key)) {
                fileProblems.add(name + ": key " + key + " is there more than once");
            }
        }
    }

    /**
     * The texts in the .gui files must be lang keys, and the choices of a text choice label need a translation
     * (GuiLoc.choice: gui.rftools.choice.[label.]id)
     */
    public void checkGuiFiles(Path guiDir, Map<String, String> english) throws IOException {
        List<Path> files;
        try (Stream<Path> stream = Files.list(guiDir)) {
            files = stream.filter(p -> p.toString().endsWith(".gui")).sorted().collect(Collectors.toList());
        }
        for (Path file : files) {
            String name = file.getFileName().toString();
            String widgetType = null;
            String widgetName = null;
            int widgetDepth = -1;
            int depth = 0;
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                Matcher widget = GUI_WIDGET.matcher(line);
                if (widget.matches() && !"choice".equals(widget.group(1))) {
                    widgetType = widget.group(1);
                    widgetName = widget.group(2);
                    widgetDepth = depth;
                }
                Matcher widgetText = GUI_WIDGET_TEXT.matcher(line);
                if (widgetText.matches() && hasLetters(widgetText.group(2))) {
                    usedKeys++;
                    if (!english.containsKey(widgetText.group(2))) {
                        guiProblems.add(name + ": text '" + widgetText.group(2) + "' of a " + widgetText.group(1) + " is not a lang key");
                    }
                }
                Matcher texts = GUI_TEXTS.matcher(line);
                if (texts.matches()) {
                    Matcher q = QUOTED.matcher(texts.group(2));
                    while (q.find()) {
                        String text = q.group(1);
                        if (hasLetters(text)) {
                            usedKeys++;
                            if (!english.containsKey(text)) {
                                guiProblems.add(name + ": " + texts.group(1) + " '" + text + "' is not a lang key");
                            }
                        }
                    }
                }
                Matcher choice = GUI_CHOICE.matcher(line);
                if (choice.matches() && "choicelabel".equals(widgetType) && hasLetters(choice.group(1))) {
                    String id = choiceKey(choice.group(1));
                    if (!english.containsKey("gui.rftools.choice." + choiceKey(widgetName) + "." + id)
                            && !english.containsKey("gui.rftools.choice." + id)) {
                        guiProblems.add(name + ": choice '" + choice.group(1) + "' of '" + widgetName + "' has no key gui.rftools.choice." + id);
                    }
                }
                for (int i = 0; i < line.length(); i++) {
                    char c = line.charAt(i);
                    if (c == '{') {
                        depth++;
                    } else if (c == '}') {
                        depth--;
                        if (depth <= widgetDepth) {
                            widgetType = null;
                            widgetName = null;
                            widgetDepth = -1;
                        }
                    }
                }
            }
        }
    }

    // Same as LocText.choiceKey (not used here so that this check does not depend on the mod classes)
    public static String choiceKey(String id) {
        return id.replace("+", "_plus").replace("-", "_minus").replaceAll("[^A-Za-z0-9]+", "_").replaceAll("^_+|_+$", "").toLowerCase(java.util.Locale.ROOT);
    }

    public int problems() {
        int count = unknownKeys.size() + guiProblems.size() + unusedAllowed.size() + fileProblems.size();
        for (String language : missing.keySet()) {
            count += missing.get(language).size() + extra.get(language).size() + sameAsEnglish.get(language).size() + placeholders.get(language).size();
        }
        return count;
    }

    public String report() {
        StringBuilder b = new StringBuilder();
        b.append("RFTools lang check\n");
        b.append("en_us keys: ").append(englishKeys).append("\n");
        b.append("lang keys referenced in sources and .gui files: ").append(usedKeys).append("\n\n");
        for (String language : missing.keySet()) {
            b.append("== ").append(language).append(" ==\n");
            section(b, "missing keys", missing.get(language));
            section(b, "keys that en_us does not have", extra.get(language));
            section(b, "same as English (not in the allowed list)", sameAsEnglish.get(language));
            section(b, "placeholders differ", placeholders.get(language));
            b.append("same as English, allowed: ").append(sameAllowed.get(language).size()).append("\n\n");
        }
        section(b, "keys used in the Java sources that are not in en_us", unknownKeys);
        section(b, "problems in the .gui files", guiProblems);
        section(b, "entries of lang-same-as-english.txt that are not needed", unusedAllowed);
        section(b, "problems with the lang files themselves (encoding, first line, double keys)", fileProblems);
        b.append("\ntotal problems: ").append(problems()).append("\n");
        return b.toString();
    }

    private static void section(StringBuilder b, String title, List<String> lines) {
        b.append(title).append(": ").append(lines.size()).append("\n");
        for (String line : lines) {
            b.append("    ").append(line).append("\n");
        }
    }

    public static Set<String> loadAllowed(InputStream stream) throws IOException {
        Set<String> result = new TreeSet<>();
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            StringBuilder text = new StringBuilder();
            char[] buffer = new char[4096];
            int n;
            while ((n = reader.read(buffer)) > 0) {
                text.append(buffer, 0, n);
            }
            for (String line : text.toString().split("\n")) {
                line = line.trim();
                if (!line.isEmpty() && !line.startsWith("#")) {
                    result.add(line);
                }
            }
        }
        return result;
    }

    /**
     * Run all the checks on a project directory
     */
    public static LangCheck run(File projectDir) throws IOException {
        Path assets = projectDir.toPath().resolve("src/main/resources/assets/rftools");
        Map<String, String> english = load(Files.newInputStream(assets.resolve("lang/en_us.lang")));
        Map<String, Map<String, String>> translations = new LinkedHashMap<>();
        for (String language : TRANSLATIONS) {
            translations.put(language, load(Files.newInputStream(assets.resolve("lang/" + language + ".lang"))));
        }
        Set<String> allowed = loadAllowed(Files.newInputStream(projectDir.toPath().resolve("src/test/resources/lang-same-as-english.txt")));
        LangCheck check = new LangCheck();
        check.checkTranslations(english, translations, allowed);
        check.checkSources(projectDir.toPath().resolve("src/main/java"), english);
        check.checkGuiFiles(assets.resolve("gui"), english);
        check.checkLangFile("en_us.lang", Files.readAllBytes(assets.resolve("lang/en_us.lang")));
        for (String language : TRANSLATIONS) {
            check.checkLangFile(language + ".lang", Files.readAllBytes(assets.resolve("lang/" + language + ".lang")));
        }
        return check;
    }
}
