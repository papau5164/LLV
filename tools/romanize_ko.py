# -*- coding: utf-8 -*-
"""韓文 → 羅馬拼音（韓國「國語羅馬字標記法」）：處理連音、鼻音化、流音化、ㅎ 與顎化。"""

INI = "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ"
VOW = "a ae ya yae eo e yeo ye o wa wae oe yo u wo we wi yu eu ui i".split()
FIN = " ㄱㄲㄳㄴㄵㄶㄷㄹㄺㄻㄼㄽㄾㄿㅀㅁㅂㅄㅅㅆㅇㅈㅊㅋㅌㅍㅎ"
INI_R = dict(zip(INI, "g kk n d tt r m b pp s ss".split() + [""] + "j jj ch k t p h".split()))
FIN_R = {" ": "", "ㄱ": "k", "ㄴ": "n", "ㄷ": "t", "ㄹ": "l", "ㅁ": "m", "ㅂ": "p", "ㅇ": "ng"}
SPLIT = {"ㄳ": "ㄱㅅ", "ㄵ": "ㄴㅈ", "ㄶ": "ㄴㅎ", "ㄺ": "ㄹㄱ", "ㄻ": "ㄹㅁ", "ㄼ": "ㄹㅂ",
         "ㄽ": "ㄹㅅ", "ㄾ": "ㄹㅌ", "ㄿ": "ㄹㅍ", "ㅀ": "ㄹㅎ", "ㅄ": "ㅂㅅ"}
NEUTRAL = {**{c: "ㄱ" for c in "ㄱㄲㅋㄳㄺ"}, **{c: "ㄷ" for c in "ㄷㅅㅆㅈㅊㅌㅎ"}, **{c: "ㅂ" for c in "ㅂㅍㅄㄿ"},
           **{c: "ㄴ" for c in "ㄴㄵㄶ"}, **{c: "ㄹ" for c in "ㄹㄼㄽㄾㅀ"}, "ㄻ": "ㅁ", "ㅁ": "ㅁ", "ㅇ": "ㅇ", " ": " "}
NASAL = {"ㄱ": "ㅇ", "ㄷ": "ㄴ", "ㅂ": "ㅁ"}
ASPIRATE = {"ㄱ": "ㅋ", "ㄷ": "ㅌ", "ㅈ": "ㅊ"}
# 複合詞插入 ㄴ 音，規則推不出來
EXCEPTIONS = {"꽃잎": "kkonnip"}


def _word(w: str) -> str:
    if w in EXCEPTIONS:
        return EXCEPTIONS[w]
    syl = []
    for ch in w:
        i = ord(ch) - 0xAC00
        syl.append([INI[i // 588], VOW[i % 588 // 28], FIN[i % 28]])
    for a, b in zip(syl, syl[1:]):
        f, n = a[2], b[0]
        if f in "ㅎㄶㅀ":
            rest = SPLIT[f][0] if f in SPLIT else " "
            if n in ASPIRATE:
                a[2], b[0] = rest, ASPIRATE[n]
                continue
            if n == "ㅇ":
                f = a[2] = rest
            elif n == "ㅅ":
                a[2] = rest
                continue
            elif n == "ㄴ":
                f = "ㄴ" if rest == " " else rest
        if n == "ㅇ":
            if f in " ㅇ":
                continue
            stay, move = SPLIT.get(f, " " + f)
            if b[1] == "i" and move in "ㄷㅌ":
                move = "ㅈ" if move == "ㄷ" else "ㅊ"
            a[2], b[0] = stay, move
            continue
        f = NEUTRAL[f]
        if n in "ㄴㅁ" and f in NASAL:
            f = NASAL[f]
        elif n == "ㄹ" and f in NASAL:
            f, n = NASAL[f], "ㄴ"
        elif n == "ㄹ" and f in "ㅁㅇ":
            n = "ㄴ"
        elif (f, n) in (("ㄴ", "ㄹ"), ("ㄹ", "ㄴ")):
            f = n = "ㄹ"
        a[2], b[0] = f, n
    out, prev = "", " "
    for ini, v, fin in syl:
        fin = NEUTRAL[fin]
        out += ("l" if ini == "ㄹ" and prev == "ㄹ" else INI_R[ini]) + v + FIN_R[fin]
        prev = fin
    return out


def romanize(text: str) -> str:
    out, word = "", ""
    for ch in text + "\0":
        if "가" <= ch <= "힣":
            word += ch
        else:
            out += (_word(word) if word else "") + ch
            word = ""
    return out[:-1]


if __name__ == "__main__":
    for ko, expected in {
        "박물관": "bangmulgwan", "작년": "jangnyeon", "음료": "eumnyo", "정류장": "jeongnyujang", "일월": "irwol",
        "괜찮아요": "gwaenchanayo", "없어요": "eopseoyo", "입장료": "ipjangnyo", "합니다": "hamnida", "얼룩말": "eollungmal",
        "좋아해요": "joahaeyo", "축하해요": "chukhahaeyo", "여덟": "yeodeol", "닭고기": "dakgogi", "앉으세요": "anjeuseyo",
        "물론이죠": "mullonijyo", "꽃잎": "kkonnip", "속눈썹": "songnunsseop", "잃었어요": "ireosseoyo", "같이": "gachi",
        "벚꽃": "beotkkot", "실례합니다": "sillyehamnida", "신라": "silla", "좋고": "joko", "맛있어요": "masisseoyo",
    }.items():
        assert romanize(ko) == expected, (ko, romanize(ko), expected)
    print("OK")
