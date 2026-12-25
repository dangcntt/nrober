import json
import math
import random
import statistics
from pathlib import Path

SEED = 20261225
HERE = Path(__file__).resolve().parent
OUT_JSON = HERE / "sim_class_balance.json"


# ==============================================================================
# HELPER: Exact NPoint.getDameAttack() faithful formula
# ==============================================================================
def calc_skill_damage(
    rng: random.Random,
    base_dame: int,
    skill_pct: int,
    is_crit: bool,
    tl_sdcm: int,
    percent_xdame: int = 0,
    percent_intrinsic: int = 0,
    dame_after: int = 0,
    tl_dame_att_mob: int = 0,
    is_mob: bool = False,
    masenko_bug_double_dip: bool = False,
    variance: bool = True,
) -> int:
    d = float(base_dame)
    eff_skill_pct = skill_pct
    if masenko_bug_double_dip:
        # NPoint.java:1486 adds percentXDame into percentDameSkill,
        # AND line 1587 applies percentXDame AGAIN multiplicatively!
        eff_skill_pct = skill_pct + percent_xdame

    if eff_skill_pct != 0:
        d = int(d * eff_skill_pct / 100)
    d += int(d * percent_intrinsic / 100)
    d += int(d * dame_after / 100)
    if is_mob and tl_dame_att_mob > 0:
        d += int(d * tl_dame_att_mob / 100)
    if is_crit:
        d = d * 2
        d += int(d * tl_sdcm / 100)
    d += int(d * percent_xdame / 100)

    if variance:
        spread = max(1, int(d * 5 / 100))
        d += rng.choice([-1, 1]) * rng.randint(0, spread - 1) + 1

    return max(1, min(2_147_483_647, int(d)))


# ==============================================================================
# 1. PvE FARMING SIMULATION (300s per build x 3 mob HP tiers)
# ==============================================================================
def simulate_pve_farming(rng: random.Random):
    BASE_DAME = 180_000
    BASE_HP = 1_200_000
    BASE_MP = 1_000_000
    BASE_CRIT = 25          # %
    BASE_TL_SDCM = 40       # %
    BASE_HUT_MP = 10        # % dmg -> MP
    MP_REGEN_30S = 50_000   # mpHoi per 30s
    DURATION_S = 300.0
    DT = 0.05               # 50ms tick
    RESPAWN_S = 2.0
    CLUSTER_SIZE = 6

    mob_tiers = [
        {"name": "Thap (200K - Tuong Lai)", "hp": 200_000, "gold_per_kill": 15_000},
        {"name": "Trung (800K - Cold/Mabu)", "hp": 800_000, "gold_per_kill": 35_000},
        {"name": "Cao (2.5M - Nguc Tu/195-196)", "hp": 2_500_000, "gold_per_kill": 75_000},
    ]

    builds = [
        # --- TRAI DAT ---
        dict(planet="Trái Đất", name="TD Base (Kamejoko L7)", skill="Kamejoko",
             cd=5.0, skill_pct=450, mp_cost=1280, mp_pct=False, hp_cost_pct=0, aoe=1,
             crit=0, sdcm=0, hp_mult=1.0, xdame=0, intr=0, masenko_bug=False, mp_refill=False,
             filler=("Dragon", 0.5, 160, 70), gold_mult=1.0, luck_mult=1.0),
        dict(planet="Trái Đất", name="TD Songoku 5p (Kame x2)", skill="Kamejoko",
             cd=5.0, skill_pct=450, mp_cost=1280, mp_pct=False, hp_cost_pct=0, aoe=1,
             crit=0, sdcm=0, hp_mult=1.0, xdame=100, intr=0, masenko_bug=False, mp_refill=False,
             filler=("Dragon", 0.5, 160, 70), gold_mult=1.0, luck_mult=1.0),
        dict(planet="Trái Đất", name="TD Kirin 5p (QCKK x2)", skill="QCKK",
             cd=300.0, skill_pct=0, mp_cost=80, mp_pct=True, hp_cost_pct=0, aoe=6,
             crit=0, sdcm=0, hp_mult=1.0, xdame=0, intr=0, masenko_bug=False, mp_refill=False,
             is_qckk=True, qckk_mult=2.0, qckk_gong=4.0,
             filler=("Dragon", 0.5, 160, 70), gold_mult=1.0, luck_mult=1.0),
        dict(planet="Trái Đất", name="TD Gohan 5p (Farm Vang/SKH)", skill="Kamejoko",
             cd=5.0, skill_pct=450, mp_cost=1280, mp_pct=False, hp_cost_pct=0, aoe=1,
             crit=0, sdcm=0, hp_mult=1.0, xdame=0, intr=0, masenko_bug=False, mp_refill=False,
             filler=("Dragon", 0.5, 160, 70), gold_mult=1.30, luck_mult=1.50),
        dict(planet="Trái Đất", name="TD Kaio 5p (Kaioken - KI goc)", skill="Kaioken",
             cd=0.5, skill_pct=220, mp_cost=27000, mp_pct=False, hp_cost_pct=3.0, aoe=1,
             crit=15, sdcm=0, hp_mult=1.0, xdame=30, intr=0, masenko_bug=False, mp_refill=False,
             gold_mult=1.0, luck_mult=1.0),
        dict(planet="Trái Đất", name="TD Kaio 5p (Fixed KI -50%)", skill="Kaioken",
             cd=0.5, skill_pct=220, mp_cost=13500, mp_pct=False, hp_cost_pct=3.0, aoe=1,
             crit=15, sdcm=0, hp_mult=1.0, xdame=30, intr=0, masenko_bug=False, mp_refill=False,
             gold_mult=1.0, luck_mult=1.0),

        # --- NAMEK ---
        dict(planet="Namek", name="NM Base (Lien Hoan L7)", skill="Liên Hoàn",
             cd=0.33, skill_pct=190, mp_cost=700, mp_pct=False, hp_cost_pct=0, aoe=1,
             crit=0, sdcm=0, hp_mult=1.0, xdame=0, intr=0, masenko_bug=False, mp_refill=False,
             gold_mult=1.0, luck_mult=1.0),
        dict(planet="Namek", name="NM Oc Tieu 5p (LH x2)", skill="Liên Hoàn",
             cd=0.33, skill_pct=190, mp_cost=700, mp_pct=False, hp_cost_pct=0, aoe=1,
             crit=0, sdcm=0, hp_mult=1.0, xdame=100, intr=0, masenko_bug=False, mp_refill=False,
             gold_mult=1.0, luck_mult=1.0),
        dict(planet="Namek", name="NM Nail 5p (HIEN TAI - BUG)", skill="Masenko",
             cd=0.35, skill_pct=160, mp_cost=512, mp_pct=False, hp_cost_pct=0, aoe=1,
             crit=0, sdcm=0, hp_mult=1.0, xdame=80, intr=0, masenko_bug=True, mp_refill=True,
             gold_mult=1.0, luck_mult=1.0),
        dict(planet="Namek", name="NM Nail 5p (FIXED, +10% SDCM)", skill="Masenko",
             cd=0.45, skill_pct=160, mp_cost=512, mp_pct=False, hp_cost_pct=0, aoe=1,
             crit=0, sdcm=10, hp_mult=1.0, xdame=80, intr=0, masenko_bug=False, mp_refill=False,
             gold_mult=1.0, luck_mult=1.0),
        dict(planet="Namek", name="NM Pikkoro 5p (De Trung x4)", skill="Liên Hoàn",
             cd=0.33, skill_pct=190, mp_cost=700, mp_pct=False, hp_cost_pct=0, aoe=1,
             crit=0, sdcm=0, hp_mult=1.0, xdame=0, intr=0, masenko_bug=False, mp_refill=False,
             egg_bonus_dame=4.0 * 0.90,
             gold_mult=1.0, luck_mult=1.0),
        dict(planet="Namek", name="NM Picolo 5p (Laze x2 + LH)", skill="Liên Hoàn",
             cd=0.33, skill_pct=190, mp_cost=700, mp_pct=False, hp_cost_pct=0, aoe=1,
             crit=0, sdcm=0, hp_mult=1.0, xdame=0, intr=0, masenko_bug=False, mp_refill=False,
             is_laze=True, laze_cd=300.0, laze_mult=2.0,
             gold_mult=1.0, luck_mult=1.0),

        # --- XAYDA ---
        dict(planet="Xayda", name="XD Base (Galick L7)", skill="Galick",
             cd=0.5, skill_pct=170, mp_cost=70, mp_pct=False, hp_cost_pct=0, aoe=1,
             crit=0, sdcm=0, hp_mult=1.0, xdame=0, intr=0, masenko_bug=False, mp_refill=False,
             gold_mult=1.0, luck_mult=1.0),
        dict(planet="Xayda", name="XD Kakarot 5p (Galick x2)", skill="Galick",
             cd=0.5, skill_pct=170, mp_cost=70, mp_pct=False, hp_cost_pct=0, aoe=1,
             crit=0, sdcm=0, hp_mult=1.0, xdame=100, intr=0, masenko_bug=False, mp_refill=False,
             gold_mult=1.0, luck_mult=1.0),
        dict(planet="Xayda", name="XD Ca Dic 5p (Khi x5 + Galick)", skill="Galick",
             cd=0.5, skill_pct=170, mp_cost=70, mp_pct=False, hp_cost_pct=0, aoe=1,
             crit=100, sdcm=0, hp_mult=2.0, xdame=0, intr=0, masenko_bug=False, mp_refill=False,
             dame_mult=1.10, gold_mult=1.0, luck_mult=1.0),
        dict(planet="Xayda", name="XD Nappa 5p (+80% HP + Bom)", skill="Galick",
             cd=0.5, skill_pct=170, mp_cost=70, mp_pct=False, hp_cost_pct=0, aoe=1,
             crit=0, sdcm=0, hp_mult=1.8, xdame=0, intr=0, masenko_bug=False, mp_refill=False,
             is_bom=True, bom_cd=120.0, bom_hp_mult=1.0, bom_aoe=5,
             gold_mult=1.0, luck_mult=1.0),
        dict(planet="Xayda", name="XD CadicM 5p (Bom 1.5x + Galick)", skill="Galick",
             cd=0.5, skill_pct=170, mp_cost=70, mp_pct=False, hp_cost_pct=0, aoe=1,
             crit=0, sdcm=0, hp_mult=1.2, xdame=0, intr=0, masenko_bug=False, mp_refill=False,
             is_bom=True, bom_cd=120.0, bom_hp_mult=1.5, bom_aoe=6,
             gold_mult=1.0, luck_mult=1.0),
    ]

    results = {}
    for tier in mob_tiers:
        tname = tier["name"]
        mhp = tier["hp"]
        gpk = tier["gold_per_kill"]
        results[tname] = []

        for b in builds:
            hp_max = int(BASE_HP * b["hp_mult"])
            mp_max = BASE_MP
            dame = int(BASE_DAME * b.get("dame_mult", 1.0))
            crit = min(100, BASE_CRIT + b["crit"])
            sdcm = BASE_TL_SDCM + b["sdcm"]

            hp = hp_max
            mp = mp_max
            t = 0.0
            cd_main = 0.0
            cd_filler = 0.0
            cd_qckk = 0.0
            cd_laze = 0.0
            cd_bom = 0.0
            regen_timer = 0.0
            wait_charge_timer = 0.0

            mobs = [mhp for _ in range(CLUSTER_SIZE)]
            respawn_timers = [0.0 for _ in range(CLUSTER_SIZE)]

            kills = 0
            one_shots = 0
            total_hits = 0
            total_dmg = 0
            overkill_dmg = 0
            mp_spent = 0
            mp_gained_hut = 0
            mp_gained_refill_bug = 0
            mp_starved_ticks = 0
            hp_deaths_self = 0

            while t < DURATION_S:
                for i in range(CLUSTER_SIZE):
                    if mobs[i] <= 0:
                        respawn_timers[i] -= DT
                        if respawn_timers[i] <= 0:
                            mobs[i] = mhp

                regen_timer += DT
                if regen_timer >= 30.0:
                    regen_timer -= 30.0
                    mp = min(mp_max, mp + MP_REGEN_30S)
                    hp = min(hp_max, hp + hp_max // 100)

                cd_main = max(0.0, cd_main - DT)
                cd_filler = max(0.0, cd_filler - DT)
                cd_qckk = max(0.0, cd_qckk - DT)
                cd_laze = max(0.0, cd_laze - DT)
                cd_bom = max(0.0, cd_bom - DT)

                if wait_charge_timer > 0:
                    wait_charge_timer -= DT
                    t += DT
                    continue

                alive_idx = [i for i in range(CLUSTER_SIZE) if mobs[i] > 0]
                if not alive_idx:
                    t += DT
                    continue

                acted = False
                if b.get("is_qckk") and cd_qckk <= 0 and mp >= mp_max * 0.80:
                    mp_u = int(mp_max * 0.80)
                    mp -= mp_u
                    mp_spent += mp_u
                    wait_charge_timer = b["qckk_gong"]
                    hpmob_sum = sum(mobs[i] for i in alive_idx)
                    dmg_each = int((hpmob_sum * 0.10 + dame * 10) * b["qckk_mult"])
                    for i in alive_idx:
                        pre = mobs[i]
                        mobs[i] -= dmg_each
                        total_dmg += min(pre, dmg_each)
                        overkill_dmg += max(0, dmg_each - pre)
                        total_hits += 1
                        if mobs[i] <= 0:
                            kills += 1
                            if pre == mhp:
                                one_shots += 1
                            respawn_timers[i] = RESPAWN_S
                    cd_qckk = b["cd"]
                    acted = True

                elif b.get("is_bom") and cd_bom <= 0 and len(alive_idx) >= 4 and mp >= mp_max * 0.50:
                    mp_u = int(mp_max * 0.50)
                    mp -= mp_u
                    mp_spent += mp_u
                    dmg_bom = int(hp_max * b["bom_hp_mult"])
                    targets = alive_idx[: b["bom_aoe"]]
                    for i in targets:
                        pre = mobs[i]
                        mobs[i] -= dmg_bom
                        total_dmg += min(pre, dmg_bom)
                        overkill_dmg += max(0, dmg_bom - pre)
                        total_hits += 1
                        if mobs[i] <= 0:
                            kills += 1
                            if pre == mhp:
                                one_shots += 1
                            respawn_timers[i] = RESPAWN_S
                    hp_deaths_self += 1
                    wait_charge_timer = 3.0  # 1.5s gong + 1.5s revive
                    hp = hp_max
                    mp = mp_max
                    cd_bom = b["bom_cd"]
                    acted = True

                elif b.get("is_laze") and cd_laze <= 0 and mp > 0:
                    mp_spent += mp
                    mp = 0
                    wait_charge_timer = 3.0
                    dmg_laze = int(mp_max * 1.30 * b["laze_mult"])
                    i = alive_idx[0]
                    pre = mobs[i]
                    mobs[i] -= dmg_laze
                    total_dmg += min(pre, dmg_laze)
                    overkill_dmg += max(0, dmg_laze - pre)
                    total_hits += 1
                    if mobs[i] <= 0:
                        kills += 1
                        if pre == mhp:
                            one_shots += 1
                        respawn_timers[i] = RESPAWN_S
                    cd_laze = b["laze_cd"]
                    acted = True

                if not acted and not b.get("is_qckk") and cd_main <= 0:
                    mp_u = int(mp_max * b["mp_cost"] / 100) if b["mp_pct"] else b["mp_cost"]
                    hp_u = int(hp_max * b["hp_cost_pct"] / 100) if b["hp_cost_pct"] > 0 else 0
                    hp_req = int(hp_max * 0.10) if b["skill"] == "Kaioken" else 0
                    if mp >= mp_u and (hp_req == 0 or hp > hp_req):
                        mp -= mp_u
                        mp_spent += mp_u
                        if hp_u > 0:
                            hp -= hp_u
                        is_crit = rng.random() * 100 < crit
                        dmg = calc_skill_damage(
                            rng, dame, b["skill_pct"], is_crit, sdcm,
                            percent_xdame=b["xdame"], percent_intrinsic=b["intr"],
                            is_mob=True, masenko_bug_double_dip=b["masenko_bug"]
                        )
                        i = alive_idx[0]
                        pre = mobs[i]
                        mobs[i] -= dmg
                        dealt = min(pre, dmg)
                        total_dmg += dealt
                        overkill_dmg += max(0, dmg - pre)
                        total_hits += 1
                        hut = int(dealt * BASE_HUT_MP / 100)
                        mp = min(mp_max, mp + hut)
                        mp_gained_hut += hut
                        if b.get("mp_refill"):
                            refill = mp_max - mp
                            mp = mp_max
                            mp_gained_refill_bug += refill
                        if mobs[i] <= 0:
                            kills += 1
                            if pre == mhp:
                                one_shots += 1
                            respawn_timers[i] = RESPAWN_S
                        if b.get("egg_bonus_dame", 0) > 0:
                            egg_dmg = int(dame * b["egg_bonus_dame"])
                            j = alive_idx[0] if mobs[alive_idx[0]] > 0 else (alive_idx[1] if len(alive_idx) > 1 else -1)
                            if j != -1 and mobs[j] > 0:
                                pre2 = mobs[j]
                                mobs[j] -= egg_dmg
                                total_dmg += min(pre2, egg_dmg)
                                overkill_dmg += max(0, egg_dmg - pre2)
                                if mobs[j] <= 0:
                                    kills += 1
                                    respawn_timers[j] = RESPAWN_S
                        cd_main = b["cd"]
                        acted = True
                    else:
                        if mp < mp_u:
                            mp_starved_ticks += 1
                        elif hp <= hp_req:
                            hp = hp_max
                            mp = mp_max
                            hp_deaths_self += 1

                if not acted and "filler" in b and cd_filler <= 0:
                    _, fcd, fmpct, fmp = b["filler"]
                    if mp >= fmp:
                        mp -= fmp
                        mp_spent += fmp
                        is_crit = rng.random() * 100 < crit
                        dmg = calc_skill_damage(rng, dame, fmpct, is_crit, sdcm, is_mob=True)
                        i = alive_idx[0]
                        pre = mobs[i]
                        mobs[i] -= dmg
                        dealt = min(pre, dmg)
                        total_dmg += dealt
                        overkill_dmg += max(0, dmg - pre)
                        total_hits += 1
                        hut = int(dealt * BASE_HUT_MP / 100)
                        mp = min(mp_max, mp + hut)
                        mp_gained_hut += hut
                        if mobs[i] <= 0:
                            kills += 1
                            if pre == mhp:
                                one_shots += 1
                            respawn_timers[i] = RESPAWN_S
                        cd_filler = fcd
                    else:
                        mp_starved_ticks += 1

                if mp < 50:
                    mp = min(mp_max, mp + int(mp_max * 0.25))

                t += DT

            kills_per_min = kills / (DURATION_S / 60.0)
            one_shot_pct = (one_shots / kills * 100.0) if kills > 0 else 0.0
            overkill_pct = (overkill_dmg / max(1, total_dmg + overkill_dmg) * 100.0)
            net_mp_per_s = (mp_gained_hut + mp_gained_refill_bug + (MP_REGEN_30S * 10) - mp_spent) / DURATION_S
            gold_per_min = kills_per_min * gpk * b["gold_mult"]
            results[tname].append({
                "planet": b["planet"],
                "build": b["name"],
                "skill": b["skill"],
                "kills_per_min": round(kills_per_min, 1),
                "effective_dps": round(total_dmg / DURATION_S, 0),
                "one_shot_pct": round(one_shot_pct, 1),
                "overkill_pct": round(overkill_pct, 1),
                "mp_spent_per_s": round(mp_spent / DURATION_S, 0),
                "net_mp_per_s": round(net_mp_per_s, 0),
                "mp_starved_pct": round(mp_starved_ticks / (DURATION_S / DT) * 100.0, 2),
                "self_recovery_or_deaths": hp_deaths_self,
                "gold_per_min": round(gold_per_min, 0),
                "luck_mult": b["luck_mult"],
            })

    return results


# ==============================================================================
# 2. ENDGAME BOSSING SIMULATION (5 bosses x race SKH sets vs THD 5p)
# ==============================================================================
def simulate_endgame_bosses(rng: random.Random):
    BASE_DAME = 650_000
    BASE_HP = 3_500_000
    BASE_MP = 2_500_000
    BASE_CRIT = 40
    BASE_TL_SDCM = 60

    bosses = [
        dict(name="DarkKingFu", hp=2_000_000_000, max_raw=0, def_pct=0,
             shields=[(75, 30, 0.20), (50, 30, 0.20), (25, 30, 0.20)],
             break_mult=2.0, break_dur=10.0, dodge_pct=0, ui_alternating=False),
        dict(name="UltimateHearts", hp=1_800_000_000, max_raw=4_000_000, def_pct=0,
             shields=[(30, 40, 0.25)],
             break_mult=1.5, break_dur=10.0, dodge_pct=0, ui_alternating=False),
        dict(name="VegitoUltraEgoBoss", hp=2_100_000_000, max_raw=4_500_000, def_pct=0,
             shields=[(35, 35, 0.30)],
             break_mult=1.0, break_dur=0.0, dodge_pct=0, ui_alternating=False),
        dict(name="GogetaUIEgoBoss", hp=2_000_000_000, max_raw=4_500_000, def_pct=0,
             shields=[],
             break_mult=1.0, break_dur=0.0, dodge_pct=25, ui_alternating=True),
        dict(name="Tower F100", hp=2_050_000_000, max_raw=6_000_000, def_pct=45,
             shields=[(70, 35, 0.25), (35, 35, 0.25)],
             break_mult=1.0, break_dur=0.0, dodge_pct=25, ui_alternating=False),
    ]

    builds = [
        # --- TRAI DAT ---
        dict(planet="Trái Đất", name="TD Songoku 5p (Kame+Dragon)", hits_per_s=2.0,
             main=("Kame", 450, 100, 0, False, 5.0), filler=("Dragon", 160, 0, 0, False),
             crit=0, sdcm=0, thd=0, hp_mult=1.0),
        dict(planet="Trái Đất", name="TD Kaio 5p (Kaioken)", hits_per_s=2.0,
             main=("Kaioken", 220, 30, 0, False, 0.5), filler=None,
             crit=15, sdcm=0, thd=0, hp_mult=1.0),
        dict(planet="Trái Đất", name="TD THD 5p (Kaioken)", hits_per_s=2.0,
             main=("Kaioken", 220, 0, 0, False, 0.5), filler=None,
             crit=5, sdcm=25, thd=5, hp_mult=1.0),

        # --- NAMEK ---
        dict(planet="Namek", name="NM Oc Tieu 5p (Lien Hoan)", hits_per_s=3.0,
             main=("Liên Hoàn", 190, 100, 0, False, 0.33), filler=None,
             crit=0, sdcm=0, thd=0, hp_mult=1.0),
        dict(planet="Namek", name="NM Nail 5p (BUG double-dip)", hits_per_s=2.85,
             main=("Masenko", 160, 80, 0, True, 0.35), filler=None,
             crit=0, sdcm=0, thd=0, hp_mult=1.0),
        dict(planet="Namek", name="NM Nail 5p (FIXED)", hits_per_s=2.22,
             main=("Masenko", 160, 80, 0, False, 0.45), filler=None,
             crit=0, sdcm=10, thd=0, hp_mult=1.0),
        dict(planet="Namek", name="NM Picolo 5p (Laze+LH)", hits_per_s=3.0,
             main=("Liên Hoàn", 190, 0, 0, False, 0.33), filler=None,
             laze_cd=300.0, laze_dmg=int(BASE_MP * 1.30 * 2.0),
             crit=0, sdcm=0, thd=0, hp_mult=1.0),
        dict(planet="Namek", name="NM THD 5p (Lien Hoan)", hits_per_s=3.0,
             main=("Liên Hoàn", 190, 0, 0, False, 0.33), filler=None,
             crit=5, sdcm=25, thd=5, hp_mult=1.0),

        # --- XAYDA ---
        dict(planet="Xayda", name="XD Kakarot 5p (Galick+Khi)", hits_per_s=2.0,
             main=("Galick", 170, 100, 0, False, 0.5), filler=None,
             crit=100, sdcm=0, thd=0, dame_mult=1.10, hp_mult=2.0),
        dict(planet="Xayda", name="XD CadicM 5p (Galick+Bom)", hits_per_s=2.0,
             main=("Galick", 170, 0, 0, False, 0.5), filler=None,
             bom_cd=120.0, bom_hp_mult=1.5,
             crit=0, sdcm=0, thd=0, hp_mult=1.2),
        dict(planet="Xayda", name="XD THD 5p (Galick+Khi)", hits_per_s=2.0,
             main=("Galick", 170, 0, 0, False, 0.5), filler=None,
             crit=100, sdcm=25, thd=5, dame_mult=1.10, hp_mult=2.0),
    ]

    RUNS = 50
    results = {}
    for boss in bosses:
        bname = boss["name"]
        results[bname] = []
        for b in builds:
            ttks = []
            avg_dps_list = []
            raw_capped_pcts = []
            for _ in range(RUNS):
                hp = boss["hp"]
                t = 0.0
                dt = 1.0 / b["hits_per_s"]
                main_cd = 0.0
                laze_cd = 0.0
                bom_cd = 0.0
                shield_idx = 0
                shield_hits_left = 0
                shield_taken_ratio = 1.0
                broken_until = 0.0
                hits = 0
                capped_hits = 0
                dame = int(BASE_DAME * b.get("dame_mult", 1.0))
                hp_max = int(BASE_HP * b["hp_mult"])
                crit = min(100, BASE_CRIT + b["crit"])
                sdcm = BASE_TL_SDCM + b["sdcm"]
                has_thd4 = b["thd"] >= 4
                has_thd5 = b["thd"] >= 5

                while hp > 0 and t < 3600.0:
                    dodged = False
                    if boss["dodge_pct"] > 0 and not has_thd4:
                        ui_active = (not boss["ui_alternating"]) or ((int(t) // 20) % 2 == 0)
                        if ui_active and rng.random() * 100 < boss["dodge_pct"]:
                            dodged = True

                    if not dodged:
                        dmg = 0
                        piercing = False
                        if b.get("laze_cd") and laze_cd <= 0:
                            dmg = b["laze_dmg"]
                            piercing = True
                            laze_cd = b["laze_cd"]
                        elif b.get("bom_cd") and bom_cd <= 0:
                            dmg = int(hp_max * b["bom_hp_mult"] / 2.0)
                            piercing = True
                            bom_cd = b["bom_cd"]
                        else:
                            _, m_pct, m_xd, m_in, m_bug, m_cd = b["main"]
                            if b["filler"] is not None and main_cd > 0:
                                _, f_pct, f_xd, f_in, f_bug = b["filler"]
                                is_crit = rng.random() * 100 < crit
                                dmg = calc_skill_damage(rng, dame, f_pct, is_crit, sdcm, f_xd, f_in, masenko_bug_double_dip=f_bug)
                            else:
                                is_crit = rng.random() * 100 < crit
                                dmg = calc_skill_damage(rng, dame, m_pct, is_crit, sdcm, m_xd, m_in, masenko_bug_double_dip=m_bug)
                                main_cd = m_cd

                        hits += 1
                        if boss["max_raw"] > 0 and dmg > boss["max_raw"]:
                            dmg = boss["max_raw"]
                            capped_hits += 1

                        if boss["def_pct"] > 0 and not piercing:
                            dmg = int(dmg * (100 - boss["def_pct"]) / 100)

                        if shield_hits_left > 0:
                            shielded = max(1, int(dmg * shield_taken_ratio))
                            if has_thd5 and dmg > shielded:
                                dmg = shielded + (dmg - shielded) // 2
                            else:
                                dmg = shielded
                            shield_hits_left = max(0, shield_hits_left - (2 if has_thd5 else 1))
                            if shield_hits_left == 0 and boss["break_dur"] > 0:
                                broken_until = t + boss["break_dur"]
                        elif t < broken_until:
                            dmg = int(dmg * boss["break_mult"])

                        if has_thd5 and dmg > 0:
                            dmg = min(2_147_483_647, int(dmg * 135 / 100))

                        hp -= dmg

                        if hp > 0 and shield_idx < len(boss["shields"]):
                            trig_pct, sh_hits, sh_ratio = boss["shields"][shield_idx]
                            if hp * 100 <= boss["hp"] * trig_pct:
                                shield_hits_left = sh_hits
                                shield_taken_ratio = sh_ratio
                                broken_until = 0.0
                                shield_idx += 1

                    main_cd = max(0.0, main_cd - dt)
                    laze_cd = max(0.0, laze_cd - dt)
                    bom_cd = max(0.0, bom_cd - dt)
                    t += dt

                ttks.append(t)
                avg_dps_list.append(boss["hp"] / max(0.1, t))
                raw_capped_pcts.append(capped_hits / max(1, hits) * 100.0)

            mean_ttk = statistics.mean(ttks)
            results[bname].append({
                "planet": b["planet"],
                "build": b["name"],
                "hits_per_s": b["hits_per_s"],
                "ttk_s": round(mean_ttk, 1),
                "dps_m": round(statistics.mean(avg_dps_list) / 1e6, 2),
                "capped_pct": round(statistics.mean(raw_capped_pcts), 1),
            })

    for bname, rows in results.items():
        thd_rows = [r for r in rows if "THD 5p" in r["build"]]
        best_thd = min(r["ttk_s"] for r in thd_rows)
        for r in rows:
            r["vs_best_thd_pct"] = round((r["ttk_s"] - best_thd) / best_thd * 100.0, 1)

    return results


# ==============================================================================
# 3. PvP 1v1 MATRIX (3x3) — Open World vs Sieu Hang 2.0
# ==============================================================================
def simulate_pvp_match(rng: random.Random, race_a: str, race_b: str, mode: str, build_mode: str):
    BASE_DAME = 600_000
    BASE_HP = 4_000_000
    BASE_MP = 2_500_000
    BASE_CRIT = 40
    BASE_SDCM = 60
    BASE_GIAP = 30
    BASE_DODGE = 15

    def make_fighter(race: str):
        f = dict(
            race=race,
            hp_max=BASE_HP,
            hp=BASE_HP,
            mp_max=BASE_MP,
            mp=BASE_MP,
            dame=BASE_DAME,
            crit=BASE_CRIT,
            sdcm=BASE_SDCM,
            giap=BASE_GIAP,
            dodge=BASE_DODGE,
            atk_cd=0.0,
            dctt_cd=0.0,
            tdhs_cd=0.0,
            kame_cd=0.0,
            shield_cd=0.0,
            shield_left=0.0,
            socola_cd=0.0,
            socola_left=0.0,
            heal_cd=0.0,
            laze_cd=0.0,
            monkey_done=False,
            monkey_cast_left=0.0,
            monkey_left=0.0,
            whistle_done=False,
            bom_done=False,
            bom_gong_left=0.0,
            troi_cd=0.0,
            pea_cd=0.0,
            peas_used=0,
            stun_left=0.0,
            blind_left=0.0,
            hold_left=0.0,
            is_crit_tele=False,
            hits_dealt=0,
        )
        if build_mode == "thd_5p_meta":
            f["crit"] += 5
            f["sdcm"] += 12 if mode == "sieu_hang_2" else 25
            f["has_thd"] = True
        else:
            f["has_thd"] = False
            if race == "TD":
                f["crit"] += 15
            elif race == "NM":
                f["nail_bug"] = True
            elif race == "XD":
                f["hp_max"] = int(BASE_HP * 1.2)
                f["hp"] = f["hp_max"]
        return f

    a = make_fighter(race_a)
    b = make_fighter(race_b)
    if mode == "sieu_hang_2":
        pea_cd_val = 10.0
        pea_max = 3
        hit_cap_pct = 0.25
    else:
        pea_cd_val = 5.0
        pea_max = 10
        hit_cap_pct = 1.0

    DT = 0.1
    t = 0.0
    max_t = 90.0
    oneshot_occurred = False

    def apply_hit(att, dfn, raw_dmg, piercing=False):
        nonlocal oneshot_occurred
        if dfn["hp"] <= 0:
            return 0
        if not piercing and rng.random() * 100 < dfn["dodge"]:
            return 0
        dmg = raw_dmg
        if not piercing:
            dmg = int(dmg * (100 - dfn["giap"]) / 100)
        if not piercing and dfn["shield_left"] > 0:
            if dmg > dfn["hp_max"]:
                dfn["shield_left"] = 0.0
            dmg = 1
        cap = int(dfn["hp_max"] * hit_cap_pct)
        if dmg >= dfn["hp_max"] and mode == "open_world":
            oneshot_occurred = True
        if dmg > cap:
            dmg = cap
        dmg = max(1, dmg)
        dfn["hp"] -= dmg
        att["hits_dealt"] += 1
        return dmg

    def step_fighter(att, dfn):
        for key in ("atk_cd", "dctt_cd", "tdhs_cd", "kame_cd", "shield_cd", "shield_left",
                    "socola_cd", "socola_left", "heal_cd", "laze_cd", "monkey_cast_left",
                    "monkey_left", "bom_gong_left", "troi_cd", "pea_cd",
                    "stun_left", "blind_left", "hold_left"):
            if att[key] > 0:
                att[key] = max(0.0, att[key] - DT)

        if att["hp"] > 0 and att["hp"] < att["hp_max"] * 0.45 and att["pea_cd"] <= 0 and att["peas_used"] < pea_max:
            att["hp"] = att["hp_max"]
            att["mp"] = att["mp_max"]
            att["pea_cd"] = pea_cd_val
            att["peas_used"] += 1

        if att["monkey_cast_left"] > 0:
            if att["monkey_cast_left"] - DT <= 0:
                att["hp_max"] = int(BASE_HP * (2.0 if build_mode == "thd_5p_meta" else 2.2))
                att["hp"] = min(att["hp_max"], att["hp"] * 2)
                att["dame"] = int(BASE_DAME * 1.10)
                att["crit"] = 100
                att["monkey_left"] = 120.0
            return

        if att["bom_gong_left"] > 0:
            if att["bom_gong_left"] - DT <= 0 and att["stun_left"] <= 0 and att["blind_left"] <= 0:
                bom_mult = 1.5 if (att["race"] == "XD" and build_mode == "signature_skh") else 1.3
                dmg = int(att["hp"] * bom_mult)
                apply_hit(att, dfn, dmg, piercing=False)
                if dfn["hp"] > 0:
                    att["hp"] = 0
                else:
                    att["hp"] = 1
            return

        if att["stun_left"] > 0 or att["blind_left"] > 0 or att["hold_left"] > 0:
            return

        if att["shield_cd"] <= 0 and att["shield_left"] <= 0 and att["hp"] < att["hp_max"] * 0.75:
            att["shield_left"] = 12.0
            att["shield_cd"] = 105.0
            return

        dmg_nerf = 0.75 if att["socola_left"] > 0 else 1.0
        eff_dame = int(att["dame"] * dmg_nerf)

        if att["race"] == "TD":
            if att["dctt_cd"] <= 0:
                att["is_crit_tele"] = True
                dmg = calc_skill_damage(rng, eff_dame, 100, True, att["sdcm"])
                apply_hit(att, dfn, dmg, piercing=False)
                dfn["blind_left"] = 4.0
                att["dctt_cd"] = 14.0
                att["atk_cd"] = 0.5
                return
            if att["tdhs_cd"] <= 0 and dfn["stun_left"] <= 0:
                if rng.random() > 0.35:
                    dfn["stun_left"] = 9.0
                att["tdhs_cd"] = 30.0
                att["atk_cd"] = 0.5
                return
            if att["kame_cd"] <= 0 and (att["is_crit_tele"] or dfn["stun_left"] > 0 or dfn["blind_left"] > 0):
                is_crit = att["is_crit_tele"] or (rng.random() * 100 < att["crit"])
                att["is_crit_tele"] = False
                dmg = calc_skill_damage(rng, eff_dame, 450, is_crit, att["sdcm"])
                apply_hit(att, dfn, dmg, piercing=False)
                att["kame_cd"] = 5.0
                att["atk_cd"] = 0.6
                return
            if att["atk_cd"] <= 0:
                is_crit = att["is_crit_tele"] or (rng.random() * 100 < att["crit"])
                att["is_crit_tele"] = False
                xd = 30 if build_mode == "signature_skh" else 0
                dmg = calc_skill_damage(rng, eff_dame, 220, is_crit, att["sdcm"], percent_xdame=xd)
                if att["hp"] > att["hp_max"] * 0.12:
                    att["hp"] -= int(att["hp_max"] * (0.03 if build_mode == "signature_skh" else 0.10))
                apply_hit(att, dfn, dmg, piercing=False)
                att["atk_cd"] = 0.5

        elif att["race"] == "NM":
            if att["heal_cd"] <= 0 and att["hp"] < att["hp_max"] * 0.55:
                att["hp"] = min(att["hp_max"], att["hp"] + int(att["hp_max"] * 0.80))
                att["mp"] = att["mp_max"]
                att["heal_cd"] = 44.0
                att["atk_cd"] = 0.6
                return
            if att["socola_cd"] <= 0 and dfn["socola_left"] <= 0:
                dfn["socola_left"] = 10.0
                att["socola_cd"] = 24.0
                att["atk_cd"] = 0.5
                return
            if att["laze_cd"] <= 0 and (dfn["shield_left"] > 0 or dfn["hp"] < dfn["hp_max"] * 0.70):
                dmg = int(att["mp_max"] * 1.30)
                apply_hit(att, dfn, dmg, piercing=True)
                att["mp"] = 0
                att["laze_cd"] = 300.0
                att["atk_cd"] = 3.0
                return
            if att["atk_cd"] <= 0:
                is_crit = rng.random() * 100 < att["crit"]
                if att.get("nail_bug"):
                    dmg = calc_skill_damage(rng, eff_dame, 160, is_crit, att["sdcm"],
                                            percent_xdame=80, masenko_bug_double_dip=True)
                    att["atk_cd"] = 0.35
                else:
                    dmg = calc_skill_damage(rng, eff_dame, 190, is_crit, att["sdcm"])
                    att["atk_cd"] = 0.33
                apply_hit(att, dfn, dmg, piercing=False)

        elif att["race"] == "XD":
            if not att["monkey_done"]:
                att["monkey_done"] = True
                att["monkey_cast_left"] = 1.5
                return
            if not att["whistle_done"] and att["hp"] < att["hp_max"] * 0.85:
                att["whistle_done"] = True
                att["hp_max"] = int(att["hp_max"] * 1.45)
                att["hp"] = min(att["hp_max"], int(att["hp"] * 1.5))
                att["atk_cd"] = 0.5
                return
            if (not att["bom_done"]) and att["hp"] > att["hp_max"] * 0.80 and dfn["hp"] < dfn["hp_max"] * 0.55 and dfn["shield_left"] <= 0 and mode == "open_world":
                att["bom_done"] = True
                att["bom_gong_left"] = 1.5
                return
            if att["atk_cd"] <= 0:
                is_crit = rng.random() * 100 < att["crit"]
                dmg = calc_skill_damage(rng, eff_dame, 170, is_crit, att["sdcm"])
                apply_hit(att, dfn, dmg, piercing=False)
                att["atk_cd"] = 0.5

    while a["hp"] > 0 and b["hp"] > 0 and t < max_t:
        if rng.random() < 0.5:
            step_fighter(a, b)
            if b["hp"] > 0:
                step_fighter(b, a)
        else:
            step_fighter(b, a)
            if a["hp"] > 0:
                step_fighter(a, b)
        t += DT

    if a["hp"] > 0 and b["hp"] <= 0:
        winner = "A"
    elif b["hp"] > 0 and a["hp"] <= 0:
        winner = "B"
    else:
        winner = "A" if (a["hp"] / a["hp_max"]) >= (b["hp"] / b["hp_max"]) else "B"

    return winner, t, oneshot_occurred


def run_pvp_matrix(rng: random.Random):
    races = ["TD", "NM", "XD"]
    N = 1000
    out = {}
    for build_mode in ("signature_skh", "thd_5p_meta"):
        for mode in ("open_world", "sieu_hang_2"):
            key = f"{build_mode}__{mode}"
            matrix = {}
            for ra in races:
                matrix[ra] = {}
                for rb in races:
                    wins_a = 0
                    ttks = []
                    oneshots = 0
                    for _ in range(N):
                        w, t, os_flag = simulate_pvp_match(rng, ra, rb, mode, build_mode)
                        if w == "A":
                            wins_a += 1
                        ttks.append(t)
                        if os_flag:
                            oneshots += 1
                    matrix[ra][rb] = {
                        "win_pct": round(wins_a / N * 100.0, 1),
                        "avg_ttk_s": round(statistics.mean(ttks), 2),
                        "oneshot_pct": round(oneshots / N * 100.0, 1),
                    }
            out[key] = matrix
    return out


# ==============================================================================
# 4. INTRINSIC OVERHAUL SIMULATION (Current vs Proposed 3-Tier)
# ==============================================================================
def simulate_intrinsic_impact(rng: random.Random):
    BASE_DAME = 650_000
    BASE_CRIT = 40
    BASE_SDCM = 60

    def expected_dps(skill_pct, cd, crit, sdcm, intr_dmg=0, intr_cd=0, xdame=0, double_dip=False):
        eff_cd = max(0.15, cd * (100 - intr_cd) / 100.0)
        p = skill_pct + xdame if double_dip else skill_pct
        base_hit = BASE_DAME * p / 100.0
        base_hit *= (1 + intr_dmg / 100.0)
        crit_mult = 1 + (crit / 100.0) * (1 + sdcm / 100.0)
        avg = base_hit * crit_mult * (1 + xdame / 100.0)
        return avg / eff_cd

    before = {
        "TD_Dragon_I1_avg": round(expected_dps(160, 0.5, BASE_CRIT, BASE_SDCM, intr_dmg=15) / 1e6, 2),
        "TD_Kame_I2_avg": round(expected_dps(450, 5.0, BASE_CRIT, BASE_SDCM, intr_dmg=15) / 1e6, 2),
        "TD_Dead_I23_gold": round(expected_dps(220, 0.5, BASE_CRIT, BASE_SDCM) / 1e6, 2),
        "NM_Masenko_I9_max_BUG": round(expected_dps(160, 0.7, BASE_CRIT, BASE_SDCM, intr_cd=75, xdame=105, double_dip=True) / 1e6, 2),
        "NM_LienHoan_I13_avg": round(expected_dps(190, 0.33, BASE_CRIT, BASE_SDCM, intr_dmg=15) / 1e6, 2),
        "XD_Galick_I16_avg": round(expected_dps(170, 0.5, BASE_CRIT, BASE_SDCM, intr_dmg=15) / 1e6, 2),
        "XD_Monkey_I18_avg": round(expected_dps(170, 0.5, 100, BASE_SDCM, intr_dmg=15) / 1e6, 2),
    }

    after = {
        "TD_T3_Kaioken": round(expected_dps(220, 0.5, BASE_CRIT + 15, BASE_SDCM, intr_dmg=12, xdame=30) / 1e6, 2),
        "NM_T3_Masenko_Fixed": round(expected_dps(160, 0.7, BASE_CRIT, BASE_SDCM + 10, intr_dmg=15, intr_cd=35, xdame=80, double_dip=False) / 1e6, 2),
        "NM_T3_LienHoan": round(expected_dps(190, 0.33, BASE_CRIT, BASE_SDCM, intr_dmg=18) / 1e6, 2),
        "XD_T3_Galick_Monkey": round(expected_dps(170, 0.5, 100, BASE_SDCM, intr_dmg=15) / 1e6, 2),
    }

    dead_roll_math = {
        "sql_total_rows": 208,
        "sql_unique_ids": 26,
        "duplication_factor": 8,
        "per_race_list_size": 88,
        "id0_copies_reachable": 7,
        "id0_roll_prob_pct": round(7 / 87 * 100.0, 2),
        "gold_wasted_expected_per_100_rolls_m": round(7 / 87 * 100 * 160, 1),
    }
    return {"before_dps_m": before, "after_dps_m": after, "dead_roll_math": dead_roll_math}


def main():
    rng = random.Random(SEED)
    print("Running 1/4: PvE Farming simulation...")
    pve = simulate_pve_farming(rng)
    print("Running 2/4: Endgame Bossing simulation...")
    bosses = simulate_endgame_bosses(rng)
    print("Running 3/4: PvP 1v1 Matrix (3x3 x 4 modes)...")
    pvp = run_pvp_matrix(rng)
    print("Running 4/4: Intrinsic Overhaul impact...")
    intr = simulate_intrinsic_impact(rng)

    payload = {
        "meta": {"seed": SEED, "version": "1.0", "pvp_duels_per_cell": 1000, "boss_runs_per_cell": 50},
        "pve_farming": pve,
        "endgame_bosses": bosses,
        "pvp_matrix": pvp,
        "intrinsic_overhaul": intr,
    }
    OUT_JSON.write_text(json.dumps(payload, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"Saved {OUT_JSON} ({OUT_JSON.stat().st_size} bytes)")

    print("\n=== PVE FARMING (Trung 800K) ===")
    for r in pve["Trung (800K - Cold/Mabu)"]:
        print(f"  {r['build']:34s} | kpm={r['kills_per_min']:5.1f} | dps={r['effective_dps']:10,.0f} | 1s={r['one_shot_pct']:5.1f}% | netMP/s={r['net_mp_per_s']:8,.0f} | gpm={r['gold_per_min']:10,.0f}")

    print("\n=== BOSSES (DarkKingFu, Tower F100, GogetaUIEgoBoss) ===")
    for bn in ("DarkKingFu", "Tower F100", "GogetaUIEgoBoss"):
        print(f"  [{bn}]")
        for r in bosses[bn]:
            print(f"    {r['build']:30s} | TTK={r['ttk_s']:6.1f}s | DPS={r['dps_m']:5.2f}M | cap={r['capped_pct']:5.1f}% | vsTHD={r['vs_best_thd_pct']:+6.1f}%")

    print("\n=== PVP MATRICES (Win % of row vs col) ===")
    for k, m in pvp.items():
        print(f"  [{k}]")
        for ra in ("TD", "NM", "XD"):
            vals = " | ".join(f"{rb}:{m[ra][rb]['win_pct']:5.1f}%({m[ra][rb]['avg_ttk_s']:4.1f}s,OS={m[ra][rb]['oneshot_pct']:4.1f}%)" for rb in ("TD", "NM", "XD"))
            print(f"    {ra} -> {vals}")

    print("\n=== INTRINSIC OVERHAUL ===")
    print("  Before:", intr["before_dps_m"])
    print("  After :", intr["after_dps_m"])
    print("  Dead  :", intr["dead_roll_math"])


if __name__ == "__main__":
    main()
