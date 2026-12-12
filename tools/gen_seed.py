# -*- coding: utf-8 -*-
"""從 base_vocabulary_v2.csv 產生 LLV 的內建種子資料 app/src/main/assets/seed.json（單字＋內建標籤）。"""
import csv
import json
import os

BASE = os.path.dirname(os.path.abspath(__file__))
CSV = os.path.join(BASE, "base_vocabulary_v2.csv")
OUT = os.path.join(BASE, "..", "app", "src", "main", "assets", "seed.json")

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

# 種子資料版本：內容有變動（新增/修改/刪除單字或標籤）時遞增。
# App 偵測到版本變更時做「合併式升級」：未被使用者編輯/刪除的內建單字以新種子覆蓋，
# 使用者自建單字、編輯過的內建單字與答題統計一律保留。
SEED_VERSION = 5

LANG_COLS = [("en", 2, 3), ("ja", 4, 5), ("zh", 6, 7), ("zh-Hans", 8, 9)]

words = []
for r in rows:
    words.append({
        "id": int(r[0]),
        "tags": [tag_id[r[1]]],
        "forms": {code: {"text": r[ti], "reading": r[ri]} for code, ti, ri in LANG_COLS},
    })

tags = [
    {
        "id": tag_id[t],
        "names": {"en": t, "ja": TAG_JA[t], "zh": TAG_ZH[t], "zh-Hans": TAG_SC[t]},
        "builtIn": True,
    }
    for t in tag_order
]

os.makedirs(os.path.dirname(OUT), exist_ok=True)
with open(OUT, "w", encoding="utf-8", newline="\n") as f:
    json.dump({"seedVersion": SEED_VERSION, "tags": tags, "words": words},
              f, ensure_ascii=False, separators=(",", ":"))

print("已寫入", OUT)
print("標籤分配:")
for t in tag_order:
    block = [r for r in rows if r[1] == t]
    ids = [int(r[0]) for r in block]
    print(f"  {tag_id[t]}: {t} ({TAG_ZH[t]}) — {len(block)} 筆, id {min(ids)}~{max(ids)}")
print(f"總計 {len(rows)} 筆")
