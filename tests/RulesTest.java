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
        eq(Rules.matchPrefix("+4915112345678", p), "+49", "prefix +49");
        eq(Rules.matchPrefix("004915112345678", p), "+49", "prefix 0049 form");
        eq(Rules.matchPrefix("+212612345678", p), null, "moroccan not blocked");
        eq(Rules.matchPrefix("", p), null, "empty");
        List<String> n = Rules.parseList("0612345678");
        eq(Rules.matchExact("+212612345678", n), "+212612345678", "exact intl vs local");
        eq(Rules.matchExact("0612345678", n), "+212612345678", "exact local");
        eq(Rules.matchExact("+212612345679", n), null, "exact other");
        if (fails > 0) { System.out.println(fails + " test(s) failed"); System.exit(1); }
        System.out.println("All rule tests passed");
    }
}
