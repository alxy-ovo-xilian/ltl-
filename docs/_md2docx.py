#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""将阶段0需求文档 Markdown 转成 Word（python-docx）。"""
import re
from docx import Document
from docx.shared import Pt, RGBColor, Cm
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.oxml.ns import qn

SRC = r"C:\Users\HP\Documents\deepseek-harness\default-workspace\runclub\docs\阶段0_需求与范围冻结.md"
OUT = r"C:\Users\HP\Documents\deepseek-harness\default-workspace\runclub\docs\阶段0_需求与范围冻结.docx"

doc = Document()

# Normal 样式：宋体 小四
normal = doc.styles['Normal']
normal.font.name = '宋体'
normal.font.size = Pt(10.5)
normal._element.rPr.rFonts.set(qn('w:eastAsia'), '宋体')

# 页边距
for s in doc.sections:
    s.top_margin = Cm(2.54); s.bottom_margin = Cm(2.54)
    s.left_margin = Cm(3.0); s.right_margin = Cm(2.6)

def set_cn(run, font='宋体'):
    run.font.name = font
    run._element.rPr.rFonts.set(qn('w:eastAsia'), font)

def add_heading(text, level):
    p = doc.add_heading(level=level)
    run = p.add_run(text)
    fonts = {0:'黑体',1:'黑体',2:'黑体',3:'黑体'}
    set_cn(run, fonts.get(level,'黑体'))
    run.font.color.rgb = RGBColor(0,0,0)
    sizes = {1:16,2:14,3:12,4:10.5}
    run.font.size = Pt(sizes.get(level,10.5))
    run.bold = True
    return p

def add_table(rows):
    if not rows: return
    ncol = max(len(r) for r in rows)
    t = doc.add_table(rows=len(rows), cols=ncol)
    t.style = 'Table Grid'
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    for i, row in enumerate(rows):
        for j in range(ncol):
            cell = t.cell(i, j)
            txt = row[j] if j < len(row) else ''
            txt = txt.replace('**','')
            cell.text = ''
            p = cell.paragraphs[0]
            run = p.add_run(txt)
            set_cn(run)
            run.font.size = Pt(9)
            if i == 0:
                run.bold = True
                p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    doc.add_paragraph()

def parse_inline(text):
    """简单处理 **加粗**：返回段落，处理加粗片段。"""
    p = doc.add_paragraph()
    p.paragraph_format.first_line_indent = None
    # 分割加粗
    parts = re.split(r'(\*\*.*?\*\*)', text)
    for part in parts:
        if part.startswith('**') and part.endswith('**'):
            r = p.add_run(part[2:-2]); r.bold = True; set_cn(r); r.font.size=Pt(10.5)
        elif part:
            r = p.add_run(part); set_cn(r); r.font.size=Pt(10.5)
    return p

with open(SRC, 'r', encoding='utf-8') as f:
    lines = f.read().split('\n')

i = 0
first_heading_done = False
while i < len(lines):
    line = lines[i]
    stripped = line.strip()

    # 表格块
    if stripped.startswith('|') and i+1 < len(lines) and re.match(r'^\s*\|[\s\-:|]+\|\s*$', lines[i+1]):
        rows = []
        header = [c.strip() for c in stripped.strip('|').split('|')]
        rows.append(header)
        # 跳过分隔行
        j = i + 2
        while j < len(lines) and lines[j].strip().startswith('|'):
            row = [c.strip() for c in lines[j].strip().strip('|').split('|')]
            rows.append(row)
            j += 1
        add_table(rows)
        i = j
        continue

    if stripped == '---':
        i += 1
        continue

    # 标题
    m = re.match(r'^(#{1,4})\s+(.*)$', stripped)
    if m:
        level = len(m.group(1))
        text = m.group(2).strip()
        add_heading(text, level)
        i += 1
        continue

    # 引用
    if stripped.startswith('>'):
        p = doc.add_paragraph()
        p.paragraph_format.left_indent = Cm(0.5)
        txt = stripped.lstrip('>').strip()
        r = p.add_run(txt); set_cn(r); r.font.size = Pt(9.5)
        r.font.color.rgb = RGBColor(0x55,0x55,0x55); r.italic = True
        i += 1
        continue

    # 有序列表
    m = re.match(r'^(\d+)\.\s+(.*)$', stripped)
    if m:
        p = doc.add_paragraph(style='List Number')
        parts = re.split(r'(\*\*.*?\*\*)', m.group(2))
        for part in parts:
            if part.startswith('**') and part.endswith('**'):
                r = p.add_run(part[2:-2]); r.bold=True; set_cn(r); r.font.size=Pt(10.5)
            elif part:
                r = p.add_run(part); set_cn(r); r.font.size=Pt(10.5)
        i += 1
        continue

    # 无序列表
    m = re.match(r'^[-*]\s+(.*)$', stripped)
    if m:
        p = doc.add_paragraph(style='List Bullet')
        parts = re.split(r'(\*\*.*?\*\*)', m.group(1))
        for part in parts:
            if part.startswith('**') and part.endswith('**'):
                r = p.add_run(part[2:-2]); r.bold=True; set_cn(r); r.font.size=Pt(10.5)
            elif part:
                r = p.add_run(part); set_cn(r); r.font.size=Pt(10.5)
        i += 1
        continue

    if stripped == '':
        i += 1
        continue

    # 普通段落
    parse_inline(stripped)
    i += 1

doc.save(OUT)
print("SAVED:", OUT)
