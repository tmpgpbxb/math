package com.gpbxbxh.math;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 5,000,000-question plan (v1.1): 10,500 curated + 4,989,500 same-type generated variants.
 *
 * Templates live in encrypted assets/secure/templates.enc (see tools/variants/gen_variants.py).
 * Each template family is a cartesian product of params; variant index decodes to param values
 * (mixed radix, last param fastest); stem/answer/explain are expressions evaluated with rational
 * arithmetic (same grammar as the Python tool). Nothing in this class needs the network.
 */
final class VariantBank {
    static final class Tpl {
        String id, grade, book, chapter, topic, stem, answer, explain;
        int difficulty;
        long count;
        JSONArray params;
        String[] keywords;
    }

    static final class Q {
        String qid, grade, book, chapter, topic, q, answer, explain;
        int difficulty;
        String[] keywords;
    }

    private final List<Tpl> tpls = new ArrayList<Tpl>();
    private long total = 0;
    private long curated = 0;

    VariantBank(String json) throws Exception {
        JSONObject d = new JSONObject(json);
        curated = d.optLong("curated", 10500);
        JSONArray arr = d.getJSONArray("templates");
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.getJSONObject(i);
            Tpl t = new Tpl();
            t.id = o.getString("id");
            t.grade = o.optString("grade", "");
            t.book = o.optString("book", "");
            t.chapter = o.optString("chapter", "");
            t.topic = o.optString("topic", "");
            t.difficulty = o.optInt("difficulty", 1);
            t.stem = o.getString("stem");
            t.answer = o.getString("answer");
            t.explain = o.optString("explain", "");
            t.params = o.getJSONArray("params");
            JSONArray kws = o.optJSONArray("keywords");
            t.keywords = new String[kws == null ? 0 : kws.length()];
            for (int k = 0; kws != null && k < kws.length(); k++) t.keywords[k] = kws.optString(k, "");
            long n = 1;
            for (int p = 0; p < t.params.length(); p++) n *= pcount(t.params.getJSONObject(p));
            t.count = n;
            total += n;
            tpls.add(t);
        }
    }

    long total() { return total; }
    long curated() { return curated; }
    long grandTotal() { return total + curated; }
    List<Tpl> templates() { return tpls; }

    Q expand(int ti, long idx) {
        try {
            return expand0(ti, idx);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private Q expand0(int ti, long idx) throws Exception {
        Tpl t = tpls.get(ti);
        if (idx < 0 || idx >= t.count) idx = Math.floorMod(idx, t.count);
        Map<String, Rat> env = new HashMap<String, Rat>();
        long v = idx;
        for (int p = t.params.length() - 1; p >= 0; p--) {
            JSONObject po = t.params.getJSONObject(p);
            long c = pcount(po);
            int d = (int) (v % c);
            v /= c;
            env.put(po.getString("name"), Rat.of(value(po, d)));
        }
        Q q = new Q();
        q.qid = t.id + "#" + idx;
        q.grade = t.grade; q.book = t.book; q.chapter = t.chapter; q.topic = t.topic;
        q.difficulty = t.difficulty;
        q.q = render(t.stem, env);
        q.answer = render(t.answer, env);
        q.explain = render(t.explain, env);
        q.keywords = t.keywords == null ? new String[0] : t.keywords;
        return q;
    }

    long randomIndex(int ti, Random rnd) {
        long n = tpls.get(ti).count;
        if (n <= 1) return 0;
        return (long) (rnd.nextDouble() * n) % n;
    }

    /* ---------------- params ---------------- */
    private static long pcount(JSONObject p) {
        JSONArray vals = p.optJSONArray("values");
        if (vals != null) return vals.length();
        long lo = p.optLong("min", 0), hi = p.optLong("max", 0), step = p.optLong("step", 1);
        if (step < 1) step = 1;
        if (hi < lo) return 0;
        long n = (hi - lo) / step + 1;
        if (p.optBoolean("nz", false) && lo <= 0 && 0 <= hi && ((0 - lo) % step == 0)) n--;
        return n;
    }

    private static long value(JSONObject p, int d) {
        JSONArray vals = p.optJSONArray("values");
        if (vals != null) return vals.optLong(d, 0);
        return p.optLong("min", 0) + (long) d * p.optLong("step", 1);
    }

    /* ---------------- rational + expression evaluator ---------------- */
    private static final class Rat {
        final long n, d; // d > 0, reduced
        Rat(long n, long d) {
            if (d == 0) throw new ArithmeticException("div0");
            if (d < 0) { n = -n; d = -d; }
            long g = gcd(Math.abs(n), d);
            this.n = n / g; this.d = d / g;
        }
        static Rat of(long x) { return new Rat(x, 1); }
        Rat add(Rat o) { return new Rat(n * o.d + o.n * d, d * o.d); }
        Rat sub(Rat o) { return new Rat(n * o.d - o.n * d, d * o.d); }
        Rat mul(Rat o) { return new Rat(n * o.n, d * o.d); }
        Rat div(Rat o) { return new Rat(n * o.d, d * o.n); }
        Rat pow(long e) {
            Rat r = Rat.of(1), b = this;
            while (e > 0) {
                if ((e & 1) == 1) r = r.mul(b);
                b = b.mul(b);
                e >>= 1;
            }
            return r;
        }
    }

    private static long gcd(long a, long b) {
        while (b != 0) { long t = a % b; a = b; b = t; }
        return a == 0 ? 1 : a;
    }

    private static String ratStr(Rat v) {
        return v.d == 1 ? Long.toString(v.n) : (v.n + "/" + v.d);
    }

    private static final Pattern PH = Pattern.compile("\\{([^{}]+)\\}");

    private static String render(String fmt, Map<String, Rat> env) {
        Matcher m = PH.matcher(fmt);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            Rat r = eval(m.group(1), env);
            m.appendReplacement(sb, Matcher.quoteReplacement(ratStr(r)));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private static final class P {
        final String s; int i; final Map<String, Rat> env;
        P(String s, Map<String, Rat> env) { this.s = s; this.env = env; }
        void ws() { while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++; }
        boolean eat(char c) { ws(); if (i < s.length() && s.charAt(i) == c) { i++; return true; } return false; }
        Rat expr() {
            Rat v = term();
            while (true) {
                ws();
                if (i < s.length() && s.charAt(i) == '+') { i++; v = v.add(term()); }
                else if (i < s.length() && s.charAt(i) == '-') { i++; v = v.sub(term()); }
                else return v;
            }
        }
        Rat term() {
            Rat v = unary();
            while (true) {
                ws();
                if (i < s.length() && s.charAt(i) == '*') { i++; v = v.mul(unary()); }
                else if (i < s.length() && s.charAt(i) == '/') { i++; v = v.div(unary()); }
                else return v;
            }
        }
        Rat unary() {
            ws();
            if (i < s.length() && s.charAt(i) == '-') { i++; return Rat.of(0).sub(unary()); }
            if (i < s.length() && s.charAt(i) == '+') { i++; return unary(); }
            return power();
        }
        Rat power() {
            Rat v = atom();
            ws();
            if (i < s.length() && s.charAt(i) == '^') {
                i++;
                Rat e = unary();
                if (e.d != 1 || e.n < 0 || e.n > 30) throw new ArithmeticException("bad exponent");
                v = v.pow(e.n);
            }
            return v;
        }
        Rat atom() {
            ws();
            if (i >= s.length()) throw new IllegalArgumentException("expr end");
            char c = s.charAt(i);
            if (c == '(') {
                i++;
                Rat v = expr();
                ws();
                if (i >= s.length() || s.charAt(i) != ')') throw new IllegalArgumentException("missing )");
                i++;
                return v;
            }
            if (Character.isDigit(c)) {
                int j = i;
                while (i < s.length() && Character.isDigit(s.charAt(i))) i++;
                return Rat.of(Long.parseLong(s.substring(j, i)));
            }
            if (Character.isLetter(c) || c == '_') {
                int j = i;
                while (i < s.length() && (Character.isLetterOrDigit(s.charAt(i)) || s.charAt(i) == '_')) i++;
                String name = s.substring(j, i);
                Rat v = env.get(name);
                if (v == null) throw new IllegalArgumentException("unknown var " + name);
                return v;
            }
            throw new IllegalArgumentException("bad char " + c);
        }
    }

    private static Rat eval(String e, Map<String, Rat> env) {
        P p = new P(e, env);
        Rat r = p.expr();
        p.ws();
        if (p.i != e.length()) throw new IllegalArgumentException("trailing " + e);
        return r;
    }
}
