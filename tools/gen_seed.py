# -*- coding: utf-8 -*-
"""從 base_vocabulary_v2.csv（單字）與 tags.csv（標籤名稱）產生內建種子 app/src/main/assets/seed.json。

新增語言：兩個 CSV 各加欄位、在 LANGS 加一行、SEED_VERSION 加 1（見 docs/新增語言.md）。
"""
import csv
import json
import os
import re

BASE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(BASE, "..", "app", "src", "main", "assets", "seed.json")

# 種子資料版本：內容有變動（新增/修改/刪除單字、標籤或語言）時遞增。
# App 偵測到版本變更時做「合併式升級」：使用者自建、編輯過的單字與答題統計一律保留。
# 第 5 版之後若「修改」既有語言的內容，要同時調整 SeedMerger.SAME_CONTENT_SINCE。
SEED_VERSION = 6

# 語言代碼（與 Lang.code 相同）, 單字欄, 讀音欄
LANGS = [
    ("en", "en", "en_KK"),
    ("ja", "ja", "ja_hiragana"),
    ("zh", "zh_TW", "zh_zhuyin"),
    ("zh-Hans", "zh_CN", "zh_CN_pinyin"),
    ("ko", "ko", "ko_romanization"),
]


def read(name):
    with open(os.path.join(BASE, name), encoding="utf-8-sig", newline="") as f:
        return list(csv.DictReader(f))


rows = read("base_vocabulary_v2.csv")
tag_names = {t["en"]: t for t in read("tags.csv")}

# 依單字出現順序分配標籤 id（1 起）；名稱壓縮多餘空白，修掉 "Daily  Items" 雙空格筆誤
tag_id: dict[str, int] = {}
for r in rows:
    r["tag"] = re.sub(r"\s+", " ", r["tag"]).strip()
    tag_id.setdefault(r["tag"], len(tag_id) + 1)

words = [
    {
        "id": int(r["no"]),
        "tags": [tag_id[r["tag"]]],
        "forms": {code: {"text": r[text], "reading": r[reading]} for code, text, reading in LANGS},
    }
    for r in rows
]
tags = [
    {"id": i, "names": {code: tag_names[t][code] for code, _, _ in LANGS}, "builtIn": True}
    for t, i in tag_id.items()
]

with open(OUT, "w", encoding="utf-8", newline="\n") as f:
    json.dump({"seedVersion": SEED_VERSION, "tags": tags, "words": words},
              f, ensure_ascii=False, separators=(",", ":"))
print(f"已寫入 {OUT}：{len(words)} 個單字、{len(tags)} 個標籤、{len(LANGS)} 種語言")
