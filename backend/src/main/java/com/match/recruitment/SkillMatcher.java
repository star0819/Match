package com.match.recruitment;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;

/** 按技能去重计分，保留职位要求的顺序。 */
final class SkillMatcher {
    private SkillMatcher() {}

    private static final Map<String, String> ALIASES = Map.ofEntries(
            Map.entry("springboot","spring boot"), Map.entry("spring-boot","spring boot"),
            Map.entry("springcloud","spring cloud"), Map.entry("spring-cloud","spring cloud"),
            Map.entry("mybatis plus","mybatis-plus"), Map.entry("mybatisplus","mybatis-plus"),
            Map.entry("js","javascript"), Map.entry("ts","typescript"),
            Map.entry("nodejs","node.js"), Map.entry("vue.js","vue"), Map.entry("vuejs","vue"),
            Map.entry("react.js","react"), Map.entry("reactjs","react"),
            Map.entry("golang","go"), Map.entry("k8s","kubernetes"), Map.entry("postgres","postgresql"),
            Map.entry("csharp","c#"), Map.entry("cpp","c++"), Map.entry("py","python"));
    private static final List<String> COMMON = List.of("java","spring boot","spring cloud","mybatis",
            "mybatis-plus","oracle","mysql","redis","sql","python","javascript","typescript","vue",
            "react","docker","linux","git","c++","c#","go","excel","html","css","node.js","kotlin",
            "kubernetes","postgresql","mongodb","nginx","kafka","rabbitmq","elasticsearch","maven",
            "gradle","flask","django","fastapi","pytorch","tensorflow","pandas","figma","photoshop");
    private static final Pattern NEGATIVE = Pattern.compile(
            "(?:不熟悉|不了解|不掌握|不会|(?:未曾?|没有|没)(?:使用|接触|学|用|做|掌握)过?|"
            + "\\b(?:no experience (?:with|in)|never used|not familiar with))\\s*$");
    private static final Pattern AFTER = Pattern.compile("^\\s*(?:不熟悉|不了解|不会|无经验|零基础)");
    private static final Pattern VERSION = Pattern.compile(
            "^(vue|react|java|python|mysql|oracle|spring boot|html|css|c\\+\\+)[ -]?v?(\\d+(?:\\.\\d+)*[gc]?)$");
    private static final Map<String, Pattern> PATTERNS = new HashMap<>();
    static {
        for (String key : COMMON) PATTERNS.put(key, compile(key));
    }

    static String fold(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT)
                .replaceAll("[\\t ]+", " ").strip();
    }

    static List<String> normalize(List<String> values) {
        return values.stream().map(SkillMatcher::fold).map(s -> VERSION.matcher(s).replaceAll("$1 $2"))
                .map(s -> ALIASES.getOrDefault(s, s)).filter(s -> !s.isBlank()).distinct().toList();
    }

    private static Pattern compile(String key) {
        var specific = VERSION.matcher(key);
        if (specific.matches()) {
            return Pattern.compile("(?<![a-z0-9_])" + Pattern.quote(specific.group(1)) +
                    "[ -]?v?" + Pattern.quote(specific.group(2)) + "(?![a-z0-9_])");
        }
        StringJoiner names = new StringJoiner("|", "(?:", ")");
        names.add(Pattern.quote(key));
        ALIASES.forEach((alias, canonical) -> {
            if (canonical.equals(key)) names.add(Pattern.quote(alias));
        });
        // Only generic requirements accept a version suffix. Vue 2 does not satisfy Vue 3.
        String version = switch (key) {
            case "vue", "react", "java", "python", "mysql", "oracle", "spring boot", "html", "css", "c++" ->
                    "(?:[ -]?v?\\d+(?:\\.\\d+)*[gc]?)?";
            case "c" -> "(?![+#])";
            default -> "";
        };
        return Pattern.compile("(?<![a-z0-9_])" + names + version + "(?![a-z0-9_])");
    }

    static boolean present(String foldedText, String skill) {
        Pattern pattern = PATTERNS.get(skill);
        if (pattern == null) pattern = compile(skill);
        var m = pattern.matcher(foldedText);
        while (m.find()) {
            var before = foldedText.substring(Math.max(0, m.start()-40), m.start());
            var after = foldedText.substring(m.end(), Math.min(foldedText.length(), m.end()+12));
            if (!NEGATIVE.matcher(before).find() && !AFTER.matcher(after).find()) return true;
        }
        return false;
    }

    static List<String> extract(String text) {
        String folded = fold(text);
        return COMMON.stream().filter(s -> present(folded, s)).toList();
    }

    public record Match(int score, List<String> matched, List<String> missing) {}

    static Match match(String required, String text) {
        String folded = fold(text);
        var needs = normalize(Arrays.asList(required.split(",")));
        var matched = new ArrayList<String>();
        var missing = new ArrayList<String>();
        for (String skill : needs) {
            (present(folded, skill) ? matched : missing).add(skill);
        }
        int score = needs.isEmpty() ? 0 : Math.round(100f * matched.size() / needs.size());
        return new Match(score, matched, missing);
    }
}
