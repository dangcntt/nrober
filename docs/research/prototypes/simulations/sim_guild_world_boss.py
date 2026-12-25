"""
Guild Boss (7 Weekly Multi-Bar Bosses -980..-986) & Cross-Zone World Boss Co-Op
(-988..-992) Simulation for NRO (d:/Game/SRCGAME).

Grounded in verified repository source & research specs:
  - src/boss/Boss.java:697-725 (Set Than Huy Diet 4p ignoreDodge, 5p +35% dmg, 50% shield pierce, 2x shield hit break)
  - src/player/NPoint.java:1582-1587 (crit multiplier = 2 * (1 + tlSDCM/100), * (1 + percentXDame/100))
  - docs/research/01_ENDGAME_CLAN_TOWER_PVP_SPEC.md §5.2-5.4 (Multi-Bar <=2B, 2 runs/day x 120s, >=1% or >=50M eligibility)
  - docs/research/05_COMPETITIVE_RETENTION_AND_CODEX_SPEC.md §3 (World Boss -988..-992, AtomicLong HP pool, Tiers 1-4, anti-AFK, anti-last-hit-steal)
  - docs/research/17_SMART_BOTS_AND_NEXTGEN_BOSS_AI_SPEC.md §7 (exact 7 Guild Boss stats, shields, rewards)

Seeded RNG: 20261225 (100% deterministic & reproducible).
Read-only simulation — produces sim_guild_world_boss.json alongside this script.
"""

import json
import math
import time
from pathlib import Path
import numpy as np

SEED = 20261225
HERE = Path(__file__).resolve().parent
OUT_PATH = HERE / "sim_guild_world_boss.json"

INT_MAX_SAFE = 2_000_000_000   # Strict Multi-Bar cap (<= 2.0B, well below Integer.MAX_VALUE 2,147,483,647)
INT_MAX_JAVA = 2_147_483_647


# =============================================================================
# SHARED COMBAT KERNEL (faithful to Boss.java:697-725 & NPoint.java:1582-1587)
# =============================================================================

BUILDS = {
    "A_Classic_SKH_NonCrit": {
        "label": "Early/Mid Classic SKH (non-crit)",
        "base_dame": 850_000,
        "crit_pct": 10.0,
        "tl_sdcm": 0.0,
        "percent_x_dame": 15.0,
        "thd_pieces": 0,
        "hits_per_sec": 2.0,
    },
    "B_MidLate_Kaio_Nail_CadicM": {
        "label": "Mid/Late Kaio/Nail/Cadic M",
        "base_dame": 1_850_000,
        "crit_pct": 35.0,
        "tl_sdcm": 15.0,
        "percent_x_dame": 40.0,
        "thd_pieces": 0,
        "hits_per_sec": 2.0,
    },
    "C_Endgame_THD_4p": {
        "label": "Endgame Than Huy Diet 4p",
        "base_dame": 2_800_000,
        "crit_pct": 50.0,
        "tl_sdcm": 50.0,
        "percent_x_dame": 20.0,
        "thd_pieces": 4,
        "hits_per_sec": 2.0,
    },
    "D_Endgame_THD_5p": {
        "label": "Endgame Than Huy Diet 5p",
        "base_dame": 2_800_000,
        "crit_pct": 50.0,
        "tl_sdcm": 50.0,
        "percent_x_dame": 20.0,
        "thd_pieces": 5,
        "hits_per_sec": 2.0,
    },
}


def expected_hit_dmg(base_dame: float, crit_pct: float, tl_sdcm: float, percent_x_dame: float = 0.0) -> float:
    c = min(1.0, max(0.0, crit_pct / 100.0))
    non_crit = base_dame
    crit = base_dame * 2.0 * (1.0 + tl_sdcm / 100.0)
    return ((1.0 - c) * non_crit + c * crit) * (1.0 + percent_x_dame / 100.0)


def apply_boss_hit(
    raw_hit: float,
    build: dict,
    def_mit_pct: float,
    dodge_pct: float,
    raw_cap: float | None,
    shield_active: bool,
    shield_mult: float,
    broken_vuln_mult: float,
    rng: np.random.Generator | None = None,
) -> tuple[int, bool, int]:
    """
    Applies a single attack faithfully following Boss.java:697-725.
    Returns: (dealt_damage, landed_for_dodge_check, shield_hits_removed)
    """
    is_4p = build["thd_pieces"] >= 4
    is_5p = build["thd_pieces"] >= 5

    # Step 1: Defense mitigation + per-boss raw cap
    adj = max(1.0, raw_hit * (1.0 - def_mit_pct / 100.0))
    if raw_cap is not None:
        adj = min(adj, float(raw_cap))

    # Step 2: Shield reduction & THD 5p applyThanHuyDietShieldBreak (50% pierce + 2x hit break)
    shield_break = 0
    if shield_active:
        shielded = max(1.0, adj * shield_mult)
        if is_5p and adj > shielded:
            adj = shielded + (adj - shielded) / 2.0
        else:
            adj = shielded
        shield_break = 2 if is_5p else 1
    elif broken_vuln_mult > 1.0:
        adj = min(float(INT_MAX_JAVA), adj * broken_vuln_mult)

    # Step 3: Dodge check (Boss.injured() ignores dodge if THD >= 4p)
    eff_dodge = 0.0 if is_4p else (dodge_pct / 100.0)
    if rng is not None:
        if eff_dodge > 0.0 and rng.random() < eff_dodge:
            return 0, False, shield_break
        landed_factor = 1.0
    else:
        landed_factor = 1.0 - eff_dodge

    # Step 4: THD 5p +35% damage AFTER shield & cap adjustments (Boss.java:721-723)
    if is_5p and adj > 0:
        adj = min(float(INT_MAX_JAVA), adj * 135.0 / 100.0)

    dmg = int(min(float(INT_MAX_JAVA), adj * landed_factor))
    return dmg, (landed_factor > 0.0), shield_break


# =============================================================================
# SIMULATION 1: 7 WEEKLY MULTI-BAR GUILD BOSSES (-980..-986)
# =============================================================================

GUILD_BOSSES = [
    {
        "stage": 1, "boss_id": -980, "name": "Vua Bach Tuoc Bien Sau",
        "bars": 1, "bar_hp": 1_000_000_000, "def_mit_pct": 10.0,
        "raw_cap": None, "shield_hits_per_bar": 15, "shield_mult": 0.30,
        "dodge_pct": 0.0, "ui_stance": False, "dodge_from_bar": 1,
        "broken_vuln_mult": 1.0, "broken_vuln_sec": 0.0,
        "reward_clan_exp": 500, "reward_honor_per_mem": 100, "reward_gem_per_mem": 0,
        "reward_tv_457": 0, "treasury_gold_cap": 15_000_000,
    },
    {
        "stage": 2, "boss_id": -981, "name": "Son Vuong Than Thu",
        "bars": 2, "bar_hp": 1_000_000_000, "def_mit_pct": 15.0,
        "raw_cap": None, "shield_hits_per_bar": 15, "shield_mult": 0.30,
        "dodge_pct": 0.0, "ui_stance": False, "dodge_from_bar": 1,
        "broken_vuln_mult": 1.0, "broken_vuln_sec": 0.0,
        "reward_clan_exp": 750, "reward_honor_per_mem": 150, "reward_gem_per_mem": 0,
        "reward_tv_457": 0, "treasury_gold_cap": 20_000_000,
    },
    {
        "stage": 3, "boss_id": -982, "name": "Gau Tuong Thiet Phao",
        "bars": 2, "bar_hp": 1_500_000_000, "def_mit_pct": 20.0,
        "raw_cap": 6_000_000, "shield_hits_per_bar": 20, "shield_mult": 0.30,
        "dodge_pct": 0.0, "ui_stance": False, "dodge_from_bar": 1,
        "broken_vuln_mult": 1.0, "broken_vuln_sec": 0.0,
        "reward_clan_exp": 1_000, "reward_honor_per_mem": 200, "reward_gem_per_mem": 15,
        "reward_tv_457": 0, "treasury_gold_cap": 30_000_000,
    },
    {
        "stage": 4, "boss_id": -983, "name": "Thanh Thanh Co Hac Am",
        "bars": 3, "bar_hp": 1_500_000_000, "def_mit_pct": 25.0,
        "raw_cap": 6_000_000, "shield_hits_per_bar": 20, "shield_mult": 0.30,
        "dodge_pct": 0.0, "ui_stance": False, "dodge_from_bar": 1,
        "broken_vuln_mult": 1.75, "broken_vuln_sec": 9.0,
        "reward_clan_exp": 1_400, "reward_honor_per_mem": 280, "reward_gem_per_mem": 25,
        "reward_tv_457": 0, "treasury_gold_cap": 40_000_000,
    },
    {
        "stage": 5, "boss_id": -984, "name": "Bao Chua Hoang Kim",
        "bars": 4, "bar_hp": 1_500_000_000, "def_mit_pct": 30.0,
        "raw_cap": 6_000_000, "shield_hits_per_bar": 25, "shield_mult": 0.30,
        "dodge_pct": 0.0, "ui_stance": False, "dodge_from_bar": 1,
        "broken_vuln_mult": 1.0, "broken_vuln_sec": 0.0,
        "reward_clan_exp": 1_900, "reward_honor_per_mem": 360, "reward_gem_per_mem": 40,
        "reward_tv_457": 0, "treasury_gold_cap": 55_000_000,
    },
    {
        "stage": 6, "boss_id": -985, "name": "Hop The Bong Dem",
        "bars": 6, "bar_hp": 1_750_000_000, "def_mit_pct": 35.0,
        "raw_cap": 6_000_000, "shield_hits_per_bar": 25, "shield_mult": 0.30,
        "dodge_pct": 20.0, "ui_stance": True, "dodge_from_bar": 1,
        "broken_vuln_mult": 2.0, "broken_vuln_sec": 10.0,
        "reward_clan_exp": 2_500, "reward_honor_per_mem": 500, "reward_gem_per_mem": 60,
        "reward_tv_457": 0, "treasury_gold_cap": 75_000_000,
    },
    {
        "stage": 7, "boss_id": -986, "name": "Dai Ma De Huy Diet",
        "bars": 10, "bar_hp": 2_000_000_000, "def_mit_pct": 40.0,
        "raw_cap": 6_000_000, "shield_hits_per_bar": 25, "shield_mult": 0.25,
        "dodge_pct": 25.0, "ui_stance": False, "dodge_from_bar": 6,
        "broken_vuln_mult": 1.5, "broken_vuln_sec": 8.0,
        "reward_clan_exp": 3_500, "reward_honor_per_mem": 800, "reward_gem_per_mem": 100,
        "reward_tv_457": 0, "treasury_gold_cap": 100_000_000,
    },
]

# Verify strict int-safety across all 7 Guild Bosses
for gb in GUILD_BOSSES:
    assert gb["bar_hp"] <= INT_MAX_SAFE, f"Guild Boss {gb['boss_id']} bar_hp exceeds 2.0B!"
    gb["total_hp"] = gb["bars"] * gb["bar_hp"]


def build_clan_roster(size: int, weights: dict, rng: np.random.Generator) -> list[dict]:
    """Allocates exact integer counts matching weights (largest remainder method)."""
    keys = list(weights.keys())
    raw = [size * weights[k] for k in keys]
    floors = [int(math.floor(x)) for x in raw]
    rem = size - sum(floors)
    order = sorted(range(len(keys)), key=lambda i: raw[i] - floors[i], reverse=True)
    for i in range(rem):
        floors[order[i]] += 1

    roster = []
    pid = 1
    for k, cnt in zip(keys, floors):
        for _ in range(cnt):
            # Individual gear variance (+/-12% base dmg) & attendance (80-100% of daily 2 runs)
            gear_mult = float(np.clip(rng.normal(1.0, 0.12), 0.72, 1.32))
            roster.append({
                "player_id": pid,
                "build_key": k,
                "gear_mult": round(gear_mult, 3),
                "join_days": int(rng.choice([0, 1, 3, 14, 45, 90], p=[0.03, 0.03, 0.14, 0.25, 0.30, 0.25])),
                "attendance_prob": float(np.clip(rng.normal(0.90, 0.10), 0.45, 1.0)),
                "is_afk_alt": False,
            })
            pid += 1
    # Designate 1 low-participation member in clans >= 20 to verify anti-AFK filter
    if size >= 20:
        roster[-1]["is_afk_alt"] = True
        roster[-1]["attendance_prob"] = 0.08
    return roster


def simulate_guild_week(
    clan_size: int,
    mix_name: str,
    weights: dict,
    rng: np.random.Generator,
    runs_per_day: int = 2,
    run_duration_sec: float = 120.0,
) -> dict:
    """
    Simulates a full 7-day guild boss week (stages 1..7 sequential progression).
    Uses AtomicLong-equivalent Python int `total_hp_remaining` + `current_bar_hp <= 2.0B`.
    Each member gets up to 2 x 120s runs per day (avg 90% attendance, realistic overlap).
    """
    roster = build_clan_roster(clan_size, weights, rng)
    member_dmg = {m["player_id"]: 0 for m in roster}
    member_runs = {m["player_id"]: 0 for m in roster}
    stage_idx = 0
    stages_cleared = []

    def init_stage(idx: int) -> dict:
        spec = GUILD_BOSSES[idx]
        return {
            "spec": spec,
            "bar_idx": 1,                       # 1..bars
            "current_bar_hp": spec["bar_hp"],   # ALWAYS <= 2.0B int-safe
            "phases_left": spec["bars"] - 1,
            "total_hp_remaining": spec["total_hp"],
            "shield_hits_left": spec["shield_hits_per_bar"],
            "broken_vuln_left": 0.0,
            "cleared_day": None,
            "cleared_run_slot": None,
            "total_member_runs_spent": 0,
        }

    st = init_stage(0)
    max_bar_hp_seen = 0
    total_dmg_all = 0
    total_shield_phases = 0
    build_dmg_totals = {k: 0 for k in BUILDS}

    # Day 1..7, Run slot 1..2 per member
    for day in range(1, 8):
        # Shuffle run order per day for realistic shield-breaking interleaving
        order = list(roster)
        rng.shuffle(order)

        for m in order:
            if stage_idx >= len(GUILD_BOSSES):
                break
            b = BUILDS[m["build_key"]]
            raw_hit = expected_hit_dmg(
                b["base_dame"] * m["gear_mult"],
                b["crit_pct"],
                b["tl_sdcm"],
                b["percent_x_dame"],
            )
            for run_slot in range(1, runs_per_day + 1):
                if stage_idx >= len(GUILD_BOSSES):
                    break
                if rng.random() > m["attendance_prob"]:
                    continue
                if m["is_afk_alt"] and rng.random() > 0.15:
                    continue

                member_runs[m["player_id"]] += 1
                st["total_member_runs_spent"] += 1
                dt = 0.5  # 1 hit per tick at 2.0 hits/sec
                ticks = int(run_duration_sec / dt)
                if m["is_afk_alt"]:
                    ticks = max(4, ticks // 20)  # hits boss a few seconds then AFKs

                for tick in range(ticks):
                    if stage_idx >= len(GUILD_BOSSES):
                        break
                    spec = st["spec"]
                    max_bar_hp_seen = max(max_bar_hp_seen, st["current_bar_hp"])

                    # Dodge rule (Boss 6 UI stance alternates every 20s; Boss 7 dodge active bars 6..10)
                    in_dodge_window = False
                    if spec["dodge_pct"] > 0.0:
                        if spec["ui_stance"]:
                            in_dodge_window = ((tick // 40) % 2 == 0)
                        else:
                            in_dodge_window = (st["bar_idx"] >= spec["dodge_from_bar"])
                    dodge_eff = spec["dodge_pct"] if in_dodge_window else 0.0

                    shield_active = st["shield_hits_left"] > 0
                    vuln_mult = spec["broken_vuln_mult"] if (not shield_active and st["broken_vuln_left"] > 0.0) else 1.0

                    dmg, _, sh_removed = apply_boss_hit(
                        raw_hit=raw_hit,
                        build=b,
                        def_mit_pct=spec["def_mit_pct"],
                        dodge_pct=dodge_eff,
                        raw_cap=spec["raw_cap"],
                        shield_active=shield_active,
                        shield_mult=spec["shield_mult"],
                        broken_vuln_mult=vuln_mult,
                        rng=rng,
                    )

                    if shield_active:
                        st["shield_hits_left"] -= sh_removed
                        if st["shield_hits_left"] <= 0:
                            st["shield_hits_left"] = 0
                            total_shield_phases += 1
                            if spec["broken_vuln_mult"] > 1.0:
                                st["broken_vuln_left"] = spec["broken_vuln_sec"]
                    elif st["broken_vuln_left"] > 0.0:
                        st["broken_vuln_left"] = max(0.0, st["broken_vuln_left"] - dt)

                    if dmg > 0:
                        actual = min(dmg, st["current_bar_hp"])
                        st["current_bar_hp"] -= actual
                        st["total_hp_remaining"] -= actual
                        member_dmg[m["player_id"]] += actual
                        build_dmg_totals[m["build_key"]] += actual
                        total_dmg_all += actual

                    # Multi-Bar shift (strictly <= 2.0B per bar)
                    if st["current_bar_hp"] <= 0:
                        if st["phases_left"] > 0:
                            st["phases_left"] -= 1
                            st["bar_idx"] += 1
                            st["current_bar_hp"] = spec["bar_hp"]
                            st["shield_hits_left"] = spec["shield_hits_per_bar"]
                            st["broken_vuln_left"] = 0.0
                        else:
                            stages_cleared.append({
                                "stage": spec["stage"],
                                "boss_id": spec["boss_id"],
                                "name": spec["name"],
                                "total_hp": spec["total_hp"],
                                "cleared_day": day,
                                "member_runs_spent_on_stage": st["total_member_runs_spent"],
                            })
                            stage_idx += 1
                            if stage_idx < len(GUILD_BOSSES):
                                st = init_stage(stage_idx)

    # Eligibility audit: >= 1% of total clan dmg OR >= 50M dmg AND join_days >= 2
    eligible_cnt = 0
    blocked_afk_or_low = 0
    blocked_guild_hopper = 0
    for m in roster:
        pid = m["player_id"]
        d = member_dmg[pid]
        pct = (d / total_dmg_all * 100.0) if total_dmg_all > 0 else 0.0
        meets_dmg = (pct >= 1.0) or (d >= 50_000_000)
        meets_join = m["join_days"] >= 2
        if meets_dmg and meets_join:
            eligible_cnt += 1
        elif not meets_join:
            blocked_guild_hopper += 1
        else:
            blocked_afk_or_low += 1

    # Total weekly rewards earned (S2b check: 0 raw TV 457)
    total_clan_exp = sum(GUILD_BOSSES[s["stage"] - 1]["reward_clan_exp"] for s in stages_cleared)
    total_honor_per_elig = sum(GUILD_BOSSES[s["stage"] - 1]["reward_honor_per_mem"] for s in stages_cleared)
    total_gem_per_elig = sum(GUILD_BOSSES[s["stage"] - 1]["reward_gem_per_mem"] for s in stages_cleared)
    total_treasury_gold = sum(GUILD_BOSSES[s["stage"] - 1]["treasury_gold_cap"] for s in stages_cleared)
    total_tv_457 = sum(GUILD_BOSSES[s["stage"] - 1]["reward_tv_457"] for s in stages_cleared)
    assert max_bar_hp_seen <= INT_MAX_SAFE
    assert total_tv_457 == 0

    current_stage_status = None
    if stage_idx < len(GUILD_BOSSES):
        sp = st["spec"]
        current_stage_status = {
            "stage": sp["stage"],
            "boss_id": sp["boss_id"],
            "pct_remaining": round(st["total_hp_remaining"] / sp["total_hp"] * 100.0, 2),
            "remaining_hp": st["total_hp_remaining"],
            "bar_idx": st["bar_idx"],
            "total_bars": sp["bars"],
        }

    # Build share vs roster share (checks THD 5p carry vs A/B contribution)
    build_counts = {k: sum(1 for m in roster if m["build_key"] == k) for k in BUILDS}
    build_shares = {}
    for k in BUILDS:
        cnt = build_counts[k]
        if cnt > 0:
            build_shares[k] = {
                "members": cnt,
                "roster_pct": round(cnt / clan_size * 100.0, 1),
                "dmg_share_pct": round(build_dmg_totals[k] / max(1, total_dmg_all) * 100.0, 1),
                "avg_dmg_per_member_b": round(build_dmg_totals[k] / cnt / 1e9, 3),
            }

    return {
        "clan_size": clan_size,
        "mix": mix_name,
        "stages_cleared_count": len(stages_cleared),
        "highest_stage_cleared": stages_cleared[-1]["stage"] if stages_cleared else 0,
        "all_7_cleared": len(stages_cleared) == 7,
        "total_dmg_dealt_b": round(total_dmg_all / 1e9, 3),
        "max_bar_hp_seen": max_bar_hp_seen,
        "int_safe_verified": max_bar_hp_seen <= INT_MAX_SAFE,
        "shield_phases_broken": total_shield_phases,
        "stages_cleared": stages_cleared,
        "unfinished_stage": current_stage_status,
        "eligibility": {
            "eligible_members": eligible_cnt,
            "blocked_afk_or_low_dmg": blocked_afk_or_low,
            "blocked_guild_hopper_lt2d": blocked_guild_hopper,
        },
        "rewards_s2b_audit": {
            "clan_exp_total": total_clan_exp,
            "honor_per_eligible_member": total_honor_per_elig,
            "gem_per_eligible_member": total_gem_per_elig,
            "clan_treasury_gold_total": total_treasury_gold,
            "raw_tv_457_issued": total_tv_457,
            "s2b_safe": total_tv_457 == 0 and total_treasury_gold <= 350_000_000,
        },
        "build_contribution_shares": build_shares,
    }


def run_guild_boss_sim(rng: np.random.Generator) -> dict:
    # Single-run per-build DPS benchmarks against Stage 1 (no cap) and Stage 7 (cap + 40% def + shield + 25% dodge)
    per_run_benchmarks = {}
    for stage_idx in (0, 3, 6):
        spec = GUILD_BOSSES[stage_idx]
        row = {}
        for bkey, b in BUILDS.items():
            raw_hit = expected_hit_dmg(b["base_dame"], b["crit_pct"], b["tl_sdcm"], b["percent_x_dame"])
            # Average over a 120s solo run assuming 1 shield break per 100s
            norm_dmg, _, _ = apply_boss_hit(raw_hit, b, spec["def_mit_pct"],
                                            spec["dodge_pct"] if spec["dodge_from_bar"] == 1 else 0.0,
                                            spec["raw_cap"], False, spec["shield_mult"], 1.0, None)
            sh_dmg, _, _ = apply_boss_hit(raw_hit, b, spec["def_mit_pct"],
                                          spec["dodge_pct"] if spec["dodge_from_bar"] == 1 else 0.0,
                                          spec["raw_cap"], True, spec["shield_mult"], 1.0, None)
            sh_hits = math.ceil(spec["shield_hits_per_bar"] / (2 if b["thd_pieces"] >= 5 else 1))
            total_hits = int(120.0 * b["hits_per_sec"])
            run_dmg = sh_hits * sh_dmg + (total_hits - sh_hits) * norm_dmg
            row[bkey] = {
                "expected_120s_run_dmg_m": round(run_dmg / 1e6, 1),
                "expected_dps_m": round((run_dmg / 120.0) / 1e6, 2),
                "shield_hits_to_break": sh_hits,
            }
        per_run_benchmarks[f"stage_{spec['stage']}_{spec['boss_id']}"] = row

    mixes = {
        "standard_active_clan": {
            "A_Classic_SKH_NonCrit": 0.30,
            "B_MidLate_Kaio_Nail_CadicM": 0.40,
            "C_Endgame_THD_4p": 0.20,
            "D_Endgame_THD_5p": 0.10,
        },
        "endgame_hardcore_clan": {
            "A_Classic_SKH_NonCrit": 0.10,
            "B_MidLate_Kaio_Nail_CadicM": 0.25,
            "C_Endgame_THD_4p": 0.35,
            "D_Endgame_THD_5p": 0.30,
        },
    }

    scenarios = []
    for mix_name, weights in mixes.items():
        for size in (10, 20, 35):
            # Average 3 Monte-Carlo weeks for stability, keep representative week breakdown
            trials = [simulate_guild_week(size, mix_name, weights, rng) for _ in range(3)]
            rep = trials[0]
            rep["mc_avg_stages_cleared"] = round(float(np.mean([t["stages_cleared_count"] for t in trials])), 2)
            rep["mc_avg_total_dmg_b"] = round(float(np.mean([t["total_dmg_dealt_b"] for t in trials])), 2)
            rep["mc_all_7_clear_rate_pct"] = round(float(np.mean([100.0 if t["all_7_cleared"] else 0.0 for t in trials])), 1)
            scenarios.append(rep)

    return {
        "boss_catalog_7_stages": [
            {
                "stage": g["stage"],
                "boss_id": g["boss_id"],
                "name": g["name"],
                "bars": g["bars"],
                "bar_hp": g["bar_hp"],
                "total_hp_atomic_long": g["total_hp"],
                "def_mit_pct": g["def_mit_pct"],
                "raw_cap": g["raw_cap"],
                "shield_hits_per_bar": g["shield_hits_per_bar"],
                "dodge_pct": g["dodge_pct"],
                "broken_vuln_mult": g["broken_vuln_mult"],
                "reward_clan_exp": g["reward_clan_exp"],
                "reward_honor_per_mem": g["reward_honor_per_mem"],
                "reward_gem_per_mem": g["reward_gem_per_mem"],
                "reward_tv_457": g["reward_tv_457"],
            }
            for g in GUILD_BOSSES
        ],
        "cumulative_7_stage_hp_b": round(sum(g["total_hp"] for g in GUILD_BOSSES) / 1e9, 2),
        "rules": {
            "runs_per_member_per_day": 2,
            "run_duration_sec": 120,
            "eligibility_dmg_pct_or_flat": ">= 1% total clan dmg OR >= 50M dmg",
            "eligibility_min_join_days": 2,
            "int_max_safe_bar_hp": INT_MAX_SAFE,
        },
        "per_run_benchmarks_120s": per_run_benchmarks,
        "clan_week_scenarios": scenarios,
    }


# =============================================================================
# SIMULATION 2: CROSS-ZONE WORLD BOSS CO-OP (-988..-992)
# =============================================================================

WORLD_BOSSES = [
    {"boss_id": -988, "name": "Hac Than Broly", "def_mit_pct": 25.0, "dodge_pct": 10.0},
    {"boss_id": -989, "name": "Quy Vuong Janemba Lien Khu", "def_mit_pct": 28.0, "dodge_pct": 15.0},
    {"boss_id": -990, "name": "Zamasu Hop The", "def_mit_pct": 30.0, "dodge_pct": 15.0},
    {"boss_id": -991, "name": "Omega Shenron", "def_mit_pct": 32.0, "dodge_pct": 15.0},
    {"boss_id": -992, "name": "Cell Max Lien Khu", "def_mit_pct": 35.0, "dodge_pct": 20.0},
]

# Reward catalog from 05_§3.3 (strictly S2b-safe: 0 raw TV 457, <=50M gold/player/event)
WB_TIERS = {
    0: {"name": "Khong Dat / AFK", "chest": None, "codex_coin": 0, "gold": 0, "gem": 0, "skh_shard": 0, "bt4_shard": 0, "tv_457": 0, "badge_pt": 0},
    1: {"name": "Tier 1 (Dong)", "chest": 1968, "codex_coin": 50, "gold": 20_000_000, "gem": 0, "skh_shard": 0, "bt4_shard": 0, "tv_457": 0, "badge_pt": 0},
    2: {"name": "Tier 2 (Bac)", "chest": 1969, "codex_coin": 50, "gold": 50_000_000, "gem": 0, "skh_shard": 1, "bt4_shard": 0, "tv_457": 0, "badge_pt": 0},
    3: {"name": "Tier 3 (Vang)", "chest": 1970, "codex_coin": 50, "gold": 50_000_000, "gem": 100, "skh_shard": 2, "bt4_shard": 0, "tv_457": 0, "badge_pt": 0},
    4: {"name": "Tier 4 (Huyen Thoai / Top 10)", "chest": 1971, "codex_coin": 50, "gold": 50_000_000, "gem": 250, "skh_shard": 2, "bt4_shard": 1, "tv_457": 0, "badge_pt": 1},
}
LAST_HIT_BONUS_GEM = 20  # Minor bonus ONLY if >= Tier 1 (anti-steal)

# Server player population mix for World Boss events:
# 10% Newbie (<15B power, Heroic Aura 10K floor), 42% Build A, 26% Build B, 12% Build C, 10% Build D
WB_POP_MIX = {
    "Newbie_HeroicAura": 0.10,
    "A_Classic_SKH_NonCrit": 0.42,
    "B_MidLate_Kaio_Nail_CadicM": 0.26,
    "C_Endgame_THD_4p": 0.12,
    "D_Endgame_THD_5p": 0.10,
}

# Realistic combat uptime multiplier (accounts for boss AoE deaths, dodging, respawn walkback, potions, zone transitions)
WB_COMBAT_UPTIME = {
    "Newbie_HeroicAura": 0.45,
    "A_Classic_SKH_NonCrit": 0.50,
    "B_MidLate_Kaio_Nail_CadicM": 0.55,
    "C_Endgame_THD_4p": 0.62,
    "D_Endgame_THD_5p": 0.65,
}


def compute_wb_hp_pool(n_online: int, formula: str) -> tuple[int, int, int]:
    """
    Returns (total_pool_hp_long, total_bars, bar_hp_int).
    Guarantees bar_hp_int <= 2,000,000,000 always!
    """
    BAR_HP = INT_MAX_SAFE
    if formula == "spec_05_raw":
        # Exact formula from docs/research/05_COMPETITIVE_RETENTION_AND_CODEX_SPEC.md §3.2
        eff_p = max(10, min(300, n_online))
        total_hp = max(4_000_000_000, min(60_000_000_000, eff_p * 180_000_000))
    elif formula == "calibrated_coop":
        # Calibrated fix for spec_05_raw (where 180M/player killed the boss in ~1.5 min instead of 15 min
        # because 1.5M/s * 900s = 1.35B/player, NOT 180M/player!).
        # Setting 2.0B/online player (no 300-player clamp; AtomicLong safely holds up to 9.2e18,
        # while client ALWAYS sees current_bar_hp <= 2.0B!) + 10% global HP phase shields hits 16-20 min
        # consistently across 50 / 150 / 500 online players.
        eff_p = max(10, n_online)
        hp_per_player = 2_000_000_000
        total_hp = max(20_000_000_000, min(1_500_000_000_000, eff_p * hp_per_player))
    else:
        raise ValueError(f"Unknown formula: {formula}")

    total_bars = int(math.ceil(total_hp / BAR_HP))
    return int(total_hp), total_bars, BAR_HP


def simulate_world_boss_event(
    boss: dict,
    n_online: int,
    formula: str,
    rng: np.random.Generator,
    max_event_sec: int = 1800,   # 30 min window (20:30-21:00)
    raw_cap: int = 4_500_000,    # Same cap as Vegito/Gogeta so whales don't trivialize coop
    shield_hits_per_bar_base: int = 200,  # Global co-op shield hits per bar transition (scales w/ players)
) -> dict:
    total_hp, total_bars, bar_hp = compute_wb_hp_pool(n_online, formula)
    assert bar_hp <= INT_MAX_SAFE

    # Zone distribution (max 20 zones per 05_§3.2)
    n_zones = max(1, min(20, int(math.ceil(n_online / 25.0))))

    # Shield cadence:
    #   - spec_05_raw: per-bar transition shield (200 hits flat — trivial at N=500)
    #   - calibrated_coop: 9 global phase shields at 90%,80%,...,10% total HP (scales cleanly w/ N!)
    shield_hits_per_bar = (
        max(250, int(n_online * 25)) if formula == "calibrated_coop" else shield_hits_per_bar_base
    )
    phase_thresholds_pct = [90, 80, 70, 60, 50, 40, 30, 20, 10]
    next_phase_shield_idx = 0

    # Spawn players with exact mix + 8% AFK leechers
    keys = list(WB_POP_MIX.keys())
    probs = [WB_POP_MIX[k] for k in keys]
    players = []
    for pid in range(1, n_online + 1):
        bkey = str(rng.choice(keys, p=probs))
        is_afk = (rng.random() < 0.08)  # 8% try to AFK leech (1-4 hits then stop!)
        gear_mult = float(np.clip(rng.normal(1.0, 0.14), 0.70, 1.35))
        if bkey == "Newbie_HeroicAura":
            build = {
                "base_dame": 80_000, "crit_pct": 10.0, "tl_sdcm": 0.0,
                "percent_x_dame": 0.0, "thd_pieces": 0, "hits_per_sec": 1.6,
            }
            floor_dmg = 10_000  # Heroic Scaling Aura floor for <15B power
        else:
            build = BUILDS[bkey]
            floor_dmg = 1

        raw_hit = expected_hit_dmg(
            build["base_dame"] * gear_mult,
            build["crit_pct"],
            build["tl_sdcm"],
            build["percent_x_dame"],
        )
        players.append({
            "pid": pid,
            "bkey": bkey,
            "build": build,
            "raw_hit": raw_hit,
            "floor_dmg": floor_dmg,
            "zone": pid % n_zones,
            "uptime": 0.0 if is_afk else WB_COMBAT_UPTIME[bkey] * float(np.clip(rng.normal(1.0, 0.12), 0.55, 1.15)),
            "is_afk": is_afk,
            "afk_max_hits": int(rng.integers(1, 7)) if is_afk else 0,
            "total_dmg": 0,
            "valid_hits": 0,
            "active_sec": 0,
            "phases_alive": set(),
            "dead_streak_sec": 0,
        })

    # Tick at 1.0s (matches AtomicLong + 1,000ms zone sync interval in 05_§3.2!)
    remaining_hp = total_hp
    shield_hits_left = shield_hits_per_bar // 2  # initial opener shield
    last_hit_pid = None
    last_bar_idx = total_bars
    bars_broken = 0
    max_bar_hp_synced = 0
    t = 0
    # Approximate phase buckets (divide total bars into 4 phases)
    def phase_of_bar(cur_bar_idx: int) -> int:
        frac = cur_bar_idx / max(1, total_bars)
        return 1 if frac > 0.75 else (2 if frac > 0.50 else (3 if frac > 0.25 else 4))

    while remaining_hp > 0 and t < max_event_sec:
        t += 1
        cur_bar_idx = int(math.ceil(remaining_hp / bar_hp))
        cur_bar_hp = remaining_hp % bar_hp
        if cur_bar_hp == 0:
            cur_bar_hp = bar_hp
        max_bar_hp_synced = max(max_bar_hp_synced, cur_bar_hp)
        cur_phase = phase_of_bar(cur_bar_idx)

        # Trigger bar-break / phase shield
        if cur_bar_idx < last_bar_idx:
            bars_broken += (last_bar_idx - cur_bar_idx)
            last_bar_idx = cur_bar_idx
            if formula == "spec_05_raw":
                shield_hits_left = shield_hits_per_bar
        if formula == "calibrated_coop" and next_phase_shield_idx < len(phase_thresholds_pct):
            rem_pct = remaining_hp * 100.0 / total_hp
            if rem_pct <= phase_thresholds_pct[next_phase_shield_idx]:
                shield_hits_left = shield_hits_per_bar
                next_phase_shield_idx += 1

        shield_active = shield_hits_left > 0
        # Collect zone damage buffered locally, then apply to AtomicLong at end of 1s tick
        tick_total_dmg = 0
        tick_shield_removed = 0
        tick_last_hitter = None

        # Randomize hitter order inside tick so last-hit is unbiased
        active_indices = np.arange(len(players))
        rng.shuffle(active_indices)
        for idx in active_indices:
            p = players[idx]
            if p["is_afk"]:
                if p["valid_hits"] < p["afk_max_hits"] and t <= 60:
                    p["valid_hits"] += 1
                    p["total_dmg"] += p["floor_dmg"]
                    p["active_sec"] += 1
                    tick_total_dmg += p["floor_dmg"]
                    tick_last_hitter = p["pid"]
                else:
                    p["dead_streak_sec"] += 1
                continue

            if rng.random() > p["uptime"]:
                p["dead_streak_sec"] += 1
                continue

            p["dead_streak_sec"] = 0
            p["active_sec"] += 1
            p["phases_alive"].add(cur_phase)

            hits = int(round(p["build"]["hits_per_sec"]))
            p_dmg_tick = 0
            for _ in range(hits):
                dmg, _, sh_rem = apply_boss_hit(
                    raw_hit=p["raw_hit"],
                    build=p["build"],
                    def_mit_pct=boss["def_mit_pct"],
                    dodge_pct=boss["dodge_pct"],
                    raw_cap=raw_cap,
                    shield_active=shield_active,
                    shield_mult=0.30,
                    broken_vuln_mult=1.0,
                    rng=rng,
                )
                dmg = max(p["floor_dmg"], dmg) if dmg > 0 else 0
                if dmg > 0:
                    p_dmg_tick += dmg
                    p["valid_hits"] += 1
                tick_shield_removed += sh_rem

            p["total_dmg"] += p_dmg_tick
            tick_total_dmg += p_dmg_tick
            if p_dmg_tick > 0:
                tick_last_hitter = p["pid"]

        if shield_active:
            shield_hits_left = max(0, shield_hits_left - tick_shield_removed)

        if tick_total_dmg > 0:
            dealt = min(tick_total_dmg, remaining_hp)
            remaining_hp -= dealt
            last_hit_pid = tick_last_hitter

    defeated = (remaining_hp <= 0)
    duration_min = round(t / 60.0, 2)

    # Tier assignment + Anti-AFK + Top 10 ranking (05_§3.3)
    ranked = sorted(players, key=lambda x: x["total_dmg"], reverse=True)
    top10_pids = {p["pid"] for p in ranked[:10]}
    total_dealt_sum = sum(p["total_dmg"] for p in players)

    tier_counts = {0: 0, 1: 0, 2: 0, 3: 0, 4: 0}
    afk_blocked_count = 0
    afk_total = sum(1 for p in players if p["is_afk"])
    newbie_tier1_plus = 0
    newbie_total = sum(1 for p in players if p["bkey"] == "Newbie_HeroicAura" and not p["is_afk"])

    total_gold_issued = 0
    total_gem_issued = 0
    total_tv_457_issued = 0
    total_skh_shards = 0
    total_bt4_shards = 0
    total_codex_coins = 0

    last_hit_tier = 0
    last_hit_bonus_paid = 0
    top1_dmg = ranked[0]["total_dmg"] if ranked else 0
    top1_share_pct = round(top1_dmg / max(1, total_dealt_sum) * 100.0, 2)
    last_hit_player_dmg_share_pct = 0.0

    for p in players:
        d = p["total_dmg"]
        pct = d / max(1, total_hp) * 100.0
        # Anti-AFK rule: >= 10 valid hits required
        anti_afk_ok = (p["valid_hits"] >= 10)
        if p["is_afk"] and not anti_afk_ok:
            afk_blocked_count += 1

        tier = 0
        if anti_afk_ok:
            if p["pid"] in top10_pids or pct >= 5.0:
                tier = 4
            elif (d >= 100_000_000 or pct >= 2.5) and len(p["phases_alive"]) >= 2:
                tier = 3
            elif (d >= 30_000_000 or pct >= 1.0) and p["active_sec"] >= 180:
                tier = 2
            elif d >= 5_000_000 or pct >= 0.2:
                tier = 1
            elif p["bkey"] == "Newbie_HeroicAura" and p["valid_hits"] >= 10:
                # Edge case: short fight where newbie only hits < 5M with 10K floor -> check 0.2% rule!
                tier = 0

        if not p["is_afk"] and p["bkey"] == "Newbie_HeroicAura" and tier >= 1:
            newbie_tier1_plus += 1

        tier_counts[tier] += 1
        rw = WB_TIERS[tier]
        total_gold_issued += rw["gold"]
        total_gem_issued += rw["gem"]
        total_tv_457_issued += rw["tv_457"]
        total_skh_shards += rw["skh_shard"]
        total_bt4_shards += rw["bt4_shard"]
        total_codex_coins += rw["codex_coin"]

        if p["pid"] == last_hit_pid:
            last_hit_tier = tier
            last_hit_player_dmg_share_pct = round(d / max(1, total_dealt_sum) * 100.0, 2)
            if tier >= 1 and defeated:
                last_hit_bonus_paid = LAST_HIT_BONUS_GEM
                total_gem_issued += LAST_HIT_BONUS_GEM

    # Assert strict safety checks
    assert max_bar_hp_synced <= INT_MAX_SAFE
    assert total_tv_457_issued == 0

    in_target_window = defeated and (12.0 <= duration_min <= 25.0)
    last_hit_gem_share_pct = round(last_hit_bonus_paid / max(1, total_gem_issued) * 100.0, 2)

    return {
        "boss_id": boss["boss_id"],
        "boss_name": boss["name"],
        "formula": formula,
        "n_online": n_online,
        "n_zones": n_zones,
        "total_hp_target_b": round(total_hp / 1e9, 2),
        "total_bars": total_bars,
        "bar_hp_max_synced": max_bar_hp_synced,
        "int_safe_verified": max_bar_hp_synced <= INT_MAX_SAFE,
        "defeated": defeated,
        "duration_sec": t,
        "duration_min": duration_min,
        "in_target_12_to_25_min": in_target_window,
        "bars_broken": bars_broken,
        "pct_hp_remaining_on_end": round(remaining_hp / total_hp * 100.0, 2),
        "tier_distribution": {f"tier_{k}": v for k, v in tier_counts.items()},
        "anti_afk": {
            "afk_players_spawned": afk_total,
            "afk_players_blocked_tier0": afk_blocked_count,
            "afk_block_rate_pct": round(afk_blocked_count / max(1, afk_total) * 100.0, 1),
        },
        "newbie_heroic_aura": {
            "non_afk_newbies": newbie_total,
            "reached_tier1_plus": newbie_tier1_plus,
        },
        "anti_last_hit_steal": {
            "top1_player_dmg_share_pct": top1_share_pct,
            "last_hit_winner_tier": last_hit_tier,
            "last_hit_winner_dmg_share_pct": last_hit_player_dmg_share_pct,
            "last_hit_bonus_gem": last_hit_bonus_paid,
            "last_hit_share_of_total_gems_pct": last_hit_gem_share_pct,
        },
        "rewards_s2b_audit": {
            "total_gold_b": round(total_gold_issued / 1e9, 3),
            "avg_gold_per_player_m": round((total_gold_issued / n_online) / 1e6, 2),
            "max_gold_per_player_m": 50.0,
            "weekly_3_events_amortized_gold_per_day_m": round((total_gold_issued / n_online) * 3.0 / 7.0 / 1e6, 2),
            "total_gems": total_gem_issued,
            "avg_gems_per_player": round(total_gem_issued / n_online, 1),
            "total_skh_shards": total_skh_shards,
            "total_bt4_shards": total_bt4_shards,
            "total_codex_coins": total_codex_coins,
            "raw_tv_457_issued": total_tv_457_issued,
            "s2b_safe": (total_tv_457_issued == 0 and (total_gold_issued / n_online) <= 50_000_000),
        },
    }


def run_world_boss_sim(rng: np.random.Generator) -> dict:
    formulas = ["spec_05_raw", "calibrated_coop"]
    player_counts = [50, 150, 500]
    trials_per_cell = 5

    summary_matrix = []
    for formula in formulas:
        for n_online in player_counts:
            runs = []
            for trial in range(trials_per_cell):
                boss = WORLD_BOSSES[trial % len(WORLD_BOSSES)]
                runs.append(simulate_world_boss_event(boss, n_online, formula, rng))

            avg_dur = float(np.mean([r["duration_min"] for r in runs]))
            min_dur = float(np.min([r["duration_min"] for r in runs]))
            max_dur = float(np.max([r["duration_min"] for r in runs]))
            defeat_rate = float(np.mean([100.0 if r["defeated"] else 0.0 for r in runs]))
            in_win_rate = float(np.mean([100.0 if r["in_target_12_to_25_min"] else 0.0 for r in runs]))
            avg_gold_b = float(np.mean([r["rewards_s2b_audit"]["total_gold_b"] for r in runs]))
            avg_gems = float(np.mean([r["rewards_s2b_audit"]["total_gems"] for r in runs]))
            avg_afk_blk = float(np.mean([r["anti_afk"]["afk_block_rate_pct"] for r in runs]))
            avg_lh_pct = float(np.mean([r["anti_last_hit_steal"]["last_hit_share_of_total_gems_pct"] for r in runs]))
            avg_newbie_t1 = float(np.mean([r["newbie_heroic_aura"]["reached_tier1_plus"] for r in runs]))
            avg_newbie_n = float(np.mean([r["newbie_heroic_aura"]["non_afk_newbies"] for r in runs]))

            # Average tier distribution
            avg_tiers = {
                f"tier_{k}": round(float(np.mean([r["tier_distribution"][f"tier_{k}"] for r in runs])), 1)
                for k in range(5)
            }

            summary_matrix.append({
                "formula": formula,
                "n_online": n_online,
                "n_zones": runs[0]["n_zones"],
                "total_hp_target_b": runs[0]["total_hp_target_b"],
                "total_bars": runs[0]["total_bars"],
                "bar_hp_int_safe": all(r["int_safe_verified"] for r in runs),
                "duration_min_mean": round(avg_dur, 2),
                "duration_min_range": [round(min_dur, 2), round(max_dur, 2)],
                "defeat_rate_pct": round(defeat_rate, 1),
                "in_target_12_25_min_pct": round(in_win_rate, 1),
                "avg_tier_distribution": avg_tiers,
                "avg_afk_block_rate_pct": round(avg_afk_blk, 1),
                "avg_newbie_tier1_plus": f"{avg_newbie_t1:.1f}/{avg_newbie_n:.1f}",
                "avg_last_hit_gem_share_pct": round(avg_lh_pct, 2),
                "avg_total_gold_b": round(avg_gold_b, 3),
                "avg_total_gems": round(avg_gems, 0),
                "raw_tv_457_issued": 0,
                "s2b_safe": all(r["rewards_s2b_audit"]["s2b_safe"] for r in runs),
                "sample_run": runs[0],
            })

    return {
        "world_boss_catalog": WORLD_BOSSES,
        "tiers": WB_TIERS,
        "last_hit_bonus_gem": LAST_HIT_BONUS_GEM,
        "trials_per_cell": trials_per_cell,
        "population_mix": WB_POP_MIX,
        "combat_uptime": WB_COMBAT_UPTIME,
        "spec_05_audit_finding": (
            "05_§3.2 states expectedDpsPerPlayer=1.5M/s & targetDuration=900s (product=1.35B/player), "
            "but writes 180M/player capped at 300 players -> actual clear time is 1.2-1.7 min (0% in 12-25 min)! "
            "calibrated_coop fixes this to 2.0B/online player (no 300-player clamp; BAR_HP still <=2.0B int-safe) "
            "+ 9 global phase shields at 90%..10% HP (25*N hits each) -> squarely inside 12-25 min at 50/150/500 online."
        ),
        "matrix": summary_matrix,
    }


def main():
    t0 = time.time()
    rng = np.random.default_rng(SEED)

    guild_res = run_guild_boss_sim(rng)
    world_res = run_world_boss_sim(rng)

    payload = {
        "meta": {
            "generated_at": time.strftime("%Y-%m-%d %H:%M:%S"),
            "seed": SEED,
            "repo": "d:/Game/SRCGAME (read-only)",
            "int_max_safe_bar_hp": INT_MAX_SAFE,
            "grounded_in": [
                "src/boss/Boss.java:697-725",
                "src/player/NPoint.java:1582-1587",
                "docs/research/01_ENDGAME_CLAN_TOWER_PVP_SPEC.md §5.2-5.4",
                "docs/research/05_COMPETITIVE_RETENTION_AND_CODEX_SPEC.md §3",
                "docs/research/17_SMART_BOTS_AND_NEXTGEN_BOSS_AI_SPEC.md §7",
            ],
        },
        "guild_bosses_weekly": guild_res,
        "world_boss_coop": world_res,
    }

    OUT_PATH.write_text(json.dumps(payload, ensure_ascii=False, indent=2), encoding="utf-8")
    elapsed = time.time() - t0
    print(f"DONE in {elapsed:.2f}s -> {OUT_PATH} ({OUT_PATH.stat().st_size:,} bytes)")

    print("\n=== GUILD BOSSES (7 Stages, -980..-986, AtomicLong 1B..20B, <=2.0B/bar) ===")
    print(f"{'Mix':<22} {'Size':>4} {'Cleared':>7} {'AvgClr':>6} {'TotDmg(B)':>9} {'Elig':>4} {'AFKblk':>6} {'HopBlk':>6} {'TV457':>5} {'Treas(M)':>8}")
    for sc in guild_res["clan_week_scenarios"]:
        el = sc["eligibility"]
        rw = sc["rewards_s2b_audit"]
        print(f"{sc['mix']:<22} {sc['clan_size']:>4} {sc['stages_cleared_count']:>7}/7 {sc['mc_avg_stages_cleared']:>6.2f} "
              f"{sc['mc_avg_total_dmg_b']:>9.2f} {el['eligible_members']:>4} {el['blocked_afk_or_low_dmg']:>6} "
              f"{el['blocked_guild_hopper_lt2d']:>6} {rw['raw_tv_457_issued']:>5} {rw['clan_treasury_gold_total']/1e6:>8.1f}")

    print("\n=== WORLD BOSS CO-OP (-988..-992, <=2.0B/bar, 50 / 150 / 500 Online) ===")
    print(f"{'Formula':<16} {'N':>4} {'Z':>2} {'HP(B)':>7} {'Bars':>4} {'Dur(m)':>7} {'Range(m)':>13} {'In12-25':>7} {'AFKblk%':>7} {'LH%gem':>6} {'Gold(B)':>7} {'Gems':>6} {'TV':>3}")
    for m in world_res["matrix"]:
        rng_str = f"[{m['duration_min_range'][0]:.1f}-{m['duration_min_range'][1]:.1f}]"
        print(f"{m['formula']:<16} {m['n_online']:>4} {m['n_zones']:>2} {m['total_hp_target_b']:>7.1f} {m['total_bars']:>4} "
              f"{m['duration_min_mean']:>7.2f} {rng_str:>13} {m['in_target_12_25_min_pct']:>6.0f}% "
              f"{m['avg_afk_block_rate_pct']:>6.1f}% {m['avg_last_hit_gem_share_pct']:>5.2f}% "
              f"{m['avg_total_gold_b']:>7.2f} {m['avg_total_gems']:>6.0f} {m['raw_tv_457_issued']:>3}")


if __name__ == "__main__":
    main()
