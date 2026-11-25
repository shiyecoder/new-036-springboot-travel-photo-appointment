# 旅拍智约 · 组件规范

> 设计稿与最终 Vue 实现必须一一对应。下表左列是设计令牌，右列是 Element Plus 的落法。

---

## 1. 按钮 Button

| 类型 | 高度 | 圆角 | 背景 | 文字 | 用途 |
|---|---|---|---|---|---|
| 主按钮 primary | 32px | 7px | `--p` #3A4A78 | #fff | 每屏只允许 1 个（查询除外） |
| 主按钮 hover | 32px | 7px | `--pd` #232E4D | #fff | — |
| 次按钮 default | 32px | 7px | #fff + 1px `--line` | `--t1` | 重置、取消 |
| 文字按钮 link | auto | — | 透明 | `--p` | 表格行内「编辑 / 预览 / 派单」 |
| 危险按钮 danger | 32px | 7px | `--bad` | #fff | 删除、驳回 |
| 小按钮 small | 27px | 6px | 同上 | 12px | 表格行内次要操作 |
| 门户 CTA | 34px | 8px | `--warm` | #fff | 「立即预约」 |

按钮内边距：`0 14px`（small `0 10px`）。按钮组间距 8px。

---

## 2. 表单 Form

- 标签宽 `92px`，右对齐，字号 12.5px，颜色 `--t2`
- 输入框高 32px，圆角 7px，边框 `--line`，聚焦时 `1px --p` + 外发光 `rgba(58,74,120,.12)`
- **筛选栏下拉框宽度固定 210px**，长文本输入 230px（`.filters .el-input.wide`）
- 校验错误文案 11.5px，颜色 `--bad`，位于输入框下方 4px
- 文本域最小 3 行，`resize: vertical`
- 表单项垂直间距 18px

---

## 3. 表格 Table

| 项 | 规格 |
|---|---|
| 字号 | 13px |
| 表头 | 背景 `#FAF8F5`，字色 `--t3`，字重 500，12px，高度 40px |
| 表头宽度 | **不固定**，`min-width` 按内容给，长文本列 220–260px |
| 行高 | 表头 9px padding + 内容行 11px padding，单行约 48px |
| 分隔线 | 仅横向 `--line2`，无竖线 |
| 悬停行 | `#FBF9F6` |
| 首列 | 图片 40×30 + 主标题 12.8px + 副标题 11px 灰（`.cell-t`） |
| 数字列 | 右对齐 + tabular-nums |
| 操作列 | 右对齐，文字按钮，最多 3 个，超出用「更多」下拉 |
| 空态 | 高 160px，居中一行 12.5px 灰字 |

---

## 4. 卡片 Card

- 背景 #fff，边框 1px `--line`，圆角 10px，阴影 `0 2px 12px rgba(35,46,77,.07)`
- 内边距 `16px 18px`
- 卡头：标题 13.5px/600 + 12px 灰说明，底部间距 12px
- KPI 卡：左侧 3px 色条（`::before`），标签 12px 灰 + 图标，数值 24px/600，副行 11.5px 灰
  - 顶部色条颜色可换：`.kpi`（主）/ `.kpi.warm` / `.kpi.ok` / `.kpi.bad`

---

## 5. 标签 Tag

```html
<span class="pill ok">已交付</span>
```

- 字号 11.5px，内边距 `2px 9px`，圆角 999px，`line-height: 1.7`，`white-space: nowrap`
- 变体：`.pill`(灰) `.pill.ok` `.pill.warn` `.pill.bad` `.pill.info`

**数字角标**（顶栏铃铛）：最小 15×15，圆角 999，背景 `--bad`，白字 10px，定位 `top:-3px right:-3px`。

---

## 6. 弹窗 Dialog

- 宽度：表单类 560px，详情类 720px，确认类 420px
- 圆角 12px，头部下边框 `--line2`，标题 15px/600
- 底部按钮右对齐，间距 8px，顺序「取消 → 确定」
- 内容区最大高度 `70vh`，超出滚动

---

## 7. 分页 Pagination

- 右对齐，`padding-top: 12px`
- 按钮高 26px，字号 12.5px
- 布局 `total, sizes, prev, pager, next`
- 每页条数可选 `[8, 10, 20, 50]`，默认 8（后台）/ 10（门户）

---

## 8. 进度与时间轴 Progress / Timeline

**订单进度时间轴**（客户查看进度、店长看订单详情共用）

- 竖向，节点 10px 圆点，已完成填充 `--p`，当前节点外圈 3px `--pl` 光晕，未达节点 `--line`
- 连接线 2px，已完成段 `--p`，未完成段 `--line`
- 每节点右侧：阶段名 13px/500 + 时间 11.5px 灰 + 说明 12px `--t2`

**修片任务进度条**

- 高 6px，圆角 3px，底 `--pl`，填充 `--p`
- 阶段：待领取 0% / 修图中 45% / 待确认 80% / 已确认 100% / 返工中 60%

---

## 9. 图片组件

| 位置 | 尺寸 | 圆角 | 说明 |
|---|---|---|---|
| 列表缩略图 `.cell-t img` | 40×30 | 5px | `object-fit: cover`，底 `--pl` |
| 套餐卡 `.pcard .ph` | 全宽 × 132px | 上圆角 10px | 门户列表 |
| 详情主图 | 全宽 × 340px | 12px | 门户套餐详情 |
| 选片网格 | 3 列，每格 4:3 | 8px | 勾选后 3px `--warm` 边框 + 右上角勾 |
| 头像 | 26 / 32 / 64 / 96 | 50% | 顶栏 26，个人中心 96 |
| 水印预览 | 图片 + `::after` 斜向重复文字 | — | 未确认成片，前端叠 "旅拍智约 · 预览" 半透明水印 |

---

## 10. 图标映射（设计稿 sprite → Element Plus）

| sprite | Element Plus | 用途 |
|---|---|---|
| i-dashboard | Odometer | 工作台 |
| i-package | Tickets | 套餐管理 |
| i-camera | Camera | 摄影师管理 |
| i-calendar | Calendar | 档期管理 |
| i-order | Document | 订单管理 |
| i-image | PictureFilled | 选片审核 |
| i-brush | MagicStick | 修片任务 |
| i-deliver | Files | 交付管理 |
| i-rework | RefreshLeft | 返工管理 |
| i-wallet | Wallet | 结算管理 |
| i-chart | PieChart | 统计分析 |
| i-bell | Bell | 公告管理 |
| i-user | User | 用户管理 |
| i-role | Setting | 角色管理 |
| i-menu | Menu | 菜单管理（不在导航显示，仅在角色分配里出现） |
| i-upload | UploadFilled | 上传原片 / 成片 |
| i-download | Download | 下载成片 |
| i-eye | View | 预览 |
| i-location | LocationInformation | 城市 |
| i-star | Star | 评分 |
