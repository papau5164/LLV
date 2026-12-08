# -*- coding: utf-8 -*-
"""從 base_vocabulary_v2.csv 產生 LLV 的 SeedWords.kt（602 單字＋10 內建標籤）。"""
import csv
import os

BASE = os.path.dirname(os.path.abspath(__file__))
CSV = os.path.join(BASE, "base_vocabulary_v2.csv")
OUT = os.path.join(BASE, "..", "app", "src", "main", "java", "com", "llv", "app", "data", "SeedWords.kt")

TAG_ZH = {
    "Numbers and Units": "數字與單位",
    "Color": "顏色",
    "Daily Expressions": "日常用語",
    "Time, Dates, and Months": "時間、日期與月份",
    "Travel": "旅遊",
    "Body Parts": "身體部位",
    "Animals": "動物",
    "Plants": "植物",
    "Food": "食物",
    "Daily Items": "日常用品",
}
TAG_JA = {
    "Numbers and Units": "数字と単位",
    "Color": "色",
    "Daily Expressions": "日常表現",
    "Time, Dates, and Months": "時間・日付・月",
    "Travel": "旅行",
    "Body Parts": "身体部位",
    "Animals": "動物",
    "Plants": "植物",
    "Food": "食べ物",
    "Daily Items": "日用品",
}
TAG_SC = {
    "Numbers and Units": "数字与单位",
    "Color": "颜色",
    "Daily Expressions": "日常用语",
    "Time, Dates, and Months": "时间、日期与月份",
    "Travel": "旅游",
    "Body Parts": "身体部位",
    "Animals": "动物",
    "Plants": "植物",
    "Food": "食物",
    "Daily Items": "日常用品",
}

with open(CSV, encoding="utf-8-sig", newline="") as f:
    rows = list(csv.reader(f))[1:]

# 正規化標籤名稱（壓縮多餘空白，修掉 "Daily  Items" 雙空格筆誤）
import re
rows = [r[:1] + [re.sub(r"\s+", " ", r[1]).strip()] + r[2:] for r in rows]

# 依 CSV 出現順序分配標籤 id（1 起）
tag_order: list[str] = []
for r in rows:
    if r[1] not in tag_order:
        tag_order.append(r[1])
tag_id = {t: i + 1 for i, t in enumerate(tag_order)}

def kt(s: str) -> str:
    return s.replace("\\", "\\\\").replace('"', '\\"').replace("$", "\\$")

lines: list[str] = []
cur_tag = None
for r in rows:
    line_no, tag, en, en_kk, ja, ja_kana, zh, zhuyin, sc, pinyin = r
    if tag != cur_tag:
        cur_tag = tag
        block = [x for x in rows if x[1] == tag]
        ids = [int(x[0]) for x in block]
        lines.append(f"        // ---- {tag} {TAG_ZH[tag]}（id {min(ids)}~{max(ids)}，{len(block)} 筆）----")
    lines.append(
        f'        w({line_no}, {tag_id[tag]}L, "{kt(en)}", "{kt(en_kk)}", '
        f'"{kt(ja)}", "{kt(ja_kana)}", "{kt(zh)}", "{kt(zhuyin)}", "{kt(sc)}", "{kt(pinyin)}"),'
    )
# 最後一行去掉逗號
lines[-1] = lines[-1].rstrip(",")

tag_blocks = []
for t in tag_order:
    tag_blocks.append(f"""        Tag(
            id = {tag_id[t]}L,
            names = mapOf(
                Lang.EN to "{kt(t)}",
                Lang.JA to "{kt(TAG_JA[t])}",
                Lang.ZH to "{kt(TAG_ZH[t])}",
                Lang.ZH_HANS to "{kt(TAG_SC[t])}"
            ),
            builtIn = true
        )""")

tag_join = ",\n"
content = f"""package com.llv.app.data

/**
 * 內建種子單字：base_vocabulary_v2.csv（多方審查版），共 {len(rows)} 筆單字/句型。
 * {len(tag_order)} 個內建標籤（id 1~{len(tag_order)}）：""" + "、".join(f"{TAG_ZH[t]}({sum(1 for r in rows if r[1]==t)})" for t in tag_order) + f"""。
 * 單字 id＝CSV 列號（{rows[0][0]}~{rows[-1][0]}）。
 * 每種語言一個 WordForm(文字, 讀音)：英文附 KK 音標、日文附平假名、繁中附注音、簡中附拼音。
 */
object SeedWords {{

    private fun w(
        id: Long, tag: Long,
        en: String, enReading: String,
        ja: String, jaReading: String,
        zh: String, zhReading: String,
        sc: String, scReading: String
    ) = Word(
        id,
        mapOf(
            Lang.EN to WordForm(en, enReading),
            Lang.JA to WordForm(ja, jaReading),
            Lang.ZH to WordForm(zh, zhReading),
            Lang.ZH_HANS to WordForm(sc, scReading)
        ),
        tags = setOf(tag)
    )

    fun list(): List<Word> = listOf(
{chr(10).join(lines)}
    )
}}

/** 內建標籤：各大類別（多語系名稱）。 */
object SeedTags {{
    fun builtIn(): List<Tag> = listOf(
{tag_join.join(tag_blocks)}
    )
}}
"""

with open(OUT, "w", encoding="utf-8", newline="\n") as f:
    f.write(content)

print("已寫入", OUT)
print("標籤分配:")
for t in tag_order:
    block = [r for r in rows if r[1] == t]
    ids = [int(r[0]) for r in block]
    print(f"  {tag_id[t]}: {t} ({TAG_ZH[t]}) — {len(block)} 筆, id {min(ids)}~{max(ids)}")
print(f"總計 {len(rows)} 筆")
