package com.teamfighter.tfm.story;

import com.teamfighter.tfm.parser.common.MatchScheduleParser;
import com.teamfighter.tfm.parser.common.ParsedSchedule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * 실물 세이브의 순위 태그를 <b>눈으로 본다.</b> 단언하지 않는다.
 *
 * <p>{@code TFM_PEEK_SAVE} 로 켠다. 기본은 꺼짐 — 이 PC 밖에는 세이브가 없고,
 * 있어도 내용이 사람마다 달라 고정할 값이 없다. {@code PromptPeekTest} 와 같은 방식이다.
 *
 * <pre>
 * $env:TFM_PEEK_SAVE='...\slot_639238777649706504.tfm'
 * .\gradlew.bat test --tests '*RankPeekTest' -i
 * </pre>
 */
class RankPeekTest {

    @Test
    @EnabledIfEnvironmentVariable(named = "TFM_PEEK_SAVE", matches = ".+")
    @DisplayName("실물 세이브의 순위 태그를 찍어 본다")
    void peekRankTags() throws Exception {
        Path save = Path.of(System.getenv("TFM_PEEK_SAVE"));
        List<ParsedSchedule> schedules = MatchScheduleParser.read(save);

        // 팀 이름표가 없으므로 번호로 부른다 (D57). 순위 숫자를 보는 것이 목적이다.
        NameBook names = new NameBook() {
            @Override public String teamName(Integer teamId) {
                return teamId == null ? null : "팀" + teamId;
            }
            @Override public String competitionName(String key) {
                return null;
            }
        };

        SeasonBook book = new SeasonBook(schedules);
        Map<Integer, Long> perDay = new java.util.TreeMap<>();
        schedules.stream()
                .filter(ParsedSchedule::isPlayed)
                .filter(s -> s.day() != null)
                .forEach(s -> perDay.merge(s.day(), 1L, Long::sum));
        System.out.println("=== 하루에 열린 경기 수 ===");
        perDay.forEach((day, n) -> System.out.println("  " + day + "일차: " + n + "경기"));

        System.out.println("=== 순위 태그 (치른 경기 순) ===");
        schedules.stream()
                .filter(ParsedSchedule::isPlayed)
                .filter(s -> s.day() != null)
                .sorted(java.util.Comparator.comparing(ParsedSchedule::day))
                .forEach(s -> book.tagsFor(s, names).stream()
                        .filter(t -> t.startsWith("순위"))
                        .findFirst()
                        .ifPresent(t -> System.out.println("  " + t)));
    }
}
