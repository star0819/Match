package com.match.recruitment;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.assertj.core.api.Assertions.assertThat;

class SkillMatcherTest {
    @ParameterizedTest
    @CsvSource(delimiter='|', value={
            "Java|JavaScript|0", "SQL|MySQL PostgreSQL|0", "C|C++ C#|0", "go|Django|0",
            "Java|熟练使用ＪＡＶＡ２１开发|100", "Vue|Vue3|100", "Vue3|Vue2|0",
            "Kubernetes|k8s|100", "Node.js|NodeJS|100", "c++|C++17|100",
            "spring boot|SpringBoot 4.0|100", "mybatis-plus|MyBatis Plus|100",
            "Redis|暂时不会 Redis|0", "Java|Java 不熟悉|0", "git|never used Git|0",
            "Rust|没做过 Go，熟悉 Rust|100", "用户研究|掌握用户研究|100",
            "a.b|axb|0", "a.b|a.b|100", "Python|未使用过Python，后来自学Python|100",
            "Java|''|0", "Vue 3|熟悉 Vue3.4|100", "Vue 3|Vue 30|0", "Go|没做过 Go|0"
    })
    void recognizesEvidence(String required, String text, int expected) {
        assertThat(SkillMatcher.match(required, text).score()).isEqualTo(expected);
    }

    @Test
    void aliasesAndRepeatedKeywordsCannotInflateScore() {
        var result = SkillMatcher.match("JS,JavaScript,Redis,Java,java","js js js JAVA");
        assertThat(result.score()).isEqualTo(67);
        assertThat(result.matched()).containsExactly("javascript","java");
        assertThat(result.missing()).containsExactly("redis");
    }

    @Test
    void emptyRequirementsDoNotGiveFreePoints() {
        assertThat(SkillMatcher.match("", "Java").score()).isZero();
        assertThat(SkillMatcher.match("Vue 3,Vue3,Rust","Vue3").score()).isEqualTo(50);
    }
}
