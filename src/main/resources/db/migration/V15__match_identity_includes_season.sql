-- 매치 신원에 시즌을 넣는다 (2026-09-04, decisions/D87)
--
-- 게임은 시즌이 넘어갈 때 지난 시즌의 경기 기록을 세이브에서 지우고(D6)
-- **GameStat.ID 를 0부터 다시 매긴다.** 그런데 매치 신원이 게임 ID 하나였다:
--
--     UNIQUE (slot_id, match_type, source_game_id)
--
-- 그래서 새 시즌의 0번 경기가 지난 시즌의 0번 경기와 같은 것으로 취급됐다.
-- 실측(슬롯 4): 세이브에 시즌 2022 경기 80건(ID 0~79)이 있는데 DB 에는 2021 경기
-- 158건(ID 0~157)이 있어 **80건 전부가 "이미 있다" 로 조용히 버려졌다.**
-- 적재는 성공으로 기록되고(new_matches=0) 오류도 안 났다.
--
-- 이 앱의 존재 이유가 "게임이 시즌마다 버리는 기록을 누적한다" 인데, 그 누적이
-- 시즌 경계에서 정확히 멈춰 있었다. 실제로 네 슬롯 전부 한 시즌씩만 들어 있었다.
--
-- 신원의 시즌은 두 칸에서 온다. 공식전은 세이브가 시점을 주고(season),
-- 스크림은 시점이 없어 워처가 본 게임 내 날짜를 쓴다(observed_season, D8).
-- 실측으로 공식 856행 전부 season 이 있고 스크림 420행 전부 observed_season 이 있다.
--
-- NULLS NOT DISTINCT: 혹시 둘 다 비는 행이 생기면 그때는 <b>막는 쪽</b>이 맞다.
-- 기본값(NULL 끼리 다르게 봄)이면 시점 없는 행이 무한히 쌓인다.

SET client_encoding = 'UTF8';


-- 1. 새 신원을 먼저 만든다.
--
--    먼저 만드는 이유: 이 인덱스가 안 서면 데이터에 이미 충돌이 있다는 뜻이고,
--    그때 옛 제약을 이미 지웠다면 되돌릴 것이 없다. 새것이 선 뒤에 옛것을 지운다.
--    (시즌을 <b>더하는</b> 것이라 기존 데이터에서는 반드시 선다 — 더 잘게 나눌 뿐이다)
CREATE UNIQUE INDEX match_record_identity_key
    ON match_record (slot_id, match_type, (COALESCE(season, observed_season)), source_game_id)
    NULLS NOT DISTINCT;


-- 2. 옛 신원을 걷어낸다. 이게 남아 있으면 새 시즌의 0번이 여전히 막힌다.
ALTER TABLE match_record
    DROP CONSTRAINT match_record_slot_id_match_type_source_game_id_key;


-- 3. 이미 적재된 세이브를 다시 읽게 한다.
--
--    ingest_run 은 (slot_id, file_hash) 로 "이미 성공했다" 를 기억한다. 그 기록이
--    남아 있으면 같은 파일을 다시 넣어도 IngestServiceImpl 이 해시 중복으로 멈춘다.
--    지금 세이브 안에 살아 있는 시즌 2022 경기를 되찾으려면 그 기억을 지워야 한다.
--
--    <b>성공 기록만 지운다.</b> 실패 기록은 남긴다 — 무엇이 왜 실패했는지가
--    이 표의 존재 이유이고, 그것까지 지우면 되돌릴 수 없다.
--
--    적재 자체는 멱등이다. 이미 들어간 경기는 위 신원 검사에서 걸러지므로
--    다시 읽어도 늘어나는 것은 <b>지금까지 못 넣던 것</b>뿐이다.
DELETE FROM ingest_run WHERE error_message IS NULL;
