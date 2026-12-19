package com.gpbxbxh.math;

import org.json.JSONArray;
import org.json.JSONObject;

/** Keyword-based scoring for the practice bank and exam simulation. */
final class Score {
    private Score() {}

    static String norm(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= 0xFF01 && ch <= 0xFF5E) ch = (char) (ch - 0xFEE0);
            if (ch == 0x3000) ch = ' ';
            ch = Character.toLowerCase(ch);
            sb.append(ch);
        }
        String t = sb.toString();
        t = t.replace("根号", "√").replace("负", "-").replace("×", "*").replace("÷", "/")
                .replace("−", "-").replace("–", "-").replace("—", "-").replace("＝", "=")
                .replace("或", ",").replace("和", ",").replace("及", ",");
        t = t.replace("°", "").replace("度", "").replace("厘米", "").replace("cm", "")
                .replace("千米", "").replace("km", "").replace("米", "").replace("元", "")
                .replace("小时", "").replace("分钟", "").replace("本", "").replace("个", "")
                .replace("只", "").replace("人", "").replace("天", "").replace("倍", "")
                .replace("平方", "²").replace("立方", "³");
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < t.length(); i++) {
            char ch = t.charAt(i);
            if (Character.isWhitespace(ch)) continue;
            boolean punct = "，。；：！？、,.;:!?\"'“”‘’()（）[]【】{}<>《》".indexOf(ch) >= 0;
            if (punct) continue;
            out.append(ch);
        }
        String r = out.toString();
        if (r.startsWith("x=") || r.startsWith("y=") || r.startsWith("a=") || r.startsWith("b=")) r = r.substring(2);
        if (r.startsWith("答:") || r.startsWith("答案:")) r = r.substring(3);
        return r;
    }

    /** Option text for a letter ("A".."D") or null. */
    static String optionText(JSONObject q, String letter) {
        JSONArray opts = q.optJSONArray("options");
        if (opts == null || letter == null || letter.length() == 0) return null;
        char c = Character.toUpperCase(letter.charAt(0));
        int i = "ABCD".indexOf(c);
        if (i < 0 || i >= opts.length()) return null;
        return opts.optString(i);
    }

    /** For choice questions: accepts the option letter or the option text. */
    static boolean choiceCorrect(JSONObject q, String input) {
        String in = norm(input);
        if (in.isEmpty()) return false;
        JSONArray opts = q.optJSONArray("options");
        int ans = q.optInt("answer", -1);
        if (opts == null || ans < 0 || ans >= opts.length()) return false;
        String letter = String.valueOf("ABCD".charAt(ans)).toLowerCase();
        String text = norm(opts.optString(ans));
        if (in.equals(letter)) return true;
        if (!text.isEmpty() && (in.equals(text) || in.contains(text) || text.contains(in))) return true;
        // spoken "选B" / "b选项"
        if (in.length() <= 3 && in.contains(letter)) return true;
        return false;
    }

    /** Returns [score, matchedKeywords, totalKeywords]. */
    static int[] fillScore(JSONObject q, String input, int points) {
        String in = norm(input);
        JSONArray kws = q.optJSONArray("keywords");
        String answer = norm(q.optString("answerText", ""));
        if (kws == null || kws.length() == 0) {
            if (!answer.isEmpty() && (in.equals(answer) || in.contains(answer))) return new int[]{points, 1, 1};
            return new int[]{0, 0, 1};
        }
        int matched = 0;
        for (int i = 0; i < kws.length(); i++) {
            String k = norm(kws.optString(i, ""));
            if (k.isEmpty()) continue;
            if (in.contains(k) || k.equals(in)) matched++;
        }
        // if the full answer text is present, give full credit
        if (!answer.isEmpty() && in.contains(answer)) return new int[]{points, kws.length(), kws.length()};
        if (matched == 0) return new int[]{0, 0, kws.length()};
        if (matched >= kws.length()) return new int[]{points, kws.length(), kws.length()};
        int sc = (int) Math.round(points * matched / (double) kws.length());
        if (sc < 1) sc = 1;
        return new int[]{sc, matched, kws.length()};
    }

    static int score(JSONObject q, String input, int points) {
        if ("choice".equals(q.optString("type", "choice"))) {
            return choiceCorrect(q, input) ? points : 0;
        }
        return fillScore(q, input, points)[0];
    }
}
