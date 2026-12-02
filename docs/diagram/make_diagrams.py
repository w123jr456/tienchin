# -*- coding: utf-8 -*-
"""生成线索公海功能的类图与时序图（输出 SVG，再由 Chrome 截成 PNG）"""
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
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" '
            f'viewBox="0 0 {w} {h}">\n'
            '<defs>'
            '<marker id="dep" markerWidth="10" markerHeight="10" refX="8" refY="4" orient="auto">'
            f'<path d="M0,0 L8,4 L0,8 z" fill="{LINE}"/></marker>'
            '<marker id="real" markerWidth="14" markerHeight="14" refX="12" refY="6" orient="auto">'
            f'<path d="M0,0 L12,6 L0,12 z" fill="#ffffff" stroke="{LINE}" stroke-width="1.2"/></marker>'
            '<marker id="msg" markerWidth="10" markerHeight="10" refX="8" refY="4" orient="auto">'
            f'<path d="M0,0 L8,4 L0,8 z" fill="{LINE}"/></marker>'
            '<marker id="ret" markerWidth="10" markerHeight="10" refX="8" refY="4" orient="auto">'
            f'<path d="M0,0 L8,4 L0,8 z" fill="{LINE}" opacity="0.85"/></marker>'
            '</defs>\n'
            f'<rect x="0" y="0" width="{w}" height="{h}" fill="#ffffff"/>\n'
            + text(w / 2, 40, title, 18, bold=True, anchor="middle") + "\n")


def box(x, y, w, h, title, stereo, rows, fill="#ffffff", head="#eaf1fb"):
    out = []
    head_h = 36
    out.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="8" fill="{fill}" '
               f'stroke="{LINE}" stroke-width="1.4"/>')
    out.append(f'<path d="M{x},{y + head_h} h{w} v{-head_h + 8} a8,8 0 0 0 -8,-8 h{-w + 16} '
               f'a8,8 0 0 0 -8,8 z" fill="{head}" stroke="{LINE}" stroke-width="1.4"/>')
    if stereo:
        out.append(text(x + w / 2, y + 16, "«" + stereo + "»", 10.5, anchor="middle", fill="#5a6b85"))
        out.append(text(x + w / 2, y + 31, title, 14.5, bold=True, anchor="middle"))
    else:
        out.append(text(x + w / 2, y + 24, title, 14.5, bold=True, anchor="middle"))
    ly = y + head_h + 20
    for r in rows:
        if r == "--":
            out.append(f'<line x1="{x}" y1="{ly - 8}" x2="{x + w}" y2="{ly - 8}" '
                       f'stroke="#c7d0dd" stroke-width="1"/>')
            ly += 8
            continue
        out.append(text(x + 11, ly, r, 12, anchor="start"))
        ly += 18
    return "\n".join(out)


def center(b):
    return b[0] + b[2] / 2, b[1] + b[3] / 2


def edge(b, tx, ty, pad=2):
    cx, cy = center(b)
    dx, dy = tx - cx, ty - cy
    if dx == 0 and dy == 0:
        return cx, cy
    sx = (b[2] / 2 + pad) / abs(dx) if dx else 1e9
    sy = (b[3] / 2 + pad) / abs(dy) if dy else 1e9
    t = min(sx, sy)
    return cx + dx * t, cy + dy * t


def link(b1, b2, kind="dep"):
    c1, c2 = center(b1), center(b2)
    p1 = edge(b1, *c2)
    p2 = edge(b2, *c1)
    marker = "dep" if kind == "dep" else "real"
    dash = ' stroke-dasharray="7,5"'
    return (f'<line x1="{p1[0]:.1f}" y1="{p1[1]:.1f}" x2="{p2[0]:.1f}" y2="{p2[1]:.1f}" '
            f'stroke="{LINE}" stroke-width="1.6"{dash} marker-end="url(#{marker})"/>')


# ---------------------------------------------------------------- 类图
def class_diagram():
    W, H = 1660, 860
    s = [svg_open(W, H, "线索公海回收 功能类图")]
    b_task = (40, 60, 330, 150)
    b_ctrl = (40, 280, 330, 180)
    b_svc = (450, 90, 400, 205)
    b_impl = (450, 380, 400, 225)
    b_assign_svc = (930, 60, 330, 150)
    b_mapper = (930, 330, 330, 180)
    b_sum = (930, 570, 330, 180)
    b_clue = (1330, 60, 290, 215)
    b_assign = (1330, 340, 290, 190)

    s.append(box(*b_task, "ClueRecycleTask", "Component", [
        "- protectDays : Integer",
        "--",
        "+ recycle() : void",
        "  读取 tienchin.clue.protect-days",
    ], head="#fdeee0"))
    s.append(box(*b_ctrl, "ClueController", "RestController", [
        "- clueService : IClueService",
        "--",
        "+ poolList(ClueVO) : TableDataInfo",
        "+ claimClue(Integer) : AjaxResult",
        "+ recycleNow(Integer) : AjaxResult",
    ]))
    s.append(box(*b_svc, "IClueService", "interface", [
        "+ recycleExpiredClues(Integer) : int",
        "+ selectCluePoolList(ClueVO) : List<ClueSummary>",
        "+ claimClue(Integer) : AjaxResult",
        "  // 原有 addClue / clueFollow 等 10 个方法",
    ]))
    s.append(box(*b_impl, "ClueServiceImpl", "Service", [
        "- clueMapper : ClueMapper",
        "- assignmentService : IAssignmentService",
        "--",
        "+ recycleExpiredClues(Integer) : int",
        "+ selectCluePoolList(ClueVO) : List<ClueSummary>",
        "+ claimClue(Integer) : AjaxResult",
        "  @Transactional 保证三步更新的原子性",
    ]))
    s.append(box(*b_assign_svc, "IAssignmentService", "interface", [
        "+ assignClue(Assignment) : AjaxResult",
        "+ update(Wrapper) : boolean",
    ]))
    s.append(box(*b_mapper, "ClueMapper", "Mapper", [
        "+ selectCluePoolList(ClueVO) : List<ClueSummary>",
        "+ claimClue(Integer, String, LocalDateTime) : int",
        "  对应 mapper/ClueMapper.xml 两条 SQL",
    ], head="#e8f4ea"))
    s.append(box(*b_clue, "Clue", "entity  tienchin_clue", [
        "- clueId : Integer",
        "- name / phone : String",
        "- status : Integer  (1/2/3/4)",
        "- nextTime : LocalDateTime",
        "- transfer : Boolean",
        "- delFlag : Integer",
    ], head="#f2eefb"))
    s.append(box(*b_sum, "ClueSummary", "VO", [
        "- clueId / name / phone",
        "- channelName : String",
        "- status : Integer",
        "- createBy : String",
        "- nextTime : LocalDateTime",
    ], head="#f2eefb"))
    s.append(box(*b_assign, "Assignment", "entity  tienchin_assignment", [
        "- assignId : Integer  (线索/商机ID)",
        "- type : Integer  (0线索 1商机)",
        "- userId / userName",
        "- latest : Boolean  (当前归属标记)",
    ], head="#f2eefb"))

    s.append(link(b_task, b_svc))
    s.append(link(b_ctrl, b_svc))
    s.append(link(b_impl, b_svc, "real"))
    s.append(link(b_impl, b_mapper))
    s.append(link(b_impl, b_assign_svc))
    s.append(link(b_mapper, b_clue))
    s.append(link(b_mapper, b_sum))
    s.append(link(b_assign_svc, b_assign))

    s.append(text(40, 790, "图例：虚线箭头 = 依赖（调用）；虚线 + 空心三角 = 实现（implements）。", 12, fill="#5a6b85"))
    s.append(text(40, 814, "status：1 已分配，2 跟进中，3 回收（公海），4 伪线索；latest=true 表示该条分配记录是当前归属。", 12, fill="#5a6b85"))
    s.append(text(40, 838, "定时任务只依赖 IClueService、不直接操作数据库，因此可脱离 Quartz 单独调用（Controller 的 /pool/recycle 即如此）。", 12, fill="#5a6b85"))
    s.append("</svg>")
    open(os.path.join(OUT, "1_线索公海_类图.svg"), "w", encoding="utf-8").write("\n".join(s))


# ---------------------------------------------------------------- 时序图
def seq_diagram(title, lanes, msgs, notes, fname, height):
    width = 1560
    s = [svg_open(width, height, title)]
    lane_y = 90
    for (x, name) in lanes:
        s.append(f'<rect x="{x - 110}" y="{lane_y}" width="220" height="44" rx="6" fill="#eaf1fb" '
                 f'stroke="{LINE}" stroke-width="1.3"/>')
        s.append(text(x, lane_y + 27, name, 13.5, bold=True, anchor="middle"))
        s.append(f'<line x1="{x}" y1="{lane_y + 44}" x2="{x}" y2="{height - 60}" '
                 f'stroke="#9fb0c6" stroke-width="1.4" stroke-dasharray="6,6"/>')

    y = lane_y + 96
    for m in msgs:
        f, t = m["f"], m["t"]
        x1, x2 = lanes[f][0], lanes[t][0]
        label = m["label"]
        kind = m.get("kind", "sync")
        if f == t:
            w = 70
            s.append(f'<path d="M{x1},{y} h{w} v20 h-{w}" fill="none" stroke="{LINE}" '
                     f'stroke-width="1.5" marker-end="url(#msg)"/>')
            s.append(text(x1 + w + 10, y + 4, label, 12, fill=INK))
            if m.get("ret"):
                s.append(text(x1 + w + 10, y + 21, m["ret"], 11.5, fill="#5a6b85"))
            y += 88
            continue
        dash = ' stroke-dasharray="7,5"' if kind == "return" else ""
        mk = "ret" if kind == "return" else "msg"
        off = 6 if x2 > x1 else -6
        s.append(f'<line x1="{x1}" y1="{y}" x2="{x2 - off}" y2="{y}" stroke="{LINE}" '
                 f'stroke-width="1.6"{dash} marker-end="url(#{mk})"/>')
        mid = (x1 + x2) / 2
        s.append(text(mid, y - 8, label, 12, anchor="middle"))
        if m.get("sub"):
            s.append(text(mid, y + 17, m["sub"], 11, anchor="middle", fill="#5a6b85"))
        y += 56

    ny = height - 52 - len(notes) * 26
    for i, n in enumerate(notes):
        s.append(f'<rect x="60" y="{ny + i * 26 - 14}" width="1440" height="22" rx="4" '
                 f'fill="#fffaf0" stroke="#e6c07b" stroke-width="1"/>')
        s.append(text(70, ny + i * 26 + 2, n, 11.5, fill="#7a5b17"))
    s.append("</svg>")
    open(os.path.join(OUT, fname), "w", encoding="utf-8").write("\n".join(s))


def claim_sequence():
    lanes = [(150, "浏览器 (线索公海页)"), (470, "ClueController"), (800, "ClueServiceImpl"),
             (1120, "ClueMapper") , (1400, "MySQL")]
    msgs = [
        {"f": 0, "t": 1, "label": "PUT /tienchin/clue/pool/claim/{clueId}", "kind": "sync"},
        {"f": 1, "t": 2, "label": "claimClue(clueId)", "kind": "sync"},
        {"f": 2, "t": 3, "label": "getById(clueId)  校验存在/状态", "kind": "sync"},
        {"f": 3, "t": 4, "label": "SELECT * FROM tienchin_clue WHERE clue_id = ?", "kind": "sync"},
        {"f": 4, "t": 2, "label": "Clue（status 必须 = 3）", "kind": "return"},
        {"f": 2, "t": 3, "label": "claimClue(clueId, currentUser, now+24h)", "kind": "sync"},
        {"f": 3, "t": 4, "label": "UPDATE ... SET status=1 WHERE clue_id=? AND status=3", "kind": "sync"},
        {"f": 4, "t": 2, "label": "rows（影响行数）", "kind": "return"},
        {"f": 2, "t": 2, "label": "if rows == 0", "kind": "self",
         "ret": "→ 返回「手慢了，该线索已被他人领取」"},
        {"f": 2, "t": 3, "label": "assignClue(assignment)", "kind": "sync"},
        {"f": 3, "t": 4, "label": "UPDATE assignment SET latest=0; INSERT latest=1", "kind": "sync"},
        {"f": 2, "t": 1, "label": "AjaxResult.success(领取成功)", "kind": "return"},
        {"f": 1, "t": 0, "label": "code=200 / msg", "kind": "return"},
    ]
    notes = [
        "并发要点：领取是「条件更新」，WHERE 带 status=3；两人同时点，只有一个 UPDATE 影响 1 行，另一个得到 0 行并提示已被领取，无需分布式锁。",
        "事务边界：条件更新 + 生成新分配记录 在同一个 @Transactional 里，避免「状态改了但没分配记录」的半成功。",
    ]
    seq_diagram("时序图①：领取公海线索（PUT /tienchin/clue/pool/claim/{clueId}）",
                lanes, msgs, notes, "2_领取线索_时序图.svg", 1120)


def recycle_sequence():
    lanes = [(150, "Quartz 调度器"), (450, "ClueRecycleTask"), (780, "ClueServiceImpl"),
             (1120, "ClueMapper"), (1400, "MySQL")]
    msgs = [
        {"f": 0, "t": 1, "label": "cron: 0 0 2 * * ? 触发 recycle()", "kind": "sync"},
        {"f": 1, "t": 1, "label": "读取 protectDays", "kind": "self", "ret": "@Value 默认 7 天"},
        {"f": 1, "t": 2, "label": "recycleExpiredClues(protectDays)", "kind": "sync"},
        {"f": 2, "t": 3, "label": "selectList(status IN(1,2), next_time < now-day)", "kind": "sync"},
        {"f": 3, "t": 4, "label": "SELECT ... FROM tienchin_clue WHERE del_flag=0", "kind": "sync"},
        {"f": 4, "t": 3, "label": "List<Clue> 超期线索", "kind": "return"},
        {"f": 3, "t": 4, "label": "UPDATE ... SET status=3, transfer=1", "kind": "sync"},
        {"f": 3, "t": 4, "label": "UPDATE assignment SET latest=0（放开归属）", "kind": "sync"},
        {"f": 2, "t": 1, "label": "count（本次回收条数）", "kind": "return"},
        {"f": 1, "t": 0, "label": "log + 写入 sys_job_log（耗时 11ms）", "kind": "return"},
    ]
    notes = [
        "调用链：Quartz → JobInvokeUtil 按 beanName.method 反射 → ClueRecycleTask.recycle()，不用额外写 Job 类。",
        "空转保护：没有超期线索时直接 return 0，不产生任何 UPDATE；@Transactional 保证「改状态」与「放开归属」同时成功或同时回滚。",
    ]
    seq_diagram("时序图②：定时任务自动回收（clueRecycleTask.recycle()）",
                lanes, msgs, notes, "3_定时回收_时序图.svg", 1030)


class_diagram()
claim_sequence()
recycle_sequence()
print("done:", OUT)
