# -*- coding: utf-8 -*-
"""补充：线索状态流程图 + 分层包图"""
import html
import os

OUT = os.path.dirname(os.path.abspath(__file__))
FONT = "Microsoft YaHei, Segoe UI, Arial"
INK = "#22314a"
LINE = "#2b3a55"


def esc(s):
    return html.escape(s, quote=False)


def text(x, y, s, size=13, bold=False, anchor="start", fill=INK):
    fw = "bold" if bold else "normal"
    return (f'<text x="{x}" y="{y}" font-size="{size}" font-family="{FONT}" '
            f'font-weight="{fw}" fill="{fill}" text-anchor="{anchor}">{esc(s)}</text>')


def svg_open(w, h, title):
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w} {h}">\n'
            '<defs><marker id="a" markerWidth="10" markerHeight="10" refX="8" refY="4" orient="auto">'
            f'<path d="M0,0 L8,4 L0,8 z" fill="{LINE}"/></marker></defs>\n'
            f'<rect x="0" y="0" width="{w}" height="{h}" fill="#ffffff"/>\n'
            + text(w / 2, 40, title, 18, bold=True, anchor="middle") + "\n")


def state(x, y, w, h, name, sub, fill="#eaf1fb"):
    out = [f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{h/2}" fill="{fill}" '
           f'stroke="{LINE}" stroke-width="1.5"/>',
           text(x + w / 2, y + (h / 2 - 2 if sub else h / 2 + 5), name, 14, bold=True, anchor="middle")]
    if sub:
        out.append(text(x + w / 2, y + h / 2 + 16, sub, 11, anchor="middle", fill="#5a6b85"))
    return out


def state_diagram():
    W, H = 1180, 700
    s = [svg_open(W, H, "线索生命周期状态图（含公海回收）")]
    b_start = (60, 300)
    s.append(f'<circle cx="{b_start[0]}" cy="{b_start[1]}" r="12" fill="{LINE}"/>')
    s += state(150, 262, 220, 82, "已分配", "status = 1")
    s += state(470, 262, 220, 82, "跟进中", "status = 2")
    s += state(470, 462, 220, 82, "回收（公海）", "status = 3", "#fdeee0")
    s += state(800, 262, 220, 82, "伪线索", "status = 4", "#f4f4f6")
    s += state(800, 462, 220, 82, "已转商机（归档）", "del_flag = 1", "#e8f4ea")

    def arrow(x1, y1, x2, y2, label, lx=None, ly=None):
        s.append(f'<line x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}" stroke="{LINE}" '
                 f'stroke-width="1.6" marker-end="url(#a)"/>')
        s.append(text(lx if lx else (x1 + x2) / 2, ly if ly else (y1 + y2) / 2 - 8, label, 11.5, anchor="middle"))

    arrow(74, 300, 148, 300, "新增线索", 105, 288)
    arrow(372, 300, 468, 300, "首次跟进 clueFollow", 418, 288)
    # 自环：继续跟进
    s.append(f'<path d="M570,262 q24,-38 48,0" fill="none" stroke="{LINE}" stroke-width="1.6" marker-end="url(#a)"/>')
    s.append(text(596, 214, "继续跟进（更新 next_time）", 11.5, anchor="middle"))
    arrow(360, 344, 480, 460, "超期未跟进", 330, 412)
    arrow(580, 344, 580, 460, "超期未跟进（保护期 7 天）", 700, 400)
    arrow(560, 462, 340, 348, "领取 claim", 520, 400)
    arrow(690, 300, 798, 300, "无效跟进累计 3 次", 744, 288)
    arrow(690, 330, 800, 470, "转商机 clue2Business", 800, 420)

    s.append(text(60, 600, "说明：status 字段的取值语义在数据库注释中已定义（1 已分配、2 跟进中、3 回收、4 伪线索），本次新增功能只新增了「已分配/跟进中 → 回收」这条自动迁移，以及「回收 → 已分配」的领取迁移。", 11.5, fill="#5a6b85"))
    s.append(text(60, 624, "回收动作同时把 tienchin_assignment 中该线索的 latest 置为 false，因此公海中的线索没有归属人；领取时再生成一条 latest = true 的记录。", 11.5, fill="#5a6b85"))
    s.append("</svg>")
    open(os.path.join(OUT, "4_线索状态图.svg"), "w", encoding="utf-8").write("\n".join(s))


def layer(x, y, w, h, title, items, fill):
    out = [f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="8" fill="{fill}" stroke="{LINE}" stroke-width="1.4"/>',
           text(x + 16, y + 24, title, 13.5, bold=True)]
    iw = (w - 32 - (len(items) - 1) * 12) / len(items) if items else w
    for i, it in enumerate(items):
        ix = x + 16 + i * (iw + 12)
        out.append(f'<rect x="{ix:.0f}" y="{y + 40}" width="{iw:.0f}" height="{h - 58}" rx="5" fill="#ffffff" '
                   f'stroke="#c7d0dd" stroke-width="1"/>')
        out.append(text(ix + iw / 2, y + 40 + (h - 58) / 2 + 4, it, 11, anchor="middle"))
    return out


def package_diagram():
    W, H = 1560, 780
    s = [svg_open(W, H, "TienChin 分层包图（标注本次变更位置）")]
    s += layer(80, 80, 1400, 130, "前端包  tienchin-ui  (Vue 3.2 + Element Plus 2.1 + Vite 2.9)",
               ["views/tienchin/clue/pool.vue（新增）", "views/tienchin/contract/index.vue", "api/tienchin/clue.js（新增 3 个请求）",
                "router / store / components"], "#eef4fb")
    s += layer(80, 250, 1400, 130, "接口层  tienchin-admin  (web/controller/tienchin，13 个 Controller)",
               ["ClueController（+3 接口）", "ContractController", "BusinessController", "Activity / Course / Channel"], "#eef4fb")
    s += layer(80, 420, 1400, 150, "业务模块包（8 个业务模块，本次涉及 clue 与 contract）",
               ["clue（+ClueRecycleTask）", "contract（改 Service 校验）", "business / assignment / follow",
                "activity / course / channel"], "#f7f9fc")
    s += layer(80, 610, 1400, 140, "基础能力包",
               ["common（工具/常量/异常）", "framework（安全/JWT/MyBatis）", "system（用户/角色/菜单）",
                "quartz（调度）", "generator（代码生成）"], "#f2f5f9")

    for y in (210, 380, 570):
        s.append(f'<line x1="780" y1="{y}" x2="780" y2="{y + 40}" stroke="{LINE}" stroke-width="1.6" marker-end="url(#a)"/>')

    # 外部依赖
    s.append(text(80, 770, "外部支撑：MySQL 8.0（tienchin-video 库）/ Redis（缓存与验证码）/ Flowable（合同审批流程）/ Aspose.Words（Word 转 PDF）/ 本地文件目录。", 11.5, fill="#5a6b85"))
    s.append("</svg>")
    open(os.path.join(OUT, "5_分层包图.svg"), "w", encoding="utf-8").write("\n".join(s))


state_diagram()
package_diagram()
print("ok")
