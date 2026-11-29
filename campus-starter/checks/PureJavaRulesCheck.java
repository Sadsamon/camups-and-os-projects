import edu.example.campus.rules.InputProblem;
import edu.example.campus.rules.InputRules;
import edu.example.campus.security.PasswordHasher;

/** Runs with the JDK only. It DOES NOT test Jakarta EE integration. */
public final class PureJavaRulesCheck {
    private static int passed;
    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
        passed++;
    }
    private static void rejects(Runnable op, String label) {
        try { op.run(); throw new AssertionError("not rejected: " + label); }
        catch (InputProblem expected) { passed++; }
    }
    public static void main(String[] args) {
        check(InputRules.page(null)==1, "default page");
        check(InputRules.size(null)==5, "default size");
        check(InputRules.page(" 2 ")==2, "page parse");
        rejects(() -> InputRules.page("two"), "bad page");
        rejects(() -> InputRules.page("0"), "zero page");
        check(InputRules.size("20")==20, "max size");
        rejects(() -> InputRules.size("21"), "size 21");
        check(InputRules.offset(3,5)==10, "offset 3x5");
        check(InputRules.major(" cs ").equals("CS"), "major normalization");
        rejects(() -> InputRules.major(" "), "blank major");
        check(InputRules.email(" ANA@DEMO.INVALID ").equals("ana@demo.invalid"), "email normalization");
        rejects(() -> InputRules.email("ana"), "bad email");
        check(InputRules.positiveId("42")==42, "id parse");
        rejects(() -> InputRules.positiveId("-1"), "negative ID");
        rejects(() -> InputRules.positiveId(null), "missing ID");
        check(InputRules.courseCode("cs-101").equals("CS-101"), "code normalization");
        rejects(() -> InputRules.courseCode("bad code"), "code with space");
        check(InputRules.semester("2026-FALL").equals("2026-FALL"), "semester");
        rejects(() -> InputRules.semester("2026-win"), "wrong semester");
        check(InputRules.keyword(" java ").equals("JAVA"), "keyword");
        rejects(() -> InputRules.keyword("_"), "keyword wildcard");
        rejects(() -> InputRules.required("x".repeat(101), "title", 100), "length");
        check(InputRules.username(" Ana.Lee ").equals("ana.lee"), "username normalization");
        rejects(() -> InputRules.username("ab"), "short username");
        rejects(() -> InputRules.username("has space"), "username with space");
        rejects(() -> InputRules.username("x".repeat(31)), "long username");
        check(InputRules.password("abcdefg1").equals("abcdefg1"), "password ok");
        rejects(() -> InputRules.password("short1"), "short password");
        rejects(() -> InputRules.password("onlyletters"), "password without digit");
        rejects(() -> InputRules.password("12345678"), "password without letter");
        rejects(() -> InputRules.password("a1".repeat(33)), "password too long");
        check(InputRules.grade(null) == null && InputRules.grade(0) == 0 && InputRules.grade(100) == 100, "grade range");
        rejects(() -> InputRules.grade(101), "grade 101");
        rejects(() -> InputRules.grade(-1), "grade -1");
        String hash = PasswordHasher.hash("Secret123");
        check(hash.startsWith("pbkdf2-sha256$"), "hash format");
        check(PasswordHasher.verify("Secret123", hash), "hash verifies");
        check(!PasswordHasher.verify("secret123", hash), "wrong password rejected");
        check(!PasswordHasher.hash("Secret123").equals(hash), "salt makes hashes differ");
        check(!PasswordHasher.verify("x", "garbage") && !PasswordHasher.verify(null, hash), "bad input rejected");
        String random = PasswordHasher.randomPassword(14);
        check(random.length() == 14 && random.matches(".*[0-9].*") && random.matches(".*[A-Za-z].*"), "random password");
        System.out.println("PASS " + passed + " pure-Java checks (NOT a server run)");
    }
}
