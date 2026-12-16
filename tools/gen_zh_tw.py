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

# After the conversion: terms of vanilla Minecraft in zh_tw, and phrases OpenCC converts wrongly here
FIXES = [
    ('下界巖', '地獄石'),
    ('末地石', '終界石'),
    ('末影', '終界'),
    ('下界', '地獄'),
    ('末地', '終界'),
    ('引數', '參數'),
]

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
