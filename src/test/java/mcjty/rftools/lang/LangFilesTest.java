package mcjty.rftools.lang;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class LangFilesTest {

    // Given by build.gradle
    private static File projectDir() {
        String dir = System.getProperty("rftools.projectDir");
        assertNotNull(dir, "system property rftools.projectDir is not set");
        return new File(dir);
    }

    @Test
    void translationsAreComplete() throws Exception {
        File projectDir = projectDir();
        LangCheck check = LangCheck.run(projectDir);
        String report = check.report();
        Path out = projectDir.toPath().resolve("build/reports/lang-check.txt");
        Files.createDirectories(out.getParent());
        Files.write(out, report.getBytes(StandardCharsets.UTF_8));
        assertEquals(0, check.problems(), report);
    }

    @Test
    void manualsExistForEveryTranslation() {
        File text = new File(projectDir(), "src/main/resources/assets/rftools/text");
        for (String language : LangCheck.TRANSLATIONS) {
            for (String manual : new String[]{"manual", "manual_shape"}) {
                File file = new File(text, manual + "-" + language + ".txt");
                assertTrue(file.isFile(), file + " is missing");
            }
        }
    }

    @Test
    void placeholdersAreComparedByArgumentNumber() {
        assertEquals(Arrays.asList("1", "2"), LangCheck.placeholdersOf("%s of %s"));
        assertEquals(Arrays.asList("1", "2"), LangCheck.placeholdersOf("%2$s and %1$s"));
        assertEquals(Collections.singletonList("1"), LangCheck.placeholdersOf("%s%%"));
        assertEquals(Collections.emptyList(), LangCheck.placeholdersOf("100%% done"));
    }

    @Test
    void textsWithoutLettersNeedNoTranslation() {
        assertFalse(LangCheck.hasLetters("%s / %s"));
        assertFalse(LangCheck.hasLetters("§a%d%%"));
        assertTrue(LangCheck.hasLetters("RF"));
    }

    @Test
    void problemsAreFound() {
        Map<String, String> english = new HashMap<>();
        english.put("a", "Alpha %s");
        english.put("b", "Beta");
        english.put("c", "Gamma %s %s");
        english.put("d", "RF");
        Map<String, String> zh = new HashMap<>();
        zh.put("b", "Beta");
        zh.put("c", "丙 %s");
        zh.put("d", "RF");
        zh.put("e", "多余");
        Map<String, Map<String, String>> translations = new LinkedHashMap<>();
        translations.put("zh", zh);
        LangCheck check = new LangCheck();
        check.checkTranslations(english, translations, new HashSet<>(Collections.singletonList("d")));
        assertEquals(Collections.singletonList("a"), check.missing.get("zh"));
        assertEquals(Collections.singletonList("e"), check.extra.get("zh"));
        assertEquals(Collections.singletonList("b=Beta"), check.sameAsEnglish.get("zh"));
        assertEquals(1, check.placeholders.get("zh").size());
        assertEquals(Collections.singletonList("d"), check.sameAllowed.get("zh"));
        assertEquals(4, check.problems());
    }

    @Test
    void problemsOfTheFilesAreFound() {
        LangCheck check = new LangCheck();
        check.checkLangFile("good", "#PARSE_ESCAPES\n\n# comment\na=1\nb=x \\\n    a=continued\nc=3\n".getBytes(StandardCharsets.UTF_8));
        assertEquals(Collections.emptyList(), check.fileProblems);
        check.checkLangFile("double", "#PARSE_ESCAPES\na=1\nb=2\na=3\n".getBytes(StandardCharsets.UTF_8));
        check.checkLangFile("first", "a=1\n".getBytes(StandardCharsets.UTF_8));
        check.checkLangFile("bom", "\ufeff#PARSE_ESCAPES\na=1\n".getBytes(StandardCharsets.UTF_8));
        check.checkLangFile("latin", new byte[]{'#', 'P', 'A', 'R', 'S', 'E', '_', 'E', 'S', 'C', 'A', 'P', 'E', 'S', '\n', 'a', '=', (byte) 0xe9, '\n'});
        assertEquals(Arrays.asList(
                "double: key a is there more than once",
                "first: the first line is not #PARSE_ESCAPES",
                "bom: starts with a BOM",
                "bom: the first line is not #PARSE_ESCAPES",
                "latin: is not valid UTF-8"), check.fileProblems);
        assertEquals(5, check.problems());
    }

    @Test
    void machineInformationAndWidgetTextsAreChecked() throws Exception {
        Map<String, String> english = new HashMap<>();
        english.put("gui.rftools.choice.monitortag.dim", "dim");
        english.put("gui.rftools.en.the_dimension", "The dimension");
        LangCheck check = new LangCheck();
        check.checkMachineInformation("A.java", "private static final String[] TAGS = new String[]{\"dim\", \"coord\"};\n"
                + "    private static final String[] TAG_DESCRIPTIONS = new String[] {\n \"The dimension\", \"The coordinate\"};", english);
        assertEquals(Arrays.asList(
                "A.java: gui.rftools.choice.monitortag.coord (machine information 'coord')",
                "A.java: gui.rftools.en.the_coordinate (machine information 'The coordinate')"), check.unknownKeys);
    }
}
