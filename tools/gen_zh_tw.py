#!/usr/bin/env python3
"""Generate the zh_tw files from the zh_cn ones.

zh_cn is the maintained translation. zh_tw is made from it with OpenCC (s2twp: Traditional Chinese
with Taiwanese phrases) and a few fixed replacements for the terms vanilla Minecraft uses in zh_tw.

    pip install opencc-python-reimplemented
    python3 tools/gen_zh_tw.py

Writes lang/zh_tw.lang, text/manual-zh_tw.txt and text/manual_shape-zh_tw.txt.
"""
import os

from opencc import OpenCC

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'rftools')

# After the conversion, in this order. Each entry is (converted text, replacement)
FIXES = [
    # terms of vanilla Minecraft in zh_tw (assets/minecraft/lang/zh_tw.lang of 1.12.2)
    ('下界巖', '地獄石'),
    ('末地石', '終界石'),
    ('末影人', '終界使者'),
    ('末影', '終界'),
    ('下界', '地獄'),
    ('末地', '終界'),
    ('信標', '烽火台'),
    ('箱子', '儲物箱'),
    ('沙礫', '礫石'),
    ('圓石', '鵝卵石'),
    ('沙子', '沙'),
    ('鑽石礦石', '鑽石礦'),
    ('凋靈', '凋零怪'),
    ('精準採集', '絲綢之觸'),
    ('時運', '幸運'),
    ('搶奪', '掠奪'),
    ('急迫', '挖掘加速'),
    ('生命恢復', '回復'),
    ('再生模組', '回復模組'),
    ('再生+模組', '回復+模組'),
    ('再生、', '回復、'),
    ('飽和', '飽食'),
    ('緩慢效果', '緩速效果'),
    ('遲緩模組', '緩速模組'),
    ('中毒', '劇毒'),
    ('水下呼吸', '水中呼吸'),
    ('摔落保護', '輕盈'),
    ('速度模組', '加速模組'),
    ('速度+模組', '加速+模組'),
    ('提供速度', '提供加速'),
    # the name the Twilight Forest mod uses itself in zh_tw
    ('暮色森林', '暮光森林'),
    # vanilla zh_tw writes 台 (工作台, 烽火台)
    ('臺', '台'),
    # phrases OpenCC converts wrongly for this text
    ('引數', '參數'),
    ('型別', '類型'),
    ('許可權', '權限'),
    ('計算機', '電腦'),
    ('束髮送', '束傳送'),
    ('限制透過', '限制通過'),
    ('透過：', '通過：'),
    # quotation marks
    ('“', '「'),
    ('”', '」'),
    ('‘', '『'),
    ('’', '』'),
]

# Values of single keys that cannot be told apart by their text (the key is not converted)
LANG_VALUES = {
    # the shield lets the entity pass: 透過 means "by means of"
    'gui.rftools.choice.pass': '通過',
}

cc = OpenCC('s2twp')


def convert(text):
    text = cc.convert(text)
    for a, b in FIXES:
        text = text.replace(a, b)
    return text


def convert_lang(src, dst):
    out = []
    with open(src, encoding='utf-8') as f:
        for line in f:
            if line.startswith('#PARSE_ESCAPES'):
                out.append(line)
            elif line.startswith('#') or '=' not in line or line[:1] in ' \t':
                # comment or the continuation of a multi line value
                out.append(convert(line))
            else:
                key, value = line.split('=', 1)
                if key in LANG_VALUES:
                    out.append(key + '=' + LANG_VALUES[key] + '\n')
                else:
                    out.append(key + '=' + convert(value))
    with open(dst, 'w', encoding='utf-8', newline='\n') as f:
        f.write(''.join(out))


def convert_text(src, dst):
    with open(src, encoding='utf-8') as f:
        text = f.read()
    with open(dst, 'w', encoding='utf-8', newline='\n') as f:
        f.write(convert(text))


if __name__ == '__main__':
    convert_lang(os.path.join(ASSETS, 'lang', 'zh_cn.lang'), os.path.join(ASSETS, 'lang', 'zh_tw.lang'))
    for name in ('manual', 'manual_shape'):
        convert_text(os.path.join(ASSETS, 'text', name + '-zh_cn.txt'), os.path.join(ASSETS, 'text', name + '-zh_tw.txt'))
