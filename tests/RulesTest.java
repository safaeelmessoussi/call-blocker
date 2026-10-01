import com.safae.prefixblock.Rules;
import java.util.Arrays;
import java.util.List;

/** Run: bash build.sh (it runs these checks before packaging). */
public class RulesTest {
    static int fails = 0;
    static void eq(Object got, Object want, String what) {
        boolean ok = want == null ? got == null : want.equals(got);
        if (!ok) { fails++; System.out.println("FAIL " + what + ": got " + got + ", want " + want); }
    }
    public static void main(String[] a) {
        eq(Rules.normalize("+49 151-123"), "+49151123", "spaces/dashes");
        eq(Rules.normalize("0049151"), "+49151", "00 -> +");
        eq(Rules.normalize("0612345678"), "+212612345678", "local -> +212");
        eq(Rules.normalize("+"), "", "lone plus");
        eq(Rules.normalize(null), "", "null");
        List<String> p = Rules.parseList("+49\n0044, ;\n");
        eq(p, Arrays.asList("+49", "+44"), "parseList");
        eq(Rules.matchPrefix("+4915112345678", p, "41"), "+49", "prefix +49 on swiss sim");
        eq(Rules.matchPrefix("004915112345678", p, "41"), "+49", "prefix 0049 form");
        eq(Rules.matchPrefix("+212612345678", p, "41"), null, "moroccan not blocked");
        eq(Rules.matchPrefix("+41791234567", p, "41"), null, "swiss not blocked");
        eq(Rules.matchPrefix("", p, "41"), null, "empty");
        // Swiss SIM: local 079... = +4179...
        eq(Rules.normalize("079 123 45 67", "41"), "+41791234567", "swiss local");
        List<String> n = Rules.parseList(Rules.normalize("0791234567", "41"));
        eq(Rules.matchExact("+41791234567", n, "41"), "+41791234567", "exact intl vs local (CH)");
        eq(Rules.matchExact("0791234567", n, "41"), "+41791234567", "exact local (CH)");
        eq(Rules.matchExact("+41791234568", n, "41"), null, "exact other");
        // Moroccan SIM
        List<String> m = Rules.parseList(Rules.normalize("0612345678", "212"));
        eq(Rules.matchExact("+212612345678", m, "212"), "+212612345678", "exact intl vs local (MA)");
        eq(Rules.countryCodeForIso("CH"), "41", "iso ch");
        eq(Rules.countryCodeForIso("ma"), "212", "iso ma");
        eq(Rules.countryCodeForIso("xx"), null, "iso unknown");
        if (fails > 0) { System.out.println(fails + " test(s) failed"); System.exit(1); }
        System.out.println("All rule tests passed");
    }
}
