#!/usr/bin/env python3
"""
EchoUI - pembuat efek suara original.

Semua suara disintesis dari nol (sine, noise, filter, envelope), tanpa sample dari pihak lain.
Hasil: file .ogg (Vorbis, mono) + sounds.json di src/main/resources/assets/echoui/

Kebutuhan: python3, numpy, scipy, ffmpeg (dengan libvorbis)
Pakai    : python3 tools/generate_sounds.py
"""
import json
import os
import subprocess
import tempfile
import zlib

import numpy as np
from scipy.io import wavfile
from scipy.signal import butter, sosfilt

SR = 44100
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "echoui")


# ---------------------------------------------------------------- DSP kecil
def tarr(dur):
    return np.arange(int(SR * dur)) / SR


def env_exp(n, tau, attack=0.003):
    t = np.arange(n) / SR
    e = np.exp(-t / tau)
    if attack > 0:
        e *= np.minimum(1.0, t / attack)
    return e


def tone(f, dur, tau, harm=(1.0,), attack=0.003):
    t = tarr(dur)
    sig = np.zeros_like(t)
    for k, h in enumerate(harm):
        sig += h * np.sin(2 * np.pi * f * (k + 1) * t)
    return sig * env_exp(len(t), tau, attack)


def sweep(f0, f1, dur, tau, attack=0.002):
    t = tarr(dur)
    freq = f0 + (f1 - f0) * (t / dur)
    phase = 2 * np.pi * np.cumsum(freq) / SR
    return np.sin(phase) * env_exp(len(t), tau, attack)


def noise(dur, rng):
    return rng.uniform(-1, 1, int(SR * dur))


def lp(x, fc, order=2):
    return sosfilt(butter(order, min(fc, SR / 2 - 100) / (SR / 2), "low", output="sos"), x)


def hp(x, fc, order=2):
    return sosfilt(butter(order, fc / (SR / 2), "high", output="sos"), x)


def bp(x, lo, hi):
    return hp(lp(x, hi), lo)


def whoosh(dur, lo, hi, rng, rising=True):
    n = noise(dur, rng)
    n = bp(n, lo, hi)
    t = np.linspace(0, 1, len(n))
    shape = np.sin(np.pi * (t ** 0.7 if rising else (1 - t) ** 0.7)) ** 2
    return n * shape


def click(rng, ms=5, fc=3500):
    n = hp(noise(ms / 1000.0 * 3, rng), fc)
    return n * env_exp(len(n), ms / 1000.0 / 2.5, 0.0003)


def mix(length, parts):
    out = np.zeros(int(SR * length))
    for sig, at, gain in parts:
        i = int(at * SR)
        e = min(len(out), i + len(sig))
        if i < len(out):
            out[i:e] += sig[: e - i] * gain
    return out


def fade(x, ms):
    n = min(len(x) // 2, int(SR * ms / 1000.0))
    if n > 0:
        r = np.linspace(0, 1, n)
        x[:n] *= r
        x[-n:] *= r[::-1]
    return x


# ---------------------------------------------------------------- resep suara
# tiap fungsi: (fm, rng, v) -> array float. fm = pengali frekuensi, v = nomor variasi (0/1)

def inventory_open(fm, rng, v):
    return mix(0.32, [(whoosh(0.2, 700, 3500, rng), 0, 0.35),
                      (tone(520 * fm, 0.22, 0.07, (1, .3)), 0.0, 0.6),
                      (tone(780 * fm, 0.2, 0.08, (1, .25)), 0.06, 0.5)])


def inventory_close(fm, rng, v):
    return mix(0.32, [(whoosh(0.2, 500, 2500, rng, False), 0, 0.35),
                      (tone(700 * fm, 0.2, 0.07, (1, .3)), 0.0, 0.55),
                      (tone(450 * fm, 0.22, 0.09, (1, .25)), 0.06, 0.55)])


def inventory_pickup(fm, rng, v):
    return mix(0.18, [(tone(660 * fm, 0.14, 0.04, (1, .4, .15)), 0, 0.7),
                      (sweep(500 * fm, 900 * fm, 0.06, 0.03), 0, 0.3),
                      (click(rng), 0, 0.5)])


def inventory_place(fm, rng, v):
    return mix(0.18, [(sweep(320 * fm, 200 * fm, 0.12, 0.045), 0, 0.9),
                      (lp(click(rng, 6), 2500), 0, 0.8)])


def inventory_swap(fm, rng, v):
    return mix(0.22, [(tone(520 * fm, 0.1, 0.03, (1, .3)), 0, 0.7),
                      (tone(700 * fm, 0.12, 0.035, (1, .3)), 0.07, 0.7),
                      (click(rng), 0, 0.3)])


def inventory_drop(fm, rng, v):
    return mix(0.34, [(whoosh(0.18, 400, 2200, rng, False), 0, 0.45),
                      (sweep(220 * fm, 90 * fm, 0.2, 0.07), 0.08, 0.8)])


def inventory_hotbar(fm, rng, v):
    return mix(0.08, [(tone(1250 * fm, 0.05, 0.012, (1, .4)), 0, 0.7), (click(rng, 3, 5000), 0, 0.4)])


def gui_open(fm, rng, v):
    return mix(0.45, [(tone(440 * fm, 0.3, 0.1, (1, .3, .1)), 0, 0.7),
                      (tone(660 * fm, 0.32, 0.12, (1, .3, .1)), 0.08, 0.6)])


def gui_close(fm, rng, v):
    return mix(0.45, [(tone(660 * fm, 0.3, 0.1, (1, .3, .1)), 0, 0.6),
                      (tone(440 * fm, 0.32, 0.12, (1, .3, .1)), 0.08, 0.7)])


def gui_slider(fm, rng, v):
    return tone(900 * fm, 0.06, 0.014, (1, .5, .3))


def gui_toast(fm, rng, v):
    partials = [(1.0, 1.0), (2.76, 0.5), (5.4, 0.25), (8.9, 0.12)]
    sig = np.zeros(int(SR * 0.9))
    t = tarr(0.9)
    for ratio, g in partials:
        sig += g * np.sin(2 * np.pi * 880 * fm * ratio * t) * np.exp(-t / (0.35 / (1 + 0.3 * (ratio - 1) / 8)))
    return sig


def gui_chat(fm, rng, v):
    return mix(0.14, [(sweep(420 * fm, 900 * fm, 0.09, 0.03), 0, 0.9)])


def gui_select(fm, rng, v):
    return mix(0.3, [(tone(523 * fm, 0.2, 0.06, (1, .5, .2)), 0, 0.8),
                     (tone(1046 * fm, 0.12, 0.03), 0, 0.3)])


def button_click(fm, rng, v):
    return mix(0.1, [(click(rng), 0, 0.8), (tone(1000 * fm, 0.06, 0.012, (1, .3)), 0, 0.6)])


def button_hover(fm, rng, v):
    return tone(1800 * fm, 0.05, 0.008) * 0.6


def button_back(fm, rng, v):
    return mix(0.14, [(tone(520 * fm, 0.1, 0.03, (1, .3)), 0, 0.6),
                      (sweep(180 * fm, 100 * fm, 0.08, 0.03), 0, 0.7),
                      (click(rng, 5, 2500), 0, 0.4)])


def button_confirm(fm, rng, v):
    return mix(0.28, [(tone(660 * fm, 0.1, 0.035, (1, .3)), 0, 0.7),
                      (tone(990 * fm, 0.16, 0.05, (1, .3)), 0.07, 0.7)])


def button_toggle_on(fm, rng, v):
    return mix(0.14, [(sweep(480 * fm, 900 * fm, 0.09, 0.05), 0, 0.9), (click(rng, 3), 0, 0.3)])


def button_toggle_off(fm, rng, v):
    return mix(0.14, [(sweep(900 * fm, 450 * fm, 0.09, 0.05), 0, 0.9), (click(rng, 3), 0, 0.3)])


def item_pickup(fm, rng, v):
    return mix(0.16, [(sweep(700 * fm, 1400 * fm, 0.1, 0.04), 0, 0.8),
                      (tone(2000 * fm, 0.06, 0.015), 0.03, 0.3)])


def item_xp(fm, rng, v):
    return mix(0.32, [(tone(1200 * fm, 0.15, 0.04), 0, 0.6),
                      (tone(1500 * fm, 0.15, 0.04), 0.045, 0.6),
                      (tone(1800 * fm, 0.2, 0.06), 0.09, 0.6)])


def item_break(fm, rng, v):
    return mix(0.4, [(lp(noise(0.3, rng), 3500) * env_exp(int(SR * 0.3), 0.07, 0.001), 0, 0.9),
                     (sweep(220 * fm, 80 * fm, 0.25, 0.1), 0, 0.7),
                     (click(rng, 8, 2000), 0, 0.8)])


def item_equip(fm, rng, v):
    return mix(0.28, [(whoosh(0.12, 1500, 6000, rng), 0, 0.5),
                      (tone(1400 * fm, 0.15, 0.04, (1, .6, .4)), 0.06, 0.35),
                      (click(rng, 4, 3000), 0.04, 0.4)])


def item_craft(fm, rng, v):
    return mix(0.28, [(sweep(340 * fm, 260 * fm, 0.08, 0.025), 0, 0.8), (click(rng, 5, 2500), 0, 0.5),
                      (sweep(400 * fm, 300 * fm, 0.08, 0.025), 0.11, 0.8), (click(rng, 5, 2500), 0.11, 0.5)])


def item_levelup(fm, rng, v):
    notes = [523, 659, 784, 1047]
    return mix(0.7, [(tone(f * fm, 0.3, 0.09, (1, .3, .1)), i * 0.07, 0.6) for i, f in enumerate(notes)])


def combat_hit(fm, rng, v):
    return mix(0.22, [(sweep(160 * fm, 55 * fm, 0.15, 0.05), 0, 0.95),
                      (lp(noise(0.1, rng), 2500) * env_exp(int(SR * 0.1), 0.025, 0.001), 0, 0.8)])


def combat_crit(fm, rng, v):
    base = combat_hit(fm, rng, v)
    return mix(0.5, [(base, 0, 0.9),
                     (tone(2200 * fm, 0.35, 0.1, (1, .5)), 0.02, 0.35),
                     (hp(noise(0.05, rng), 4000) * env_exp(int(SR * 0.05), 0.015), 0, 0.4)])


def combat_hurt(fm, rng, v):
    low = sweep(240 * fm, 110 * fm, 0.2, 0.07)
    low2 = sweep(480 * fm, 220 * fm, 0.2, 0.05)
    return mix(0.32, [(low, 0, 0.7), (low2, 0, 0.25),
                      (lp(noise(0.2, rng), 1200) * env_exp(int(SR * 0.2), 0.08, 0.001), 0, 0.5)])


def combat_low_health(fm, rng, v):
    return mix(0.5, [(sweep(70 * fm, 45 * fm, 0.14, 0.05), 0, 0.95), (sweep(65 * fm, 42 * fm, 0.14, 0.05), 0.2, 0.7)])


def env_cave(fm, rng, v):
    n = int(SR * 3.6)
    t = tarr(3.6)
    swell = np.sin(np.pi * t / 3.6) ** 2
    drone = lp(noise(3.6, rng), 220) * 1.0 + np.sin(2 * np.pi * 55 * fm * t) * 0.4
    sig = drone * swell * 0.7
    at = 1.5 + 0.7 * v
    drip = sweep(1900 * fm, 1100 * fm, 0.08, 0.03)
    for k, g in enumerate([0.55, 0.3, 0.15]):
        i = int((at + k * 0.13) * SR)
        sig[i:i + len(drip)] += drip * g
    return sig


def env_underwater(fm, rng, v):
    t = tarr(3.0)
    swell = np.sin(np.pi * t / 3.0) ** 2
    sig = lp(noise(3.0, rng), 450) * swell * 1.2
    for _ in range(6):
        at = rng.uniform(0.2, 2.5)
        b = sweep(rng.uniform(300, 500) * fm, rng.uniform(700, 1000) * fm, 0.07, 0.03)
        i = int(at * SR)
        sig[i:i + len(b)] += b * rng.uniform(0.25, 0.5)
    return sig


def env_wind(fm, rng, v):
    t = tarr(3.8)
    band = bp(noise(3.8, rng), 200 * fm, 900 * fm)
    lfo = 0.55 + 0.45 * np.sin(2 * np.pi * 0.35 * t + v) * np.sin(2 * np.pi * 0.17 * t + 1.3 * v)
    return band * lfo * np.sin(np.pi * t / 3.8) ** 1.5


def env_night(fm, rng, v):
    t = tarr(3.0)
    sig = np.zeros_like(t)
    starts = [0.2, 1.1, 2.0] if v == 0 else [0.4, 1.3, 2.2]
    for s in starts:
        for k in range(3):
            i = int((s + k * 0.085) * SR)
            n = int(SR * 0.06)
            tt = np.arange(n) / SR
            chirp = np.sin(2 * np.pi * 4300 * fm * tt) * (0.5 + 0.5 * np.sin(2 * np.pi * 45 * tt)) * np.sin(np.pi * tt / 0.06)
            sig[i:i + n] += chirp * 0.7
    return sig * np.sin(np.pi * t / 3.0) ** 0.5


def clink(f, tau=0.05):
    """Dentingan logam: tiga parsial tidak harmonis dengan peluruhan cepat."""
    t = tarr(tau * 6)
    sig = np.zeros_like(t)
    for ratio, g in ((1.0, 1.0), (2.76, 0.55), (5.4, 0.3)):
        sig += g * np.sin(2 * np.pi * f * ratio * t)
    return sig * np.exp(-t / tau)


# ---- armor
def armor_leather(fm, rng, v):
    return mix(0.36, [(whoosh(0.2, 600, 4500, rng), 0, 0.45),
                      (lp(noise(0.12, rng), 1400) * env_exp(int(SR * 0.12), 0.04, 0.002), 0.05, 0.5),
                      (sweep(150 * fm, 95 * fm, 0.09, 0.03), 0.07, 0.4)])


def armor_chain(fm, rng, v):
    parts = [(whoosh(0.15, 1500, 6000, rng), 0, 0.25)]
    for i, at in enumerate((0.0, 0.03, 0.065, 0.1, 0.14)):
        parts.append((clink((2800 + 600 * rng.random()) * fm, 0.03), at, 0.5 - i * 0.05))
    return mix(0.45, parts)


def armor_iron(fm, rng, v):
    return mix(0.42, [(clink(1500 * fm, 0.04), 0, 0.8), (clink(2300 * fm, 0.03), 0.012, 0.5),
                      (sweep(200 * fm, 120 * fm, 0.1, 0.04), 0, 0.7), (click(rng, 6, 2500), 0, 0.5)])


def armor_gold(fm, rng, v):
    return mix(0.6, [(clink(2400 * fm, 0.12), 0, 0.7), (clink(3100 * fm, 0.1), 0.04, 0.5),
                     (sweep(300 * fm, 200 * fm, 0.08, 0.03), 0, 0.3), (whoosh(0.12, 1000, 5000, rng), 0, 0.2)])


def armor_diamond(fm, rng, v):
    t = tarr(0.8)
    sig = np.zeros_like(t)
    for ratio, g in ((1, 1.0), (2, 0.6), (3, 0.4), (4.5, 0.25)):
        sig += g * np.sin(2 * np.pi * 1800 * fm * ratio * t) * np.exp(-t / (0.4 / (1 + 0.2 * (ratio - 1))))
    sig *= np.minimum(1.0, t / 0.002)
    return mix(0.85, [(sig, 0, 0.8), (click(rng, 3, 5000), 0, 0.4)])


def armor_netherite(fm, rng, v):
    return mix(0.6, [(sweep(110 * fm, 60 * fm, 0.22, 0.09), 0, 1.0),
                     (lp(noise(0.2, rng), 800) * env_exp(int(SR * 0.2), 0.06, 0.002), 0, 0.6),
                     (clink(900 * fm, 0.06), 0.01, 0.4)])


def armor_turtle(fm, rng, v):
    return mix(0.4, [(sweep(280 * fm, 180 * fm, 0.1, 0.05), 0, 0.9),
                     (sweep(420 * fm, 280 * fm, 0.08, 0.04), 0.1, 0.6), (click(rng, 4, 2000), 0, 0.3)])


def armor_elytra(fm, rng, v):
    t = tarr(0.2)
    am = 0.6 + 0.4 * np.sin(2 * np.pi * 22 * t)
    return mix(0.55, [(whoosh(0.2, 500, 3500, rng) * am, 0, 0.6), (whoosh(0.2, 600, 4000, rng) * am, 0.22, 0.5)])


def armor_shield_block(fm, rng, v):
    return mix(0.32, [(sweep(260 * fm, 120 * fm, 0.1, 0.04), 0, 0.9), (click(rng, 6, 2500), 0, 0.7),
                      (clink(1200 * fm, 0.04), 0, 0.5)])


# ---- tools
def tool_axe_strip(fm, rng, v):
    return mix(0.3, [(sweep(300 * fm, 180 * fm, 0.07, 0.03), 0, 0.9),
                     (lp(noise(0.08, rng), 2200) * env_exp(int(SR * 0.08), 0.03, 0.001), 0, 0.6),
                     (hp(noise(0.03, rng), 3500) * env_exp(int(SR * 0.03), 0.01, 0.0005), 0.02, 0.5)])


def tool_shovel(fm, rng, v):
    return mix(0.45, [(whoosh(0.3, 400, 2600, rng), 0, 0.7),
                      (lp(noise(0.1, rng), 1800) * env_exp(int(SR * 0.1), 0.04, 0.002), 0.2, 0.5),
                      (sweep(180 * fm, 110 * fm, 0.08, 0.04), 0.22, 0.4)])


def tool_hoe(fm, rng, v):
    return mix(0.32, [(sweep(200 * fm, 120 * fm, 0.1, 0.05), 0, 0.9),
                      (bp(noise(0.15, rng), 400, 1800) * env_exp(int(SR * 0.15), 0.07, 0.002), 0, 0.5)])


def tool_sweep(fm, rng, v):
    return mix(0.4, [(whoosh(0.22, 2000, 9000, rng, False), 0, 0.8), (tone(2600 * fm, 0.2, 0.05, (1, .3)), 0.04, 0.2)])


def tool_bow(fm, rng, v):
    return mix(0.45, [(tone(160 * fm, 0.3, 0.08, (1, .6, .4, .3)), 0, 0.8),
                      (whoosh(0.12, 2000, 7000, rng), 0.02, 0.4), (sweep(300 * fm, 170 * fm, 0.15, 0.06), 0, 0.4)])


def tool_crossbow(fm, rng, v):
    return mix(0.35, [(click(rng, 6, 3500), 0, 0.8), (tone(300 * fm, 0.15, 0.04, (1, .5)), 0.01, 0.6),
                      (sweep(500 * fm, 250 * fm, 0.1, 0.04), 0.01, 0.4)])


def tool_trident(fm, rng, v):
    return mix(0.65, [(whoosh(0.35, 600, 4000, rng, False), 0, 0.7), (sweep(400 * fm, 150 * fm, 0.3, 0.12), 0, 0.4)])


def tool_bucket_fill(fm, rng, v):
    n = int(SR * 0.4)
    swell = np.sin(np.pi * np.linspace(0, 1, n)) ** 2
    parts = [(bp(noise(0.4, rng), 300, 1500) * swell, 0, 0.6)]
    for i in range(4):
        parts.append((sweep(250 * fm + i * 60, 520 * fm + i * 80, 0.08, 0.035), i * 0.07, 0.5))
    return mix(0.5, parts)


def tool_bucket_empty(fm, rng, v):
    parts = [(lp(noise(0.4, rng), 1200) * env_exp(int(SR * 0.4), 0.15, 0.01), 0, 0.7)]
    for i in range(3):
        parts.append((sweep(520 * fm - i * 60, 260 * fm, 0.09, 0.04), 0.05 + i * 0.08, 0.5))
    return mix(0.55, parts)


def tool_flint_steel(fm, rng, v):
    strike = bp(noise(0.07, rng), 3000, 9000) * env_exp(int(SR * 0.07), 0.025, 0.001)
    strike2 = bp(noise(0.07, rng), 3000, 9000) * env_exp(int(SR * 0.07), 0.025, 0.001)
    return mix(0.35, [(strike, 0, 0.7), (strike2, 0.1, 0.7), (click(rng, 3, 4000), 0, 0.4),
                      (tone(3500 * fm, 0.05, 0.01), 0.1, 0.3)])



# (kunci event, fungsi, target puncak)
SOUNDS = [
    ("inventory.open", inventory_open, 0.9), ("inventory.close", inventory_close, 0.9),
    ("inventory.pickup", inventory_pickup, 0.9), ("inventory.place", inventory_place, 0.9),
    ("inventory.swap", inventory_swap, 0.9), ("inventory.drop", inventory_drop, 0.9),
    ("inventory.hotbar", inventory_hotbar, 0.8),
    ("gui.open", gui_open, 0.85), ("gui.close", gui_close, 0.85), ("gui.slider", gui_slider, 0.7),
    ("gui.toast", gui_toast, 0.85), ("gui.chat", gui_chat, 0.8), ("gui.select", gui_select, 0.85),
    ("button.click", button_click, 0.9), ("button.hover", button_hover, 0.6),
    ("button.back", button_back, 0.9), ("button.confirm", button_confirm, 0.9),
    ("button.toggle_on", button_toggle_on, 0.85), ("button.toggle_off", button_toggle_off, 0.85),
    ("item.pickup", item_pickup, 0.85), ("item.xp", item_xp, 0.8), ("item.break", item_break, 0.95),
    ("item.equip", item_equip, 0.85), ("item.craft", item_craft, 0.9), ("item.levelup", item_levelup, 0.85),
    ("combat.hit", combat_hit, 0.95), ("combat.crit", combat_crit, 0.95), ("combat.hurt", combat_hurt, 0.95),
    ("combat.low_health", combat_low_health, 0.9),
    ("env.cave", env_cave, 0.7), ("env.underwater", env_underwater, 0.7),
    ("env.wind", env_wind, 0.7), ("env.night", env_night, 0.6),
    ("armor.leather", armor_leather, 0.85), ("armor.chain", armor_chain, 0.85),
    ("armor.iron", armor_iron, 0.9), ("armor.gold", armor_gold, 0.85),
    ("armor.diamond", armor_diamond, 0.85), ("armor.netherite", armor_netherite, 0.95),
    ("armor.turtle", armor_turtle, 0.9), ("armor.elytra", armor_elytra, 0.8),
    ("armor.shield_block", armor_shield_block, 0.95),
    ("tool.axe_strip", tool_axe_strip, 0.9), ("tool.shovel", tool_shovel, 0.85),
    ("tool.hoe", tool_hoe, 0.85), ("tool.sweep", tool_sweep, 0.8),
    ("tool.bow", tool_bow, 0.9), ("tool.crossbow", tool_crossbow, 0.9),
    ("tool.trident", tool_trident, 0.85), ("tool.bucket_fill", tool_bucket_fill, 0.85),
    ("tool.bucket_empty", tool_bucket_empty, 0.85), ("tool.flint_steel", tool_flint_steel, 0.85),
]


def render(key, fn, peak, v):
    seed = zlib.crc32(("%s#%d" % (key, v)).encode())
    rng = np.random.default_rng(seed)
    fm = 1.0 + (0.0 if v == 0 else 0.07)
    x = fn(fm, rng, v)
    x = x - np.mean(x)
    m = np.max(np.abs(x))
    if m > 0:
        x = x / m * peak
    return fade(x, 12 if key.startswith("env.") else 1.5)


def main():
    sounds_root = os.path.join(OUT, "sounds")
    events = {}
    with tempfile.TemporaryDirectory() as tmp:
        for key, fn, peak in SOUNDS:
            prefix, name = key.split(".", 1)
            os.makedirs(os.path.join(sounds_root, prefix), exist_ok=True)
            refs = []
            for v in (0, 1):
                x = render(key, fn, peak, v)
                wav = os.path.join(tmp, "%s_%d.wav" % (key, v))
                wavfile.write(wav, SR, (x * 32767).astype(np.int16))
                out = os.path.join(sounds_root, prefix, "%s_%d.ogg" % (name, v + 1))
                subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, "-ac", "1",
                                "-c:a", "libvorbis", "-q:a", "4", out], check=True)
                refs.append("echoui:%s/%s_%d" % (prefix, name, v + 1))
            events[key] = {"sounds": refs}
    with open(os.path.join(OUT, "sounds.json"), "w", encoding="utf-8") as f:
        json.dump(events, f, indent=2)
    print("selesai: %d event, %d file ogg" % (len(events), len(events) * 2))


if __name__ == "__main__":
    main()
