# Dominion 定制扩展：`extra_config.yml` 与 `/dom open_ui`

本分支在保持上游 `config.yml` 零冲突的前提下，新增独立配置文件 `plugins/Dominion/extra_config.yml` 与管理员/控制台代开菜单命令 `/dom open_ui`，支持将玩家侧操作全面收敛为纯菜单驱动。

---

## 一、`extra_config.yml` 配置说明

重载命令：`/dom reload config`（无需重启服务器，重载后会自动刷新在线玩家的客户端命令补全树）。

```yaml
ui:
  hide-my-dominions-button: false
  hide-create-dominion-button: true
  hide-create-child-dominion-button: true
  hide-templates-button: false
  hide-group-titles-button: false
  hide-all-dominions-button: false
  hide-player-dominions-button: false
  hide-help-button: true
  hide-switch-ui-button: true
  force-default-ui: true

commands:
  # 禁止无绕过权限的玩家直接执行 /dom (/dominion) 及所有子命令，并从客户端 / 命令补全树中移除
  disable-all-player-commands: true
  # 玩家尝试执行被禁用命令时的提示（支持 & 颜色码与 MiniMessage；留空 "" 则静默拦截）
  disabled-command-message: ''
  hide-create-commands: true
  hide-help-command: true
  hide-ui-command: true
  hidden-commands: []
  # 是否允许拥有 dominion.admin 权限的管理员绕过上述命令隐藏/禁用限制（控制台始终不受限制）
  admin-bypass: true

open-ui-messages:
  # /dom open_ui 使用 --current 但目标玩家当前未站在任何领地内时发给玩家的提示（留空 "" 则静默）
  not-in-dominion: '&e你当前不在任何领地内。'
  # 目标玩家无权管理目标领地 {0} 时的提示（留空 "" 则静默）
  no-manage-permission: '&c你没有领地 {0} 的管理权限。'
  # 指定领地名 {0} 不存在时的提示（留空 "" 则静默）
  dominion-not-found: '&c未找到名为 {0} 的领地。'
```

---

## 二、控制台 / 外部菜单代开界面命令

### 语法
```text
dom open_ui <在线玩家名> [页面=main] [领地名|--current]
```
- **权限**：仅控制台或拥有 `dominion.admin` 权限的管理员可执行。
- **双端自适应**：自动按当前 `ui.default`（及玩家偏好）打开原生 `DIALOG` 弹窗或 `CHEST` 箱子菜单；若目标玩家客户端不支持 `DIALOG`（如基岩版 Geyser 客户端），会自动回退并打开同级别的 `CHEST` 子页面。
- **返回栈保持**：直达子页面时会自动压入标准上级导航栈，玩家点击「返回」可按正常层级逐级后退。

### 可用 `[页面]` 参数一览

#### 1. 全局页面（无需指定领地）
| 页面参数（含别名） | 打开界面 | 外部菜单配置示例 |
|---|---|---|
| `main`（`home` / `root`） | Dominion 总主菜单 | `dom open_ui %player_name% main` |
| `smart`（`auto`） | **智能入口**：若玩家脚下站在自己可管理的领地内，直接打开该领地管理面板；否则打开「我的领地列表」 | `dom open_ui %player_name% smart` |
| `list`（`my` / `dominion_list`） | 我的领地列表 | `dom open_ui %player_name% list` |
| `templates`（`template_list`） | 权限模板列表 | `dom open_ui %player_name% templates` |
| `titles`（`title_list`） | 权限组称号列表 | `dom open_ui %player_name% titles` |
| `all`（`all_dominions`） | 全服领地列表 | `dom open_ui %player_name% all` |

#### 2. 领地级页面（第 3 参数默认 `--current`，也可传入指定领地名）
| 页面参数（含别名） | 打开界面 | 外部菜单配置示例 |
|---|---|---|
| `dashboard`（`manage` / `current`） | 领地总控管理面板 | `dom open_ui %player_name% dashboard --current` |
| `area` | 区域与传送设置 | `dom open_ui %player_name% area --current` |
| `resize` | 调整领地边界 | `dom open_ui %player_name% resize --current` |
| `children`（`subs` / `child_list`） | 子领地列表 | `dom open_ui %player_name% children --current` |
| `permissions`（`perms`） | 权限设置入口 | `dom open_ui %player_name% permissions --current` |
| `env_flags`（`env`） | 环境规则开关 | `dom open_ui %player_name% env_flags --current` |
| `guest_flags`（`guest`） | 访客权限开关 | `dom open_ui %player_name% guest_flags --current` |
| `people` | 成员与权限组入口 | `dom open_ui %player_name% people --current` |
| `members`（`member_list`） | 成员管理列表 | `dom open_ui %player_name% members --current` |
| `groups`（`group_list`） | 权限组管理列表 | `dom open_ui %player_name% groups --current` |
| `appearance` | 外观与进出提示语 | `dom open_ui %player_name% appearance --current` |
| `ownership` | 所有权转让与删除 | `dom open_ui %player_name% ownership --current` |
| `other` | 其他管理项（Dialog 模式专属聚合页） | `dom open_ui %player_name% other --current` |

---

## 三、箱子界面（`languages/chest-ui/layout.yml`）配置驱动按钮动作

在 `plugins/Dominion/languages/chest-ui/layout.yml` 的任意 `menus.<菜单ID>.items.<元素名>` 下（既支持覆盖 `back` 等内置按钮，也支持在 `symbols` + `layout` + `items` + `texts/<lang>.yml` 中新增自定义按钮符号），现可配置点击动作并支持 `/dom reload config` 热生效：

```yaml
      back:
        material: ARROW
        # 可选：仅在指定路由生效（例如 dominion-list 同时承载 DOMINION_LIST / CHILD_LIST / COPY_SOURCE，
        # 限定 DOMINION_LIST 后，「子家园」页的返回仍正常退回该家园的控制面板）
        only-routes:
        - DOMINION_LIST
        # 亦支持 exclude-routes: [...]、left-commands: [...]、right-commands: [...]
        commands:
        - '[close]'
        - '[console] trmenu open 领地与家园 {player}'
```

### 支持的动作前缀与变量
- `[console] <命令>`（或 `console: <命令>`）：以控制台身份在全局区域线程安全派发命令
- `[player] <命令>`（或 `player: <命令>`）：以点击玩家身份在玩家实体线程执行命令
- `[close]` / `[back]` / `[home]`：关闭当前箱子界面 / 返回上一层 / 回到菜单首页
- `[default]`：调用该按钮原有的内置默认点击行为
- `[tell] <消息>`：向点击玩家发送支持 `&` 颜色码与 MiniMessage 的提示消息
- **内置变量**：`{player}` / `{player_name}` / `%player_name%`、`{uuid}`、`{world}`、当前菜单上下文占位符（如 `{dominion}`、`{template}`）及 PlaceholderAPI 变量
