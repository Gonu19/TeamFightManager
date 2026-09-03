package com.teamfighter.tfm.ingest;

import com.teamfighter.tfm.ingest.entity.MatchRecord;

/**
 * 매치 하나의 신원 — <b>시즌 + 세이브의 게임 번호</b>.
 *
 * <h2>왜 게임 번호만으로는 안 되나</h2>
 *
 * 게임은 시즌이 넘어갈 때 지난 시즌의 경기 기록을 세이브에서 지우고(D6)
 * <b>{@code GameStat.ID} 를 0부터 다시 매긴다.</b> 그래서 번호 하나를 신원으로 쓰면
 * 새 시즌의 0번 경기가 지난 시즌의 0번 경기와 같은 것으로 읽힌다.
 *
 * <p>실측(슬롯 4): 세이브에 시즌 2022 경기 80건(ID 0~79)이 있는데 DB 에는 2021 경기
 * 158건(ID 0~157)이 있어 <b>80건 전부가 "이미 있다" 로 조용히 버려졌다.</b>
 * 적재는 성공으로 기록되고 오류도 안 났다 — 이 프로젝트가 가장 경계하는 실패 모양이다.
 *
 * <p>이 앱의 존재 이유가 "게임이 시즌마다 버리는 기록을 누적한다" 인데, 그 누적이
 * 시즌 경계에서 정확히 멈춰 있었다. 네 슬롯 전부 한 시즌씩만 들어 있던 것이 그 증거다.
 *
 * <h2>시즌이 두 칸에서 온다</h2>
 *
 * <ul>
 *   <li><b>공식전</b> — 세이브가 시점을 준다 ({@code season})</li>
 *   <li><b>스크림</b> — 세이브에 시점이 없다. 워처가 본 게임 내 날짜를 쓴다
 *       ({@code observed_season}, D8)</li>
 * </ul>
 *
 * <p>DB 의 유일 인덱스도 같은 식이다 ({@code COALESCE(season, observed_season)}).
 * <b>둘이 갈리면 코드가 넣으려는 것을 DB 가 막거나, DB 가 허락한 중복을 코드가 놓친다.</b>
 *
 * @param season 신원의 시즌. 둘 다 없으면 {@code null} — 그때는 시점을 모르는 것이고,
 *               {@code null} 끼리도 같은 신원으로 본다({@code NULLS NOT DISTINCT}).
 *               시점 없는 행이 무한히 쌓이는 것보다 막는 편이 낫다
 */
public record MatchKey(Integer season, Integer sourceGameId) {

    /** 이미 저장된 행의 신원. 공식전이면 {@code season}, 스크림이면 {@code observedSeason}. */
    public static MatchKey of(MatchRecord match) {
        Integer season = match.getSeason() != null ? match.getSeason() : match.getObservedSeason();
        return new MatchKey(season, match.getSourceGameId());
    }
}
