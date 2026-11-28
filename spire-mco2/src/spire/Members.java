package spire;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads members.csv (Name,Section,Contribution) for the report's contribution table. */
public final class Members {

    private Members() { }

    public record Member(String name, String section, String contribution) { }

    /** One CSV field: either "quoted, may hold commas" or plain text up to the next comma. */
    private static final Pattern FIELD =
            Pattern.compile("\\s*(?:\"((?:[^\"]|\"\")*)\"|([^,]*))\\s*(,|$)");

    public static List<Member> load(Path file) throws IOException {
        List<Member> members = new ArrayList<>();
        if (Files.exists(file)) {
            List<String> lines = readLines(file);
            for (int i = 1; i < lines.size(); i++) {          // line 0 is the header
                if (!lines.get(i).isBlank()) {
                    List<String> f = split(lines.get(i));
                    members.add(new Member(f.get(0), f.get(1), f.get(2)));
                }
            }
        }
        return members;
    }

    /** UTF-8, or the older Windows/Latin encoding that Excel may use for letters such as n-tilde. */
    private static List<String> readLines(Path file) throws IOException {
        try {
            return Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (CharacterCodingException e) {
            return Files.readAllLines(file, StandardCharsets.ISO_8859_1);
        }
    }

    /** Splits a line into name, section and contribution; the last one keeps any extra commas. */
    static List<String> split(String line) {
        List<String> fields = new ArrayList<>();
        Matcher m = FIELD.matcher(line);
        int position = 0;
        while (fields.size() < 2 && position < line.length() && m.find(position)) {
            fields.add(m.group(1) != null ? m.group(1).replace("\"\"", "\"") : m.group(2).trim());
            position = m.end();
        }
        String rest = line.substring(position).trim();
        if (rest.length() >= 2 && rest.startsWith("\"") && rest.endsWith("\"")) {
            rest = rest.substring(1, rest.length() - 1).replace("\"\"", "\"");
        }
        fields.add(rest);
        while (fields.size() < 3) {
            fields.add("");
        }
        return fields;
    }
}
