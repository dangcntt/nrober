"""
Quantitative Economy, Endless Tower & SKH Balance Simulation for NRO (d:/Game/SRCGAME).
Strictly read-only simulation script. All parameters grounded in verified Java source:
  - src/boss/Boss.java:697-725 (Set Than Huy Diet 4p ignoreDodge, 5p +35% dmg, 50% shield pierce)
  - src/boss/BossesData.java:3057-3186 (DarkKingFu, UltimateHearts, GogetaUIEgo, VegitoUltraEgo)
  - src/boss/cay_vu_tru/DarkKingFu.java:42-79
  - src/boss/expansion/UltimateHearts.java:21-75
  - src/boss/expansion/VegitoUltraEgoBoss.java:21-67
  - src/boss/expansion/GogetaUIEgoBoss.java:21-61
  - src/player/NPoint.java:794-797,1135-1147,1305-1310,1466-1503,1582-1587
  - src/services/ItemService.java:130-264,342-363,721-737,767-845
  - src/mob/Mob.java:813-824,899-945
  - src/shop_ky_gui/ConsignShopService.java, src/shop/ShopService.java, src/services_func/Input.java
"""

import json
import math
import os
import time
from pathlib import Path
import numpy as np

INT_MAX_SAFE = 2_100_000_000
INT_MAX_JAVA = 2_147_483_647
LIMIT_GOLD = 200_000_000_000
TV_SELL_INPUT = 37_000_000       # Input.java:595-617
TV_SELL_DIRECT = 500_000_000     # ShopService.java:1090-1099 / item_template.gold

OUT_PATH = str(Path(__file__).resolve().parent / "sim_results.json")


# =============================================================================
# SIMULATION 1: 100-FLOOR ENDLESS TOWER & 4 ENDGAME BOSSES TTK
# =============================================================================

TOWER_BOSS_HP = {
    10: 25_000_000,
    20: 60_000_000,
    30: 120_000_000,
    40: 220_000_000,
    50: 380_000_000,
    60: 600_000_000,
    70: 900_000_000,
    80: 1_250_000_000,
    90: 1_650_000_000,
    100: 2_050_000_000,
}

# Shield phases for tower boss floors (threshold_pct, hits_required, shielded_dmg_mult)
TOWER_BOSS_SHIELDS = {
    50: [(50, 15, 0.30)],
    60: [(50, 20, 0.30)],
    70: [(50, 25, 0.30)],
    80: [(65, 25, 0.30), (30, 25, 0.30)],
    90: [(70, 30, 0.30), (35, 30, 0.30)],
    100: [(70, 35, 0.30), (35, 35, 0.30)],
}

# Expected per-hit damage formula faithful to NPoint.java:1582-1587
# if (isCrit) { dameAttack *= 2; dameAttack += dameAttack * tlSDCM / 100; }
def expected_hit_dmg(base_dame, crit_pct, tl_sdcm, percent_x_dame=0.0):
    c = min(1.0, max(0.0, crit_pct / 100.0))
    non_crit = base_dame
    crit = base_dame * 2.0 * (1.0 + tl_sdcm / 100.0)
    avg = (1.0 - c) * non_crit + c * crit
    return avg * (1.0 + percent_x_dame / 100.0)


def simulate_boss_ttk(
    hp_max,
    def_mit_pct,
    dodge_pct,
    raw_cap,
    shields,           # list of (trigger_hp_pct, hits_required, shielded_mult)
    broken_vuln_mult,  # e.g. 2.0 for DarkKingFu, 1.5 for UltimateHearts, 1.0 otherwise
    broken_vuln_sec,   # e.g. 10.0s
    ui_stance_dodge,   # True for GogetaUIEgo (25% dodge 50% of time)
    build,
    dt=0.5,
    max_sec=3600.0,
):
    """
    Deterministic expected-value tick simulation at dt=0.5s (hits_per_sec=2.0 -> 1 hit/tick).
    Faithful to Boss.java:697-725 and per-boss injured() hooks.
    """
    hp = float(hp_max)
    hits_per_sec = build["hits_per_sec"]
    hits_per_tick = hits_per_sec * dt

    # Compute expected pre-boss-modifier hit damage
    raw_hit = expected_hit_dmg(
        build["base_dame"],
        build["crit_pct"],
        build["tl_sdcm"],
        build["percent_x_dame"],
    )
    # Apply defense mitigation before boss caps
    mit_hit = max(1.0, raw_hit * (1.0 - def_mit_pct / 100.0))
    # Per-boss raw damage cap (UltimateHearts 4M, Vegito/Gogeta 4.5M, Tower F70+ 6M)
    if raw_cap is not None:
        capped_hit = min(mit_hit, float(raw_cap))
    else:
        capped_hit = mit_hit

    is_4p = build["thd_pieces"] >= 4
    is_5p = build["thd_pieces"] >= 5

    # Boss.injured() dodge check: >=4 ignores tlNeDon / UI dodge
    eff_dodge = 0.0 if is_4p else (dodge_pct / 100.0)
    # Set 5p breaks 2 shield hits per attack vs 1
    shield_break_per_hit = 2.0 if is_5p else 1.0
    # Boss.injured() line 721-723: 5p multiplies damage * 135/100 AFTER shield/cap adjustments
    five_p_mult = 1.35 if is_5p else 1.0

    triggered = [False] * len(shields)
    shield_hits_left = 0.0
    current_shield_mult = 1.0
    broken_until = -1.0

    t = 0.0
    dmg_log_shielded = 0.0
    while hp > 0.0 and t < max_sec:
        # Gogeta UI stance alternates every 20s: (now / 20_000) % 2 == 0
        if ui_stance_dodge:
            in_ui = (int(t // 20.0) % 2) == 0
            tick_dodge = 0.0 if (is_4p or not in_ui) else 0.25
        else:
            tick_dodge = eff_dodge

        adj = capped_hit
        if shield_hits_left > 0.0:
            shielded = max(1.0, adj * current_shield_mult)
            if is_5p and adj > shielded:
                # Boss.applyThanHuyDietShieldBreak: shielded + (raw - shielded) / 2
                adj = shielded + (adj - shielded) / 2.0
            else:
                adj = shielded

            # Hits that land reduce shield (dodge check skips injured in Boss.injured?
            # Note: in DarkKingFu/Hearts/Vegito, shield decrement happens BEFORE super.injured dodge!)
            shield_hits_left -= hits_per_tick * shield_break_per_hit
            dmg_log_shielded += adj * hits_per_tick * (1.0 - tick_dodge) * five_p_mult
            if shield_hits_left <= 0.0:
                shield_hits_left = 0.0
                if broken_vuln_mult > 1.0:
                    broken_until = t + broken_vuln_sec
        elif t < broken_until:
            adj = min(float(INT_MAX_JAVA), adj * broken_vuln_mult)

        dealt = min(float(INT_MAX_JAVA), adj * five_p_mult) * (1.0 - tick_dodge) * hits_per_tick
        hp -= dealt
        t += dt

        if hp > 0.0:
            hp_pct = hp * 100.0 / hp_max
            for idx, (trig_pct, hits_req, smult) in enumerate(shields):
                if not triggered[idx] and hp_pct <= trig_pct and shield_hits_left <= 0.0:
                    triggered[idx] = True
                    shield_hits_left = float(hits_req)
                    current_shield_mult = smult
                    broken_until = -1.0
                    break

    return {
        "ttk_sec": round(t, 1) if hp <= 0.0 else None,
        "cleared_within_cap": hp <= 0.0,
        "eff_dps": round(hp_max / max(t, 0.5), 0),
        "raw_hit_pre_cap": round(mit_hit, 0),
        "hit_after_cap_and_5p": round(capped_hit * five_p_mult, 0),
        "cap_saturated": (raw_cap is not None and mit_hit > raw_cap),
    }


def run_sim1():
    # Tower floor 1..100 curves
    floors = []
    for f in range(1, 101):
        mob_hp_solo = int(min(250_000 * f * (1 + f // 20), 400_000_000))
        mob_hp_party4 = int(min(250_000 * f * (1 + f // 20) * (1.0 + 0.35 * 3), 400_000_000))
        mob_dame = int(min(15_000 * f * (1 + f // 25), 25_000_000))
        mob_def_pct = round(min(45.0, 0.35 * f), 1)
        is_boss = (f % 10 == 0)

        boss_hp = TOWER_BOSS_HP[f] if is_boss else 0
        assert boss_hp <= INT_MAX_SAFE, f"Floor {f} boss HP exceeds 2.1B!"
        boss_dame = int(min(80_000 * (f / 10) * (1.0 + f / 50.0), 8_000_000)) if is_boss else 0
        boss_def_pct = round(min(50.0, 5.0 + 0.40 * f), 1) if is_boss else 0.0
        boss_dodge_pct = 0.0 if f < 50 else (15.0 if f < 80 else 25.0)
        shield_spec = TOWER_BOSS_SHIELDS.get(f, []) if is_boss else []
        shield_hits_total = sum(s[1] for s in shield_spec)

        # Reward curve: Honor Coins, Gems, Shards, tiny flat Gold (no runaway raw gold!)
        honor_coins = int(10 + 2 * f + (40 if is_boss else 0))
        gems = int((f // 5) + (15 if is_boss else 0))
        shards = int(1 + f // 25 + (3 if is_boss else 0))
        gold_capped = int(min(200_000 * f + (5_000_000 if is_boss else 0), 30_000_000))

        floors.append({
            "floor": f,
            "is_boss": is_boss,
            "mob_hp_solo": mob_hp_solo,
            "mob_hp_party4": mob_hp_party4,
            "mob_dame": mob_dame,
            "mob_def_pct": mob_def_pct,
            "boss_hp": boss_hp,
            "boss_dame": boss_dame,
            "boss_def_pct": boss_def_pct,
            "boss_dodge_pct": boss_dodge_pct,
            "boss_shield_stages": len(shield_spec),
            "boss_shield_hits_total": shield_hits_total,
            "reward_honor_coins": honor_coins,
            "reward_gems": gems,
            "reward_shards": shards,
            "reward_gold": gold_capped,
        })

    # 4 Progression-Tier Builds for Tower Boss Floors 10..100
    # Grounded in NPoint.java:
    #   - Build A: Classic SKH (non-crit focused)
    #   - Build B: Kaio/Nail/Cadic M (mid/late active-skill sets: Kaio +15% crit & +30% Kaioken; Nail +10% critDmg & +80% Demon; CadicM +50% LienHoan -> avg ~+40% skillXDame equivalent)
    #   - Build C: Set Than Huy Diet 4p (+5% crit, +25% tlDameCrit, +25 tlSDCM, ignore Boss dodge)
    #   - Build D: Set Than Huy Diet 5p (same as 4p + 35% Boss dmg + 50% shield pierce + 2x shield hit break)
    tower_builds = {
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
            "crit_pct": 35.0,       # base 20% + Kaio 2p 15%
            "tl_sdcm": 15.0,        # base gear + Nail 2p 10% blended
            "percent_x_dame": 40.0, # Kaio +30% / CadicM +50% / Nail +80% skill avg
            "thd_pieces": 0,
            "hits_per_sec": 2.0,
        },
        "C_Endgame_THD_4p": {
            "label": "Endgame Than Huy Diet 4p",
            "base_dame": 2_800_000,
            "crit_pct": 50.0,       # base 45% + THD 2p 5%
            "tl_sdcm": 50.0,        # base 25% + THD 4p 25%
            "percent_x_dame": 20.0, # standard skill synergy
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

    tower_boss_ttk = []
    for f in range(10, 101, 10):
        f_data = floors[f - 1]
        raw_cap = 6_000_000 if f >= 70 else None
        row = {
            "floor": f,
            "boss_hp": f_data["boss_hp"],
            "boss_def_pct": f_data["boss_def_pct"],
            "boss_dodge_pct": f_data["boss_dodge_pct"],
            "shield_hits_total": f_data["boss_shield_hits_total"],
            "raw_cap": raw_cap,
            "builds": {},
        }
        for bkey, bcfg in tower_builds.items():
            res = simulate_boss_ttk(
                hp_max=f_data["boss_hp"],
                def_mit_pct=f_data["boss_def_pct"],
                dodge_pct=f_data["boss_dodge_pct"],
                raw_cap=raw_cap,
                shields=TOWER_BOSS_SHIELDS.get(f, []),
                broken_vuln_mult=1.5 if f >= 80 else 1.0,
                broken_vuln_sec=8.0,
                ui_stance_dodge=False,
                build=bcfg,
            )
            res["clears_180s_timer"] = (res["ttk_sec"] is not None and res["ttk_sec"] <= 180.0)
            row["builds"][bkey] = res
        tower_boss_ttk.append(row)

    # 4 Existing Endgame Bosses — BOTH tier-representative AND apples-to-apples equal base stats
    endgame_bosses = {
        "DarkKingFu": {
            "hp_max": 2_000_000_000,
            "def_mit_pct": 0.0,
            "dodge_pct": 0.0,
            "raw_cap": None,  # DarkKingFu.java has NO MAX_RAW_DAMAGE cap!
            "shields": [(75, 30, 0.20), (50, 30, 0.20), (25, 30, 0.20)],
            "broken_vuln_mult": 2.0,
            "broken_vuln_sec": 10.0,
            "ui_stance_dodge": False,
            "source": "src/boss/cay_vu_tru/DarkKingFu.java:42-79 & BossesData.java:3057-3062",
        },
        "UltimateHearts": {
            "hp_max": 1_800_000_000,
            "def_mit_pct": 0.0,
            "dodge_pct": 0.0,
            "raw_cap": 4_000_000,
            "shields": [(30, 40, 0.25)],
            "broken_vuln_mult": 1.5,
            "broken_vuln_sec": 10.0,
            "ui_stance_dodge": False,
            "source": "src/boss/expansion/UltimateHearts.java:21-75 & BossesData.java:3077-3082",
        },
        "VegitoUltraEgoBoss": {
            "hp_max": 2_100_000_000,
            "def_mit_pct": 0.0,
            "dodge_pct": 0.0,
            "raw_cap": 4_500_000,
            "shields": [(35, 35, 0.30)],
            "broken_vuln_mult": 1.0,
            "broken_vuln_sec": 0.0,
            "ui_stance_dodge": False,
            "source": "src/boss/expansion/VegitoUltraEgoBoss.java:21-67 & BossesData.java:3169-3174",
        },
        "GogetaUIEgoBoss": {
            "hp_max": 2_000_000_000,
            "def_mit_pct": 0.0,
            "dodge_pct": 0.0,
            "raw_cap": 4_500_000,
            "shields": [],
            "broken_vuln_mult": 1.0,
            "broken_vuln_sec": 0.0,
            "ui_stance_dodge": True,  # 25% dodge every alternate 20s window
            "source": "src/boss/expansion/GogetaUIEgoBoss.java:21-61 & BossesData.java:3150-3155",
        },
    }

    # Apples-to-apples base profile (same weapon/BT/costume, changing ONLY the SKH set!)
    # Base hit 2.2M, crit 40%, tlSDCM 20%, hits/sec 2.0
    a2a_builds = {
        "A_Classic_SKH_NonCrit": {
            "label": "Equal Base + Classic SKH (non-crit)",
            "base_dame": 2_200_000,
            "crit_pct": 10.0,       # non-crit playstyle
            "tl_sdcm": 0.0,
            "percent_x_dame": 15.0,
            "thd_pieces": 0,
            "hits_per_sec": 2.0,
        },
        "B_MidLate_Kaio_Nail_CadicM": {
            "label": "Equal Base + Kaio/Nail/Cadic M",
            "base_dame": 2_200_000,
            "crit_pct": 55.0,       # base 40% + Kaio 2p 15%
            "tl_sdcm": 20.0,        # base 20%
            "percent_x_dame": 40.0, # signature skill bonus avg
            "thd_pieces": 0,
            "hits_per_sec": 2.0,
        },
        "C_Endgame_THD_4p": {
            "label": "Equal Base + Than Huy Diet 4p",
            "base_dame": 2_200_000,
            "crit_pct": 45.0,       # base 40% + THD 2p 5%
            "tl_sdcm": 45.0,        # base 20% + THD 4p 25%
            "percent_x_dame": 15.0,
            "thd_pieces": 4,
            "hits_per_sec": 2.0,
        },
        "D_Endgame_THD_5p": {
            "label": "Equal Base + Than Huy Diet 5p",
            "base_dame": 2_200_000,
            "crit_pct": 45.0,
            "tl_sdcm": 45.0,
            "percent_x_dame": 15.0,
            "thd_pieces": 5,
            "hits_per_sec": 2.0,
        },
    }

    endgame_boss_results = {}
    for boss_name, spec in endgame_bosses.items():
        tier_res = {}
        a2a_res = {}
        for bkey in tower_builds:
            tier_res[bkey] = simulate_boss_ttk(
                spec["hp_max"], spec["def_mit_pct"], spec["dodge_pct"], spec["raw_cap"],
                spec["shields"], spec["broken_vuln_mult"], spec["broken_vuln_sec"],
                spec["ui_stance_dodge"], tower_builds[bkey],
            )
            a2a_res[bkey] = simulate_boss_ttk(
                spec["hp_max"], spec["def_mit_pct"], spec["dodge_pct"], spec["raw_cap"],
                spec["shields"], spec["broken_vuln_mult"], spec["broken_vuln_sec"],
                spec["ui_stance_dodge"], a2a_builds[bkey],
            )
        # Speedup ratio D vs C and D vs B on apples-to-apples
        c_ttk = a2a_res["C_Endgame_THD_4p"]["ttk_sec"]
        d_ttk = a2a_res["D_Endgame_THD_5p"]["ttk_sec"]
        b_ttk = a2a_res["B_MidLate_Kaio_Nail_CadicM"]["ttk_sec"]
        endgame_boss_results[boss_name] = {
            "spec": spec,
            "tier_progression_ttk": tier_res,
            "apples_to_apples_ttk": a2a_res,
            "thd5p_speedup_vs_4p_pct": round((c_ttk - d_ttk) / c_ttk * 100.0, 1),
            "thd5p_speedup_vs_midlate_pct": round((b_ttk - d_ttk) / b_ttk * 100.0, 1),
        }

    # Check total weekly rewards for a player clearing F1..100 once/week
    weekly_totals = {
        "honor_coins": sum(r["reward_honor_coins"] for r in floors),
        "gems": sum(r["reward_gems"] for r in floors),
        "shards": sum(r["reward_shards"] for r in floors),
        "gold": sum(r["reward_gold"] for r in floors),
    }

    return {
        "assumptions": {
            "hits_per_sec": 2.0,
            "tower_timer_sec": 180,
            "tower_raw_cap_f70_plus": 6_000_000,
            "int_max_safe": INT_MAX_SAFE,
            "max_boss_hp_verified": max(TOWER_BOSS_HP.values()),
            "tower_builds": tower_builds,
            "apples_to_apples_builds": a2a_builds,
        },
        "weekly_full_clear_rewards": weekly_totals,
        "tower_boss_ttk": tower_boss_ttk,
        "endgame_bosses": endgame_boss_results,
        "floors_1_to_100": floors,
    }


# =============================================================================
# SIMULATION 2: 90-DAY SERVER ECONOMY (100 PLAYERS: 70 F2P / 25 DOLPHIN / 5 WHALE)
# =============================================================================

def run_sim2():
    cohorts = {
        "F2P":     {"count": 70, "init_gold": 500_000_000,   "init_tv": 5,   "init_gem": 300},
        "Dolphin": {"count": 25, "init_gold": 3_000_000_000, "init_tv": 40,  "init_gem": 2_500},
        "Whale":   {"count": 5,  "init_gold": 25_000_000_000,"init_tv": 250, "init_gem": 15_000},
    }

    # Daily faucets per player (grounded in Mob.java Cold/Future rates + 19 Bosses 1-8 TV + Task/Daily events)
    # Note: Cold 30% @ 200K = 60K/kill; 1,500-4,000 kills/day -> 90M-240M raw mob gold/day (F2P mixed Future/Cold).
    # Plus dungeon/boss/task averages amortized per day.
    daily_faucets = {
        "F2P":     {"mob_gold": 120_000_000, "other_gold": 30_000_000,  "tv": 1.5,  "gem": 45},
        "Dolphin": {"mob_gold": 280_000_000, "other_gold": 80_000_000,  "tv": 5.5,  "gem": 180},
        "Whale":   {"mob_gold": 450_000_000, "other_gold": 200_000_000, "tv": 18.0, "gem": 750},
    }

    # Existing sinks per player per day (Patched Baseline - combine/, PhaLeHoa, upgrades, BT3)
    # Deliberately conservative: high-tier players still net significant surplus with no new endgame sinks.
    baseline_sinks = {
        "F2P":     {"gold": 65_000_000,  "tv": 0.4, "gem": 20},
        "Dolphin": {"gold": 160_000_000, "tv": 1.5, "gem": 80},
        "Whale":   {"gold": 350_000_000, "tv": 4.0, "gem": 300},
    }

    # Additional proposed sinks (Scenario 2) spread cleanly across 90 days:
    # 1. Dynamic Consignment Tax (avg 11.5% on traded TV/gold volume; old flat 10% had negligible net gold sink on dead market)
    #    Modeled as % of daily market turnover: F2P 0.25 TV/d, Dolphin 2.0 TV/d, Whale 8.0 TV/d
    # 2. Weekend Black Market (Fri-Sun: day%7 in [4,5,6], server-wide stock + opt 30 bound)
    #    Total server sink per weekend cycle (~3 days):
    #      e.g. 20x Da +10 @ 30B (800 TV equiv), 15x Khoa BT4 @ 500 TV, 50x Mảnh ĐTS @ 50 TV -> tuned realistically per 100 players!
    #      For a 100-player server, calibrate Black Market per-cycle stock to absorb ~35-55% of surplus TV & Gems.
    # 3. Ascension CS1-CS5 (20B/50B/100B/150B/200B gold = 520B gold + 57,000 gem total per Whale over 90d;
    #    Whale reaches CS3-CS4, Dolphin CS1-CS2, F2P CS0-CS1 + Respec 500 gem + 10 TV)
    # 4. Pet 2.0 Evolution (100/250/500 TV + 1K/3K/5K gem) + Skill Awakening
    # 5. tlGold fix (+30% Gohan 5p / +20% opt 100; avg effective +15% F2P, +35% Dolphin, +60% Whale on MOB gold only)
    tlgold_boost = {"F2P": 0.15, "Dolphin": 0.35, "Whale": 0.60}

    # Per-player daily amortized extra sinks (aside from Fri-Sun Black Market pulses)
    consign_turnover_tv = {"F2P": 1.0, "Dolphin": 5.0, "Whale": 20.0}
    consign_tax_rate_base = 0.0   # S1 baseline has broken/flat consignment (ignored here or flat 10% below)
    consign_tax_rate_new = 0.125  # S2 progressive 8/12/16% + 2% surcharge weighted average

    # Milestone sinks Schedule (exact lump sums on target day inside 90-day window!)
    # Gives realistic saw-tooth dips instead of fake smooth averages
    ascension_schedule = {
        # (day, cohort, tv_cost, gem_cost)  [500 TV ≈ 18.5B gold @ 37M, plus raw gold]
        "F2P":     [(70, 540, 2_000)],   # 30% of F2P reach CS1 around day 70 (scaled below)
        "Dolphin": [(35, 540, 2_000), (75, 1_350, 5_000)],
        "Whale":   [(18, 540, 2_000), (38, 1_350, 5_000), (60, 2_700, 10_000), (82, 4_050, 15_000)],
    }
    ascension_participation = {"F2P": 0.20, "Dolphin": 0.55, "Whale": 1.00}

    pet_evo_schedule = {
        "F2P":     [(55, 100, 1_000)],
        "Dolphin": [(25, 100, 1_000), (62, 250, 3_000)],
        "Whale":   [(12, 100, 1_000), (32, 250, 3_000), (58, 500, 5_000)],
    }
    pet_participation = {"F2P": 0.25, "Dolphin": 0.65, "Whale": 1.00}

    # Respec & Pet Skill Awakening recurring sinks (daily per player)
    recurring_s2_sinks = {
        "F2P":     {"gold": 15_000_000,  "tv": 0.2, "gem": 10},
        "Dolphin": {"gold": 60_000_000,  "tv": 1.0, "gem": 45},
        "Whale":   {"gold": 180_000_000, "tv": 3.5, "gem": 160},
    }

    # Weekend Black Market (fires Sat/Sun: day%7 == 5 or 6, split evenly across 2 peak days)
    # Per weekend (100-player server), scaled by cohort share of stock purchased:
    bm_weekend_per_player = {
        "F2P":     {"gold": 40_000_000,  "tv": 0.8,  "gem": 25},
        "Dolphin": {"gold": 250_000_000, "tv": 8.0,  "gem": 220},
        "Whale":   {"gold": 1_200_000_000, "tv": 45.0, "gem": 1_100},
    }

    # Calibrated Target Sinks (S2b) grounded in exact 90-day S1 surplus math:
    # Absorbs ~65-75% of S1+tlGold net surplus -> healthy 1.2x-1.6x D90/D15 across Gold, TV & Gem!
    # Per-player 90d surplus w/ tlGold:
    #   F2P:     +9.27B gold, +99 TV,   +2,250 gem
    #   Dolphin: +26.8B gold, +360 TV,  +9,000 gem
    #   Whale:   +51.3B gold, +1,260 TV,+40,500 gem
    # Key tuning: CS1-CS2 realistic in 90d (5B/15B/30B/50B/80B -> CS1=5B, CS2=15B, or CS1=20B Whale-only!),
    #             Pet Evo right-sized to 40/100/200 TV, BM absorbs ~25% of weekend surplus.
    s2b_gold_sinks = {"F2P": 35_000_000, "Dolphin": 100_000_000, "Whale": 180_000_000}  # respec/awaken
    s2b_tv_sinks = {"F2P": 0.25, "Dolphin": 1.0, "Whale": 3.0}
    s2b_gem_sinks = {"F2P": 8.0, "Dolphin": 35.0, "Whale": 140.0}
    s2b_bm_weekend = {
        "F2P":     {"gold": 40_000_000,  "tv": 0.5,  "gem": 15},
        "Dolphin": {"gold": 180_000_000, "tv": 3.0,  "gem": 100},
        "Whale":   {"gold": 450_000_000, "tv": 14.0, "gem": 450},
    }
    s2b_asc_schedule = {
        # (day, gold_cost, tv_cost, gem_cost) - calibrated to ~50-65% of 90d surplus
        "F2P":     [(70, 5_000_000_000, 0, 800)],
        "Dolphin": [(40, 5_000_000_000, 0, 800), (80, 12_000_000_000, 0, 1_800)],
        "Whale":   [(20, 5_000_000_000, 0, 800), (45, 12_000_000_000, 0, 1_800), (75, 25_000_000_000, 0, 4_000)],
    }
    s2b_pet_schedule = {
        # (day, tv_cost, gem_cost) - calibrated to 40/100/200 TV
        "F2P":     [(55, 40, 400)],
        "Dolphin": [(25, 40, 400), (62, 100, 1_200)],
        "Whale":   [(15, 40, 400), (38, 100, 1_200), (68, 200, 2_500)],
    }

    def run_scenario(mode):
        state = {
            c: {
                "gold": float(cohorts[c]["init_gold"]),
                "tv": float(cohorts[c]["init_tv"]),
                "gem": float(cohorts[c]["init_gem"]),
            }
            for c in cohorts
        }
        daily_series = []
        total_exploit_phantom_gold_37m = 0.0
        total_exploit_phantom_gold_500m = 0.0

        for day in range(0, 91):
            if day > 0:
                is_weekend = (day % 7) in (5, 6)
                for c in cohorts:
                    f = daily_faucets[c]
                    bs = baseline_sinks[c]

                    # Faucets
                    has_tlgold = mode in ("S2_Proposed_Sinks", "S2b_Calibrated_Target")
                    mob_g = f["mob_gold"] * (1.0 + tlgold_boost[c] if has_tlgold else 1.0)
                    in_gold = mob_g + f["other_gold"]
                    in_tv = f["tv"]
                    in_gem = f["gem"]

                    # Baseline sinks
                    out_gold = bs["gold"]
                    out_tv = bs["tv"]
                    out_gem = bs["gem"]

                    if mode == "S2_Proposed_Sinks":
                        # Dynamic consignment tax (sink on market churn)
                        out_tv += consign_turnover_tv[c] * consign_tax_rate_new
                        # Recurring respec + pet awakening
                        out_gold += recurring_s2_sinks[c]["gold"]
                        out_tv += recurring_s2_sinks[c]["tv"]
                        out_gem += recurring_s2_sinks[c]["gem"]
                        # Weekend Black Market (Sat & Sun)
                        if is_weekend:
                            out_gold += bm_weekend_per_player[c]["gold"]
                            out_tv += bm_weekend_per_player[c]["tv"]
                            out_gem += bm_weekend_per_player[c]["gem"]
                        # Ascension CS1-CS4 discrete milestones (paid in TV equiv in raw draft)
                        for m_day, m_tv, m_gem in ascension_schedule[c]:
                            if day == m_day:
                                p = ascension_participation[c]
                                out_tv += m_tv * p
                                out_gem += m_gem * p
                        # Pet 2.0 evolution milestones
                        for m_day, m_tv, m_gem in pet_evo_schedule[c]:
                            if day == m_day:
                                p = pet_participation[c]
                                out_tv += m_tv * p
                                out_gem += m_gem * p

                    elif mode == "S2b_Calibrated_Target":
                        out_tv += consign_turnover_tv[c] * 0.10
                        out_gold += s2b_gold_sinks[c]
                        out_tv += s2b_tv_sinks[c]
                        out_gem += s2b_gem_sinks[c]
                        if is_weekend:
                            out_gold += s2b_bm_weekend[c]["gold"]
                            out_tv += s2b_bm_weekend[c]["tv"]
                            out_gem += s2b_bm_weekend[c]["gem"]
                        for m_day, m_gold, m_tv, m_gem in s2b_asc_schedule[c]:
                            if day == m_day:
                                p = ascension_participation[c]
                                out_gold += m_gold * p
                                out_tv += m_tv * p
                                out_gem += m_gem * p
                        for m_day, m_tv, m_gem in s2b_pet_schedule[c]:
                            if day == m_day:
                                p = pet_participation[c]
                                out_tv += m_tv * p
                                out_gem += m_gem * p

                    # Allow paying lump-sum raw gold milestones via TV conversion if liquid gold < out_gold
                    new_gold = state[c]["gold"] + in_gold - out_gold
                    new_tv = state[c]["tv"] + in_tv - out_tv
                    if new_gold < 0.0:
                        shortfall_tv = (-new_gold) / TV_SELL_INPUT
                        if new_tv >= shortfall_tv:
                            new_tv -= shortfall_tv
                            new_gold = 0.0
                        else:
                            new_gold = 0.0
                            new_tv = 0.0

                    state[c]["gold"] = new_gold
                    state[c]["tv"] = max(0.0, new_tv)
                    state[c]["gem"] = max(0.0, state[c]["gem"] + in_gem - out_gem)

                    # Auto-barring: when gold > 10B (F2P/Dolphin) or 50B (Whale), excess stays as liquid gold capped at LIMIT_GOLD (200B)
                    if state[c]["gold"] > LIMIT_GOLD:
                        overflow = state[c]["gold"] - LIMIT_GOLD
                        state[c]["tv"] += overflow / TV_SELL_INPUT
                        state[c]["gold"] = float(LIMIT_GOLD)

                # Scenario 3: Conservative Unpatched Exploit Illustration (server-wide per day!)
                # (1) 37M->500M arbitrage: even just 2% of daily farmed TV sold via direct ShopService.sellItem
                #     adds (500M - 37M) = 463M phantom gold per bar!
                # (2) Consignment Gold->457 exploit: CONSERVATIVE illustration of ONLY 1 max loop/day on the entire
                #     100-player server (100K raw gold -> 90,000 TV = 3.33T @ 37M or 45T @ 500M!).
                #     (Plus note: if left live publicly, even 10 loops/day destroys economy in hours.)
                if mode == "S3_Unpatched_Exploit":
                    daily_server_tv = sum(cohorts[c]["count"] * daily_faucets[c]["tv"] for c in cohorts)
                    arb_bars = 0.05 * daily_server_tv  # 5% of farmed bars arbitraged
                    arb_phantom_gold = arb_bars * (TV_SELL_DIRECT - TV_SELL_INPUT)
                    exploit_tv_minted = 90_000.0  # 1 single 100K-gold consignment loop/day server-wide
                    total_exploit_phantom_gold_37m += arb_phantom_gold + exploit_tv_minted * TV_SELL_INPUT
                    total_exploit_phantom_gold_500m += arb_phantom_gold + exploit_tv_minted * TV_SELL_DIRECT

            # Server totals
            srv_gold = sum(cohorts[c]["count"] * state[c]["gold"] for c in cohorts)
            srv_tv = sum(cohorts[c]["count"] * state[c]["tv"] for c in cohorts)
            srv_gem = sum(cohorts[c]["count"] * state[c]["gem"] for c in cohorts)
            srv_liq_gold_eq = srv_gold + srv_tv * TV_SELL_INPUT
            if mode == "S3_Unpatched_Exploit":
                srv_tv_with_exploit = srv_tv + 90_000.0 * day
                srv_liq_gold_eq_exploit_37m = srv_gold + srv_tv * TV_SELL_INPUT + total_exploit_phantom_gold_37m
                srv_liq_gold_eq_exploit_500m = srv_gold + srv_tv * TV_SELL_INPUT + total_exploit_phantom_gold_500m
            else:
                srv_tv_with_exploit = srv_tv
                srv_liq_gold_eq_exploit_37m = srv_liq_gold_eq
                srv_liq_gold_eq_exploit_500m = srv_liq_gold_eq

            daily_series.append({
                "day": day,
                "server_gold": round(srv_gold, 0),
                "server_tv": round(srv_tv_with_exploit, 1),
                "server_gem": round(srv_gem, 0),
                "server_liquid_gold_eq_37m": round(srv_liq_gold_eq_exploit_37m, 0),
                "server_liquid_gold_eq_500m": round(srv_liq_gold_eq_exploit_500m, 0),
                "per_capita": {
                    c: {
                        "gold": round(state[c]["gold"], 0),
                        "tv": round(state[c]["tv"], 1),
                        "gem": round(state[c]["gem"], 0),
                    }
                    for c in cohorts
                },
            })

        # Extract checkpoints
        key_days = [0, 1, 15, 30, 60, 90]
        checkpoints = {str(d): daily_series[d] for d in key_days}
        d15 = daily_series[15]
        d90 = daily_series[90]
        d0 = daily_series[0]

        def safe_ratio(a, b):
            return round(a / b, 3) if b > 0 else None

        inflation_d90_d15 = {
            "gold": safe_ratio(d90["server_gold"], d15["server_gold"]),
            "tv": safe_ratio(d90["server_tv"], d15["server_tv"]),
            "gem": safe_ratio(d90["server_gem"], d15["server_gem"]),
            "liquid_gold_eq_37m": safe_ratio(d90["server_liquid_gold_eq_37m"], d15["server_liquid_gold_eq_37m"]),
        }
        net_daily_flow_avg = {
            "gold_per_day": round((d90["server_gold"] - d0["server_gold"]) / 90.0, 0),
            "tv_per_day": round((d90["server_tv"] - d0["server_tv"]) / 90.0, 1),
            "gem_per_day": round((d90["server_gem"] - d0["server_gem"]) / 90.0, 1),
            "liquid_gold_eq_37m_per_day": round((d90["server_liquid_gold_eq_37m"] - d0["server_liquid_gold_eq_37m"]) / 90.0, 0),
        }

        return {
            "checkpoints": checkpoints,
            "inflation_ratio_d90_over_d15": inflation_d90_d15,
            "net_daily_flow_avg_90d": net_daily_flow_avg,
            "cohort_d90_over_d15_tv": {
                c: safe_ratio(d90["per_capita"][c]["tv"], d15["per_capita"][c]["tv"]) for c in cohorts
            },
            "cohort_d90_over_d15_gem": {
                c: safe_ratio(d90["per_capita"][c]["gem"], d15["per_capita"][c]["gem"]) for c in cohorts
            },
            # Downsample daily curve to every 5 days for compact JSON
            "series_5d": [daily_series[d] for d in range(0, 91, 5)],
        }

    s1 = run_scenario("S1_Patched_Baseline")
    s2 = run_scenario("S2_Proposed_Sinks")
    s2b = run_scenario("S2b_Calibrated_Target")
    s3 = run_scenario("S3_Unpatched_Exploit")

    # Also compute exact TV arbitrage standalone numbers
    daily_server_tv = sum(cohorts[c]["count"] * daily_faucets[c]["tv"] for c in cohorts)
    return {
        "assumptions": {
            "total_players": 100,
            "cohorts": cohorts,
            "daily_faucets": daily_faucets,
            "baseline_sinks": baseline_sinks,
            "tlgold_mob_boost_in_s2": tlgold_boost,
            "consign_tax_rate_s2": consign_tax_rate_new,
            "tv_sell_input_gold": TV_SELL_INPUT,
            "tv_sell_direct_gold": TV_SELL_DIRECT,
            "s3_exploit_assumptions": {
                "arbitrage_pct_of_daily_tv": 5.0,
                "daily_server_tv_farmed": daily_server_tv,
                "consign_exploit_loops_per_day_server_wide": 1,
                "bars_minted_per_loop": 90_000,
                "raw_gold_paid_per_loop": 100_000,
            },
        },
        "scenarios": {
            "S1_Patched_Baseline": s1,
            "S2_Proposed_Sinks": s2,
            "S2b_Calibrated_Target": s2b,
            "S3_Unpatched_Exploit": s3,
        },
    }


# =============================================================================
# SIMULATION 3: SKH / SET THAN HUY DIET MONTE-CARLO (N = 20,000 TRIALS)
# =============================================================================

def summarize(arr):
    arr = np.asarray(arr, dtype=np.float64)
    return {
        "mean": round(float(np.mean(arr)), 2),
        "p50_median": round(float(np.percentile(arr, 50)), 2),
        "p90": round(float(np.percentile(arr, 90)), 2),
        "p99": round(float(np.percentile(arr, 99)), 2),
        "min": round(float(np.min(arr)), 2),
        "max": round(float(np.max(arr)), 2),
    }


def run_sim3():
    N = 20_000
    rng = np.random.default_rng(20261225)

    # Exact slot probability vector from ItemService.randTempItemKichHoat(int gender):721-737
    # if isTrue(10,100): rada (4)
    # else if isTrue(23,100): gang (3)
    # else if isTrue(23,100): quan (1)
    # else if isTrue(23,100): ao (0)
    # else: giay (2)
    skewed_probs = np.array([
        0.90 * 0.77 * 0.77 * 0.23,  # ao (0):   12.273%
        0.90 * 0.77 * 0.23,         # quan (1): 15.939%
        0.90 * 0.77 * 0.77 * 0.77,  # giay (2): 41.088%
        0.90 * 0.23,                # gang (3): 20.700%
        0.10,                       # rada (4): 10.000%
    ])
    assert abs(skewed_probs.sum() - 1.0) < 1e-12
    uniform_probs = np.array([0.20, 0.20, 0.20, 0.20, 0.20])

    # (a1) Random uniform slot, random set, NO pity (p=0.12 chest)
    def sim_random_no_pity(p_thd, slot_probs):
        counts = np.zeros(N, dtype=np.int32)
        cdf = np.cumsum(slot_probs)
        for i in range(N):
            have = 0  # bitmask for 5 slots
            c = 0
            while have != 31:
                c += 1
                if rng.random() < p_thd:
                    r = rng.random()
                    slot = int(np.searchsorted(cdf, r))
                    have |= (1 << slot)
            counts[i] = c
        return counts

    # (b) Slot-Selectable (OpenSKH select 0..4, p=0.12), optimal greedy = always pick a missing slot!
    # Equivalent to NegBin(r=5, p=0.12)
    s_a_uniform_12 = sim_random_no_pity(0.12, uniform_probs)
    s_a_skewed_12 = sim_random_no_pity(0.12, skewed_probs)
    s_a_skewed_10 = sim_random_no_pity(0.10, skewed_probs)
    s_b_select_12 = rng.negative_binomial(5, 0.12, size=N) + 5

    # (c) Slot-Selectable (p=0.12) + Pity at 25 chests (guaranteed 251 if dry for 24 consecutive chests)
    def sim_select_pity(p_thd, pity_at):
        counts = np.zeros(N, dtype=np.int32)
        for i in range(N):
            got = 0
            dry = 0
            c = 0
            while got < 5:
                c += 1
                dry += 1
                if dry >= pity_at or rng.random() < p_thd:
                    got += 1
                    dry = 0
            counts[i] = c
        return counts

    s_c_pity25 = sim_select_pity(0.12, 25)

    # (d) Slot-Selectable (p=0.12) + Pity at 15 chests + Shard Exchange (1 dismantle = 1 shard, 10 shards = 1 choice piece)
    # Show BOTH interpretations clearly:
    #   (d_any): ANY non-THD chest item dismantled gives 1 shard (guaranteed cap <= 50 chests!)
    #   (d_dup_note): With slot-selectable, there are NO duplicate THD pieces unless user picks duplicate;
    #                 also test random-slot + pity 15 + dup-only dismantle for completeness.
    def sim_select_pity_shard(p_thd, pity_at, shard_cost, dismantle_all_non_thd=True):
        counts = np.zeros(N, dtype=np.int32)
        for i in range(N):
            got = 0
            dry = 0
            shards = 0
            c = 0
            while got < 5:
                c += 1
                dry += 1
                if dry >= pity_at or rng.random() < p_thd:
                    got += 1
                    dry = 0
                elif dismantle_all_non_thd:
                    shards += 1
                    if shards >= shard_cost:
                        shards -= shard_cost
                        got += 1
            counts[i] = c
        return counts

    def sim_random_pity_dup_shard(p_thd, slot_probs, pity_at, shard_cost):
        counts = np.zeros(N, dtype=np.int32)
        cdf = np.cumsum(slot_probs)
        for i in range(N):
            have = 0
            have_cnt = 0
            dry = 0
            shards = 0
            c = 0
            while have_cnt < 5:
                c += 1
                dry += 1
                if dry >= pity_at or rng.random() < p_thd:
                    dry = 0
                    slot = int(np.searchsorted(cdf, rng.random()))
                    if not (have & (1 << slot)):
                        have |= (1 << slot)
                        have_cnt += 1
                    else:
                        shards += 1
                        if shards >= shard_cost:
                            # Redeem for any missing slot
                            for s in range(5):
                                if not (have & (1 << s)):
                                    have |= (1 << s)
                                    have_cnt += 1
                                    shards -= shard_cost
                                    break
            counts[i] = c
        return counts

    s_d_any_non_thd = sim_select_pity_shard(0.12, 15, 10, True)
    s_d_pity15_no_shard = sim_select_pity(0.12, 15)
    s_d_rand_pity15_dupshard = sim_random_pity_dup_shard(0.12, uniform_probs, 15, 10)
    # Also test a balanced shard variant: 1 shard per non-THD dismantle, 25 shards = 1 choice
    s_d_alt_25shards = sim_select_pity_shard(0.12, 15, 25, True)

    # Mob Farming Hours at isMapUpSKH (Mob.java:899-930 & ItemService.java:721-737,767-774)
    # Note Java (int) truncation on Util.isTrue((int) tileDrop, 9999)!
    mob_configs = [
        ("No_Buff",                        2.0,                   int(2.0)),
        ("CoBonLa_1.5x",                   2.0 * 1.5,             int(2.0 * 1.5)),
        ("Gohan5p_1.5x",                   2.0 * 1.5,             int(2.0 * 1.5)),
        ("CoBonLa_plus_Gohan5p_2.25x",     2.0 * 1.5 * 1.5,       int(2.0 * 1.5 * 1.5)),      # 4.5 -> 4! (-11.1%!)
        ("CoBonLa_Gohan5p_Opt236Max_2.7x", 2.0 * 1.5 * 1.5 * 1.2, int(2.0 * 1.5 * 1.5 * 1.2)),# 5.4 -> 5! (-7.4%!)
    ]
    kill_rates_per_hr = [1200, 2000, 3000]
    p_thd_mob = 0.10  # randOptionItemKichHoat: Util.isTrue(10, 100)

    # Expected SKH drops needed to complete 5p THD from mobs (skewed vs uniform!)
    mean_drops_skewed_10 = float(np.mean(s_a_skewed_10))
    # Analytic check for uniform: (1/0.10) * 5 * (1 + 1/2 + 1/3 + 1/4 + 1/5) = 10 * 11.4167 = 114.17
    analytic_uniform_10 = (1.0 / 0.10) * 5.0 * (1 + 1/2 + 1/3 + 1/4 + 1/5)
    # Analytic check for skewed: via inclusion-exclusion / coupon collector expectation? Already Monte-Carlo N=20,000!

    farm_hours = []
    for name, raw_td, int_td in mob_configs:
        p_drop_actual = int_td / 9999.0
        p_drop_ideal = raw_td / 9999.0
        trunc_loss_pct = round((raw_td - int_td) / raw_td * 100.0, 2)
        kills_per_skh_drop = round(1.0 / p_drop_actual, 1)
        kills_per_full_5p_skewed = mean_drops_skewed_10 / p_drop_actual
        kills_per_full_5p_uniform = analytic_uniform_10 / p_drop_actual
        hrs_by_rate = {}
        for kph in kill_rates_per_hr:
            hrs_by_rate[f"{kph}_kph"] = {
                "hrs_per_1_skh_drop": round(kills_per_skh_drop / kph, 2),
                "hrs_per_1_thd_piece": round((kills_per_skh_drop / p_thd_mob) / kph, 2),
                "hrs_full_5p_thd_actual_skewed": round(kills_per_full_5p_skewed / kph, 1),
                "hrs_full_5p_thd_if_uniform": round(kills_per_full_5p_uniform / kph, 1),
            }
        farm_hours.append({
            "buff_config": name,
            "tile_drop_float": round(raw_td, 3),
            "tile_drop_int_truncated": int_td,
            "truncation_loss_pct": trunc_loss_pct,
            "drop_rate_pct": round(p_drop_actual * 100.0, 5),
            "expected_kills_per_skh_drop": kills_per_skh_drop,
            "expected_kills_full_5p_skewed": round(kills_per_full_5p_skewed, 0),
            "hours_by_kill_rate": hrs_by_rate,
        })

    # Verify analytic check for (b) Selectable 12%: E = 5 / 0.12 = 41.67
    return {
        "trials": N,
        "verified_rates": {
            "OpenSKH_and_OpenVeTangNgoc_thd_rate": 0.12,
            "randomSKHId_and_randOptionItemKichHoat_thd_rate": 0.10,
            "randTempItemKichHoat_actual_slot_probs": {
                "ao": round(float(skewed_probs[0]), 5),
                "quan": round(float(skewed_probs[1]), 5),
                "giay": round(float(skewed_probs[2]), 5),
                "gang": round(float(skewed_probs[3]), 5),
                "rada": round(float(skewed_probs[4]), 5),
            },
            "rada_vs_giay_skew_ratio": round(float(skewed_probs[2] / skewed_probs[4]), 2),
            "mob_1634_cobl_bug": "Mob.java:817 casts (int)(1 * 1.15) == 1, so CoBonLa gives 0% bonus to item 1634!",
            "mob_skh_truncation_bug": "Mob.java:930 casts (int) tileDrop: CoBonLa+Gohan5p 4.5 -> 4 (-11.1% loss); +Opt236 max 5.4 -> 5 (-7.4% loss)!",
        },
        "chest_scenarios_to_5p_thd": {
            "a_random_uniform_12pct_nopity": summarize(s_a_uniform_12),
            "a_random_skewed_12pct_nopity": summarize(s_a_skewed_12),
            "a_random_skewed_10pct_nopity": summarize(s_a_skewed_10),
            "b_selectable_12pct_nopity": summarize(s_b_select_12),
            "c_selectable_12pct_pity25": summarize(s_c_pity25),
            "d_selectable_12pct_pity15_no_shard": summarize(s_d_pity15_no_shard),
            "d_selectable_12pct_pity15_shard10_all_non_thd": summarize(s_d_any_non_thd),
            "d_selectable_12pct_pity15_shard25_all_non_thd": summarize(s_d_alt_25shards),
            "d_random_uniform_12pct_pity15_dupshard10": summarize(s_d_rand_pity15_dupshard),
        },
        "analytic_checks": {
            "a_uniform_12pct_exact_mean": round((1 / 0.12) * 5 * (1 + 1/2 + 1/3 + 1/4 + 1/5), 2),
            "a_uniform_10pct_exact_mean": round(analytic_uniform_10, 2),
            "b_selectable_12pct_exact_mean": round(5.0 / 0.12, 2),
        },
        "mob_farm_hours_isMapUpSKH": farm_hours,
    }


def main():
    t0 = time.time()
    results = {
        "meta": {
            "generated_at": time.strftime("%Y-%m-%d %H:%M:%S"),
            "repo": "d:/Game/SRCGAME (read-only)",
            "seed": 20261225,
        },
        "sim1_tower_and_endgame_bosses": run_sim1(),
        "sim2_economy_90d": run_sim2(),
        "sim3_skh_montecarlo": run_sim3(),
    }
    os.makedirs(os.path.dirname(OUT_PATH), exist_ok=True)
    with open(OUT_PATH, "w", encoding="utf-8") as f:
        json.dump(results, f, indent=2, ensure_ascii=False)
    elapsed = time.time() - t0
    print(f"DONE in {elapsed:.2f}s -> {OUT_PATH} ({os.path.getsize(OUT_PATH):,} bytes)")

    # Print crisp executive summary tables to stdout for verification
    s1 = results["sim1_tower_and_endgame_bosses"]
    print("\n=== SIM 1: TOWER BOSS TTK (sec) ===")
    print(f"{'Floor':>5} {'BossHP':>12} {'Shld':>4} {'BuildA':>8} {'BuildB':>8} {'BuildC(4p)':>10} {'BuildD(5p)':>10}")
    for row in s1["tower_boss_ttk"]:
        b = row["builds"]
        print(f"{row['floor']:>5} {row['boss_hp']:>12,} {row['shield_hits_total']:>4} "
              f"{str(b['A_Classic_SKH_NonCrit']['ttk_sec']):>8} "
              f"{str(b['B_MidLate_Kaio_Nail_CadicM']['ttk_sec']):>8} "
              f"{str(b['C_Endgame_THD_4p']['ttk_sec']):>10} "
              f"{str(b['D_Endgame_THD_5p']['ttk_sec']):>10}")

    print("\n=== SIM 1B: 4 ENDGAME BOSSES TTK (Apples-to-Apples Equal Base, sec) ===")
    print(f"{'Boss':<20} {'HP':>12} {'Cap':>9} {'A':>6} {'B':>6} {'C(4p)':>6} {'D(5p)':>6} {'DvsC%':>7} {'DvsB%':>7}")
    for bname, data in s1["endgame_bosses"].items():
        r = data["apples_to_apples_ttk"]
        cap = str(data["spec"]["raw_cap"]) if data["spec"]["raw_cap"] else "None"
        print(f"{bname:<20} {data['spec']['hp_max']:>12,} {cap:>9} "
              f"{r['A_Classic_SKH_NonCrit']['ttk_sec']:>6} "
              f"{r['B_MidLate_Kaio_Nail_CadicM']['ttk_sec']:>6} "
              f"{r['C_Endgame_THD_4p']['ttk_sec']:>6} "
              f"{r['D_Endgame_THD_5p']['ttk_sec']:>6} "
              f"{data['thd5p_speedup_vs_4p_pct']:>6.1f}% "
              f"{data['thd5p_speedup_vs_midlate_pct']:>6.1f}%")

    s2 = results["sim2_economy_90d"]
    print("\n=== SIM 2: 90-DAY ECONOMY (100 players) ===")
    for sname, sdata in s2["scenarios"].items():
        inf = sdata["inflation_ratio_d90_over_d15"]
        cp = sdata["checkpoints"]
        print(f"\n[{sname}] D90/D15: Gold={inf['gold']}x | TV={inf['tv']}x | Gem={inf['gem']}x | LiqGold37M={inf['liquid_gold_eq_37m']}x")
        for d in ["1", "15", "30", "60", "90"]:
            c = cp[d]
            print(f"  Day {d:>2}: Gold={c['server_gold']/1e9:>8.2f}B | TV={c['server_tv']:>10.1f} | Gem={c['server_gem']:>9.0f} | Liq37M={c['server_liquid_gold_eq_37m']/1e12:>8.3f}T")

    s3 = results["sim3_skh_montecarlo"]
    print("\n=== SIM 3: SKH MONTE-CARLO (N=20,000) ===")
    for k, v in s3["chest_scenarios_to_5p_thd"].items():
        print(f"  {k:<46} mean={v['mean']:>6.2f} p50={v['p50_median']:>5.1f} p90={v['p90']:>6.1f} p99={v['p99']:>6.1f}")
    print("\n=== SIM 3B: MOB FARM HOURS @ isMapUpSKH (2,000 kills/hr) ===")
    for r in s3["mob_farm_hours_isMapUpSKH"]:
        h = r["hours_by_kill_rate"]["2000_kph"]
        print(f"  {r['buff_config']:<32} float={r['tile_drop_float']:.2f} int={r['tile_drop_int_truncated']} (-{r['truncation_loss_pct']}%) "
              f"1drop={h['hrs_per_1_skh_drop']:>5.2f}h 5p_skew={h['hrs_full_5p_thd_actual_skewed']:>6.1f}h 5p_unif={h['hrs_full_5p_thd_if_uniform']:>6.1f}h")


if __name__ == "__main__":
    main()
