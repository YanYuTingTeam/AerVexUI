# AerVexUI

基于 VexView 的高度自定义 UI 配置化插件。通过配置文件定义 GUI 界面、组件布局和交互事件，无需写Jvav即可创建复杂的UI

## 依赖

- Bukkit/Spigot 1.8 ~ 1.12
- VexView >=2.6.10
- PlaceholderAPI (可选)

## 获取插件

前往 [Actions](../../actions) 页面，点击最近一次构建，在底部 **Artifacts** 区域下载 `AerVexUI` 压缩包，解压后即可得到 JAR 文件。

## 安装

1. 将 `VexView.jar` 放入服务端 `plugins/` 目录
2. 将 `AerVexUI-1.0.0.jar` 放入服务端 `plugins/` 目录
3. 启动服务端，生成 `plugins/AerVexUI/` 目录
4. 在 `plugins/AerVexUI/ui/` 下创建你的 UI 配置文件

## 命令

| 命令 | 说明                                     | 权限 |
|------|----------------------------------------|------|
| `/aervexui open <ui> [player]` | 打开指定UI. 当player参数为空时为执行者打开. 控制台必须指定player | `aervexui.admin` |
| `/aervexui reload` | 重载配置文件                               | `aervexui.admin` |
| `/aervexui list` | 列出所有已加载的UI                             | `aervexui.admin` |

---

## UI配置

配置文件在 `plugins/AerVexUI/ui/` 下，以文件名作为UI名

### 基本结构

```yaml
no-pointer: false # true->不呼出鼠标, false=普通交互GUI. true了可以当成hud用
render-time: 114514 # nopointer下 UI的显示时长, 单位tick. 不写默认永久
origin: left-top # 坐标系原点

window:
  title: '<背景贴图URL>'
  x: 0
  y: 0
  width: 200
  height: 150
  closable: true

groups:
  <分组id>:
    <组件id>:
      x: '...'
      y: '...'
      width: '...'
      height: '...'
      type: '...'
      # ... 其他属性
      event:
        onClick:
          - '...'

events:
  <事件id>:
    onClick:
      - '...'
```

### window 字段

| 字段 | 类型 | 说明                                 |
|------|------|------------------------------------|
| `title` | String | GUI 背景贴图url |
| `origin` | String | 窗口在屏幕上的原点，未写时继承顶层 `origin` |
| `x` | String | 窗口 X 偏移，默认 `0`，单独写 `-1` 时水平居中 |
| `y` | String | 窗口 Y 偏移，默认 `0`，单独写 `-1` 时垂直居中 |
| `width` | String | GUI 宽度                             |
| `height` | String | GUI 高度                             |
| `closable` | boolean | 是否允许玩家通过 Esc/E 键关闭. 默认 `true`      |

### 顶层字段

| 字段 | 类型 | 默认值 | 说明                                                |
|------|------|--------|---------------------------------------------------|
| `no-pointer` | boolean | `false` | 不呼出鼠标指针. `true` 时玩家可正常操作游戏, UI上的`button`类型组件可以通过打开聊天栏时用鼠标点击 |
| `render-time` | int/String | `2147483647` | 组件显示时长(tick, 1秒=20tick). 仅 `no-pointer: true` 时生效. 设为 `animtime` 时, 播完所有动画后自动关闭HUD |
| `origin` | String | `left-top` | 坐标原点，决定 x/y 的参考位置 |

HUD 模式(`no-pointer`)下 `input` 类型组件不支持, 会被跳过. 按钮点击依赖 VexView 的 `ButtonClickEvent`

### 坐标原点 (origin)

| 原点值 | 说明                      |
|--------|-------------------------|
| `left-top` | 左上角(默认). x 向右, y 向下     |
| `left-bottom` | 左下角. x 向右, y 向上         |
| `left-center` | 左侧居中. x 向右, y 从中心上下偏移   |
| `right-top` | 右上角. x 从右向左, y 向下       |
| `right-bottom` | 右下角. x 从右向左, y 向上       |
| `right-center` | 右侧居中. x 从右向左, y 从中心上下偏移 |
| `center-top` | 正上方居中. x 从中心左右偏移, y 向下  |
| `center-bottom` | 正下方居中. x 从中心左右偏移, y 向上  |
| `center-center` | 正中心                     |

顶层 `origin` 是窗口和组件的共同默认值。`window.origin` 只覆盖窗口自身的原点。每个组件也可以单独指定 `origin`，不继承 `window.origin`。

- 窗口以客户端屏幕为父容器，普通 GUI 组件以窗口为父容器。HUD 组件直接使用屏幕，忽略 `window`。
- 右侧和底部原点的正偏移指向容器内侧。居中时先对齐组件与父容器的中心，再向右、向下偏移。计算时包含组件自身宽高。
- 只有 `window.x`、`window.y` 单独写 `-1` 会保留 VexView 的自动居中语义。组件的 `-1` 仍是普通偏移量。

下面的窗口在屏幕正中，标题相对窗口顶部居中，关闭按钮距窗口右上角 5 个坐标单位。

```yaml
origin: left-top
window:
  title: '[local]bg.png'
  origin: center-center
  x: 0
  y: 0
  width: 60vw
  height: 70vh
groups:
  main:
    title:
      type: text
      origin: center-top
      y: 10px
      width: '(100% - 60px)'
      height: auto
      wrap: true
      text: ['欢迎，%player_name%']
    close:
      type: button
      assets: '[local]close.png'
      origin: right-top
      x: 5px
      y: 5px
      width: 16px
      height: 16px
```

每次打开时为玩家创建独立的布局。收到窗口尺寸变化事件时重新计算尺寸和位置，正在播放的动画保留进度，限时 HUD 不重置倒计时。窗口几何变化或修改输入框需要重新打开 GUI，插件会保留 VexView 已同步的输入内容，不重复执行 `onOpen`。

### 单位

`x` `y` `width` `height` 支持以下单位

| 单位 | 示例            | 说明 |
|------|---------------|------|
| `px` | `100` 或 `100px` | VexView 坐标单位（默认），受客户端 GUI 缩放影响 |
| `%` | `50%` | `x`、`width` 按父容器宽度，`y`、`height` 按父容器高度 |
| `vw` | `50vw`        | 相对于屏幕宽度 |
| `vh` | `50vh`        | 相对于屏幕高度 |
| `mw` | `50mw` | 当前组件原始宽度的 50%，单独写 `mw` 等于 `100mw` |
| `mh` | `50mh` | 当前组件原始高度的 50%，单独写 `mh` 等于 `100mh` |

支持小数、括号、四则运算和混合单位，如 `12.5%`、`(50 + 10)%`、`(50% - 10px)`、`100vw - 20px`。`vw` 和 `vh` 始终使用屏幕尺寸，即使它们出现在另一个轴的表达式中。

除自动测量的文本外，组件必须提供宽高。最终宽高四舍五入后必须大于零。坐标允许负数。错误单位、非法原点、无效引用、除零等错误会记录在控制台，打开失败或动态修改失败时保留原界面。

### 按原图尺寸布局

`mw` 和 `mh` 始终取素材原始尺寸。原图为 320×180 时，下面的 `logo` 居中显示为 160×90。`x`、`y`、`width`、`height` 和滑动动画的起点、终点都能使用这两个单位。

```yaml
groups:
  main:
    logo:
      type: image
      assets: '[local]icons/logo.png'
      origin: center-center
      width: 50mw
      height: 50mh
```

如果要让图片宽度随窗口变化并保持原图比例，可以把上面两行尺寸改成 `width: '50%'` 和 `height: 'main.logo.width * mh / mw'`。其他组件也可以引用 `main.logo.mw`、`main.logo.mh` 取得原图的 320、180，或用 `main.logo.width`、`main.logo.height` 取得布局宽高。

- `[local]icons/logo.png` 的客户端文件需要在服务端 `plugins/AerVexUI/assets/icons/logo.png` 放一份同路径副本。插件在启动和 `/aervexui reload` 时读取图片头，缓存尺寸。更新图片后重载并重新打开即可。该目录只用于读取尺寸，不向客户端分发贴图。
- `[base64]` 图片可直接读取原始宽高。网络图片和仅存于客户端的图片可以在组件内设置 `original-width: 320`、`original-height: 180`，无需服务端副本。插件不会联网下载图片。
- 两个 `original-*` 字段按轴独立覆盖自动测量值，支持正整数或 `auto`。仅在用到原始尺寸时才需要对应的值。获取失败会提示配置错误并保留原界面。
- `image` 和 `button` 使用 `assets`，按钮悬停图不影响尺寸。窗口使用 `window.title` 背景图，也可在 `window` 下设置 `original-width`、`original-height`。文本取占位符替换后、应用 `scale` 且尚未自动换行的估算宽高。色块原图为 1×1。输入框没有固有尺寸，需要显式提供对应值。
- `-create` 和 `-set` 支持 `--original-width`、`--original-height`。例如 `-set -g main -r logo --width 75mw --height 75mh`。更换图片后，自动测量会跟随新图片，显式覆盖值一直生效，直到改为 `auto`。

### 组件通用字段

所有组件都支持以下字段：

| 字段 | 类型 | 说明                                   |
|------|------|--------------------------------------|
| `origin` | String | 组件原点，未写时继承顶层 `origin` |
| `x` | String | X 坐标                           |
| `y` | String | Y 坐标                           |
| `width` | String | 宽度                             |
| `height` | String | 高度                             |
| `type` | String | 组件类型 `image`、`button`、`text`、`input`、`color` |
| `event` | Object | 事件定义 (内联或引用)                         |
| `color` | String | 色块颜色(十六进制, 如 `#FF5500`), 仅 `type: color` 时生效 |
| `opacity` | double | 色块透明度 `0.0`~`1.0`, 默认 `1.0`, 仅 `type: color` 时生效 |
| `animation` | Object | 动画配置, 详见[动画系统](#动画系统-animation)章节 |

---

## 组件类型

### image - 图片组件

```yaml
logo:
  x: '10'
  y: '10'
  width: '50'
  height: '50'
  assets: '[local]logo.png'
  type: 'image'
```

| 字段 | 说明                            |
|------|-------------------------------|
| `assets` | 组件素材 |

### button - 按钮组件

```yaml
confirm_btn:
  x: '60'
  y: '100'
  width: '80'
  height: '20'
  assets: '[local]btn_normal.png'
  assets2: '[local]btn_hover.png'
  type: 'button'
  text: '确认'
  name: 'confirm'
  event:
    onClick:
      - '-msg 你点击了按钮'
```

| 字段 | 说明          |
|------|-------------|
| `assets` | 按钮默认状态贴图url |
| `assets2` | 按钮悬停状态贴图url |
| `text` | 按钮显示文本      |
| `name` | 按钮内部名称      |

### text - 文本组件

```yaml
title_text:
  x: '10'
  y: '10'
  width: '180'
  height: '20'
  type: 'text'
  text:
    - '§6§l标题'
    - '&7副标题内容'
  scale: 1.2
```

| 字段 | 说明 |
|------|------|
| `text` | 文本内容列表，每项为一行 |
| `scale` | 正数，默认 `1.0`，GUI、静态和动画 HUD 使用相同缩放 |
| `width`、`height` | 布局框尺寸，省略或写 `auto` 时根据占位符替换后的文本和缩放估算 |
| `text-align` | 文本块水平对齐，`left`、`center` 或 `right`，默认跟随原点横轴 |
| `vertical-align` | 文本块垂直对齐，`top`、`center` 或 `bottom`，默认跟随原点纵轴 |
| `wrap` | 默认 `false`。设为 `true` 且给定宽度时，按字符换行，保留颜色和样式 |

VexText 不提供字形裁剪。宽高用于布局和对齐，缩放由 `scale` 控制。测量使用服务端 Minecraft 字体度量、常见中文字符宽度估算和多行行距。自定义字体或客户端资源包可能产生偏差。多行文本整体对齐，按最长行估算块宽。

### input - 输入框组件

```yaml
search_box:
  x: '20'
  y: '50'
  width: '160'
  height: '20'
  type: 'input'
  maxString: 50
  id: 0
  text: '默认文本'
```

| 字段 | 说明 |
|------|------|
| `maxString` | 最大输入字数，默认 `50` |
| `id` | 输入框 ID，同一 GUI 内不可重复 |
| `text` | 预置文本内容 |

### color - 色块组件

纯色矩形背景, 运行时自动生成1x1像素图片并拉伸到指定宽高, 支持透明度

```yaml
bg_block:
  x: '10'
  y: '10'
  width: '180'
  height: '30'
  type: 'color'
  color: '#3366FF'
  opacity: 0.7
```

| 字段 | 类型 | 默认值 | 说明 |
|------|------|--------|------|
| `color` | String | - | 色块颜色, 十六进制格式如 `#FF5500`, 必填 |
| `opacity` | double | `1.0` | 透明度, 范围 `0.0`(完全透明)~`1.0`(完全不透明) |

色块组件底层实现为带alpha通道的1x1 PNG图片, 通过VexImage渲染, 因此支持所有VexImage的特性(如动画)

---

## 表达式

`x`、`y`、`width`、`height` 字段支持数学表达式，可以引用其他组件的属性.
- VexView坐标系：X轴向右增大，Y轴向下增大，原点为 GUI 左上角
- 布局使用独立的算术解析器，在 JDK 8 和 17 上都不需要 JavaScript 引擎。事件 `--if` 仍使用单独的脚本引擎。

### 引用语法

```
分组id.组件id.属性
```

可引用的属性包括 `x`、`y`、`width`（或 `w`）、`height`（或 `h`）、`mw`（原始宽度）和 `mh`（原始高度）。

### 示例

```yaml
groups:
  main:
    header:
      x: '10'
      y: '10'
      width: '180'
      height: '20'
      type: 'text'
      text: ['标题']

    content:
      x: '10'
      y: '(main.header.y + main.header.height + 10)'
      width: '180'
      height: '100'
      type: 'text'
      text: ['内容区域']

    footer:
      x: '(main.content.x + main.content.width - 80)'
      y: '(main.content.y + main.content.height + 5)'
      width: '80'
      height: '20'
      type: 'button'
      assets: '[local]btn.png'
      text: '确定'
```

支持的运算符：`+`、`-`、`*`、`/`，支持括号 `()` 控制优先级

组件可以引用声明在后面的组件。`x`、`y` 引用的是单位换算后、原点转换前的逻辑偏移，不包含动画位移。相同原点下引用另一个组件的 `x` 不会重复镜像。不同原点之间引用时，数值仍由引用方的原点解释。`width`、`height` 引用布局尺寸。依赖按字段求值，禁止循环引用。

例如宽度为 200 的窗口中，`main.header.width` 为 `50%` 时，`main.header.width + 5px` 等于 105。调整 `header` 的宽度后，引用它的组件会自动重新布局。

---

## 占位符

以下变量可用于 `text`、按钮的 `name`、`assets` / `assets2`、窗口背景 `title`、输入框初始文字以及 `-msg`、`-cmd`、`-console`、`-open`、`-close` 的参数.

| 占位符 | 说明           |
|--------|--------------|
| `%player%`、`{player}`、`%player_name%` | 玩家名称         |
| `%player_displayname%` | 玩家显示名        |
| `%player_health%` | 玩家当前血量(int)  |
| `%player_level%` | 玩家经验等级       |
| `%player_x%` | 玩家 X 坐标(int) |
| `%player_y%` | 玩家 Y 坐标(int) |
| `%player_z%` | 玩家 Z 坐标(int) |
| `%player_world%` | 玩家所在世界名      |

### 使用 PlaceholderAPI

1. 在运行 AerVexUI 的 Bukkit 服安装 PlaceholderAPI 和所需扩展, 重启服务器. 已有 PlaceholderAPI 时, 新增或更新扩展后可执行 `/papi reload` 和 `/aervexui reload`
2. 用 `/papi parse me %vault_eco_balance%` 检查变量. 这个例子需要 Vault 扩展和经济插件, 也可换成自己插件注册的变量
3. 在组件里直接写 `%标识符_参数%`, 重新打开 UI 查看结果. 动画播放时不会每帧重新请求变量

```yaml
balance:
  type: text
  x: 10
  y: 12
  text:
    - '玩家 %player%'
    - '余额 %vault_eco_balance%'
```

```yaml
event:
  onClick:
    - '-msg &a%player% 的余额为 %vault_eco_balance%'
    - '-console aersign open %player%'
```

`%player%` 和 `{player}` 始终取当前玩家真实名. 其他变量先交给 PlaceholderAPI, 未安装、扩展报错或未识别时再用上表内置值. 其他未知变量保留原文. 控制台命令只使用可信的变量, 不要将玩家可以自由编辑的文字拼入命令.

---

## 事件系统

### 事件类型

| 事件 | 触发时机                 | 支持组件               |
|------|----------------------|--------------------|
| `onClick` | 鼠标点击组件               | button             |
| `onType` | 任意非移动键按下             | 所有(通过 GUI 内组件监听)   |
| `onType_<key>` | 指定按键按下               | 所有                 |
| `onOpen` | 普通 GUI 首次打开时 | 所有 |
| `onClose` | GUI 关闭时              | 所有                 |
| `onOver` | 鼠标悬停(仅 HoverText 显示) | 所有(通过 VexHoverText) |

### 按键映射（onType支持的key）

`escape`、`1`-`0`、`backspace`、`tab`、`enter`、`lshift`、`rshift`、`lalt`、`space`、`f1`-`f12`、`up`、`down`、`left`、`right`

注意：VexView 不监听 WASD 移动键，因此 `onType_w`、`onType_a`、`onType_s`、`onType_d` 无法使用

### 事件定义方式

**方式一：内联定义**

```yaml
my_button:
  # ...
  event:
    onClick:
      - '-msg 你好'
```

**方式二：引用 events 节**

```yaml
my_button:
  # ...
  event: 'events.my_event'

events:
  my_event:
    onClick:
      - '-msg 你好'
```

**方式三：引用其他组件的事件**

```yaml
my_button:
  # ...
  event: 'main.other_button.onClick'
```

格式：`分组id.组件id.事件类型`

---

## 命令列表

事件中可使用的命令按顺序由上到下执行

### -open 和 -close 打开、关闭界面

两条命令只操作触发事件的玩家。UI ID 使用 `ui` 目录下不带 `.yml` 的文件名，例如 `shop.yml` 对应 `shop`。省略 ID 时使用触发该事件的 UI ID。

| 命令 | 效果 |
|------|------|
| `-open shop` | 打开 `shop`。目标不存在或布局无效时保留原界面 |
| `-open` | 重新打开当前 UI，从配置重新构建组件并播放入场动画 |
| `-close shop` | 仅当玩家当前打开的 UI 是 `shop` 时关闭 |
| `-close` | 关闭当前 UI，HUD 会同时移除该界面的所有组件 |

```yaml
event:
  onClick:
    - '-open shop'
  onType_escape:
    - '-close'
```

`-open` 可以在普通 GUI 和 HUD 之间切换。普通 GUI 的 `onClose` 可以使用 `-open` 重新打开刚关闭的界面。为避免反复打开，在 `onOpen` 中直接打开自身会被忽略。

### -set 设置组件属性

```yaml
- '-set -g 分组id -r 组件id --url "<新URL>" --x "10" --y "20"'
```

`-g` 和 `-r` 必填。`-set` 和 `-create` 的 `--x`、`--y`、`--width`、`--height`、`--origin` 与 YAML 使用相同规则。含空格的值要用引号包裹。还可使用 `--url`、`--url2`、`--name`、`--text`、`--scale`、`--wrap`、`--text-align`、`--vertical-align` 等类型对应的参数。

```yaml
- '-set -g main -r close --origin right-top --x "10px" --width "25% - 5px"'
```

修改仅作用于当前玩家。组件与依赖它的位置、尺寸会立即刷新，HUD 会使用原 ID 更新。`-refresh` 和 `-vis` 会按当前屏幕尺寸重新计算。

### -create 创建组件

```yaml
- '-create -g 分组id -r 组件id --type "button" --assets "[local]btn.png" --x "10" --y "20" --width "80" --height "20" --text "按钮" --event "events.my_event"'
```

同组同 ID 的组件会在新布局验证通过后被替换。动态创建及修改只对本次打开有效。

通过 `-create` 创建的组件不在原始配置中，因此无法直接定义 event. 可通过以下方式指定：
- `--event eventId`：引用 `events` 节中定义的事件
- `--event 分组id.组件id.eventType`：复用其他组件的事件

组件ID(`reactId`)在同一 GUI 内应唯一. 如果 `-create` 创建了与已有组件相同分组和 ID 的组件，会先删除旧组件再创建新组件

由于 `OpenedVexGui.addDynamicComponent()` 限制动态添加的组件如果assets非[local]来源，图片不会显示. 因此 `-create` 和 `-vis true` 操作的组件assets应使用 `[local]`

### -delete 删除组件

```yaml
- '-delete -g 分组id -r 组件id temp'
- '-delete -g 分组id -r 组件id forever'
```

- `temp`：临时删除，下次打开 UI 时会根据配置文件重新表现
- `forever`：永久删除，直到插件重载才会重新表现

删除记录按玩家和 UI 隔离。`forever` 在重载后再次打开时恢复，`temp` 在下次打开时恢复。

### -refresh 刷新组件

```yaml
- '-refresh -g 分组id -r 组件id'
```

一般用于 assets URL 内容变更后刷新显示. 执行时会移除再重新添加组件

### -vis 设置组件可见性

```yaml
- '-vis -g 分组id -r 组件id true'
- '-vis -g 分组id -r 组件id false'
- '-vis -g 分组id -r 组件id show'
- '-vis -g 分组id -r 组件id hidden'
```

`true` = `show` = 显示，`false` = `hidden` = 隐藏

由于 `OpenedVexGui.addDynamicComponent()` 限制动态添加的组件如果assets非[local]来源，图片不会显示. 因此 `-create` 和 `-vis true` 操作的组件assets应使用 `[local]`

### -console 控制台执行命令

```yaml
- '-console say 服务器公告'
- '-console give %player_name% diamond 1'
```

以控制台身份执行命令

### -cmd 玩家执行命令

```yaml
- '-cmd default spawn'
- '-cmd op gamemode creative %player_name%'
```

- `default`：以玩家当前权限执行
- `op`：临时提升为op权限执行，执行后恢复原权限

### -msg 发送消息

```yaml
- '-msg &a操作成功！'
- '-msg 你好，%player_name%'
```

向触发事件的玩家发送消息

---

## 动画系统 (Animation)

`image`、`button`、`color` 和 `text` 支持滑动动画。打开时直接显示起始位置，`input` 不支持动画。

### render-time: animtime

当HUD模式的UI设置 `render-time: animtime` 时, 所有组件动画播完后会自动关闭HUD, 无需手动指定显示时长

```yaml
no-pointer: true
render-time: animtime  # 动画播完自动关闭
```

### 动画配置

动画配置写在组件的 `animation` 字段下, 使用 `onOpen` 定义打开时的动画序列

```yaml
banner:
  x: '100'
  y: '50'
  width: '200'
  height: '40'
  type: 'image'
  assets: '[local]banner.png'
  animation:
    onOpen:
      - type: slide
        from-x: left
        from-y: target
        to-x: target
        to-y: target
        duration: 20
        easing: ease-out
```

### onOpen 动画步骤

`onOpen` 是一个列表, 每个元素为一个动画步骤, 按顺序执行. 支持多段串联

```yaml
animation:
  onOpen:
    - type: slide          # 第1段: 从左侧滑入
      from-x: left
      to-x: target
      duration: 20
      easing: linear
    - type: wait            # 第2段: 原地停留3秒
      duration: 60
    - type: slide           # 第3段: 向右侧滑出
      from-x: target
      to-x: right
      duration: 20
      easing: ease-in
```

### 动画步骤字段

| 字段 | 类型 | 默认值 | 说明 |
|------|------|--------|------|
| `type` | String | `slide` | 步骤类型. `slide`=滑动, `wait`=原地停留(便捷写法) |
| `from-x` | String | 上一步终点 | 起始X位置, 详见[特殊位置值](#特殊位置值) |
| `from-y` | String | 上一步终点 | 起始Y位置 |
| `to-x` | String | 组件配置位置 | 目标X位置 |
| `to-y` | String | 组件配置位置 | 目标Y位置 |
| `duration` | int | `20` | 动画持续时长(tick, 1秒=20tick) |
| `easing` | String | `linear` | 缓动函数, 详见[缓动函数](#缓动函数-easing) |
| `easing-args` | List | - | 缓动函数参数, 仅 `cubic-bezier` 时需要 |
| `delay` | int | `0` | 延迟执行(tick) |

### 特殊位置值

动画坐标和组件使用相同的单位、表达式与原点。特殊方向只允许用于对应的轴。

| 值 | 说明 |
|------|------|
| `target` | 组件配置文件中的x/y值(即组件的"家") |
| `left` | 父容器左侧外面, 等价于 `-组件宽度` |
| `right` | 父容器右侧外面，等价于 `父容器宽度+1` |
| `top` | 父容器上方外面, 等价于 `-组件高度` |
| `bottom` | 父容器下方外面，等价于 `父容器高度+1` |
| 数字或表达式 | 相对组件原点的偏移，如 `300`、`50%`、`10vw - 5px` |

GUI 的 `left/right/top/bottom` 表示窗口外侧，HUD 表示屏幕外侧。方向值按实际边界计算，不受 `origin` 镜像影响。

### 缓动函数 (Easing)

| 值 | 效果 |
|------|------|
| `linear` | 匀速(默认) |
| `ease-in` | 先慢后快(三次方) |
| `ease-out` | 先快后慢(三次方) |
| `ease-in-out` | 两头慢中间快(三次方) |
| `cubic-bezier` | 自定义贝塞尔曲线, 需配合 `easing-args` |

#### cubic-bezier 用法

```yaml
easing: cubic-bezier
easing-args: [0.25, 0.1, 0.25, 1.0]  # [x1, y1, x2, y2]
```

四个参数分别对应贝塞尔曲线的两个控制点P1(x1,y1)和P2(x2,y2), P0固定为(0,0), P3固定为(1,1). 参数范围 x: 0~1, y: 可超出0~1

推荐试试这些:
- `[0.0, 0.0, 1.0, 1.0]` ≈ linear
- `[0.42, 0.0, 1.0, 1.0]` ≈ ease-in
- `[0.0, 0.0, 0.58, 1.0]` ≈ ease-out
- `[0.42, 0.0, 0.58, 1.0]` ≈ ease-in-out

### 典型动画示例

**匀速1秒进入 → 停留3秒 → 匀速1秒出**

```yaml
no-pointer: true
render-time: animtime

groups:
  main:
    notice:
      x: '100'
      y: '50'
      width: '200'
      height: '30'
      type: 'color'
      color: '#FF5500'
      opacity: 0.8
      animation:
        onOpen:
          - type: slide
            from-x: left
            to-x: target
            duration: 20
            easing: linear
          - type: wait
            duration: 60
          - type: slide
            from-x: target
            to-x: right
            duration: 20
            easing: linear
```

**从底部弹入带缓动**

```yaml
animation:
  onOpen:
    - type: slide
      from-x: target
      from-y: bottom
      to-x: target
      to-y: target
      duration: 15
      easing: ease-out
```

---

## 条件判断

### --if 条件

```yaml
- '--if player.hasPermission("aervexui.use")'
- '-msg 你有权限'
```

`--if` 通过 Nashorn 或兼容的 JavaScript 引擎执行。引擎不可用时条件为假。支持以下变量。

| 变量 | 类型 | 说明 |
|------|------|------|
| `player` | `Player` | 触发事件的玩家对象 |
| `Bukkit` | `Bukkit` | Bukkit 静态工具类 |
| `plugin` | `AerVexUI` | 插件实例 |

示例：

```yaml
- '--if player.getLevel() >= 10'
- '--if player.isOp()'
- '--if player.getHealth() > 5'
- '--if player.hasPermission("vip.rank3")'
```

### --else 否则

```yaml
- '--if player.isOp()'
- '-msg 你是管理员'
- '--else'
- '-msg 你不是管理员'
```
相当于
```java
if (player.isOp()) {
    player.sendMessage("你是管理员");
} else {
    player.sendMessage("你不是管理员");
}
```

### --exitif 结束条件块

```yaml
- '--if player.isOp()'
- '-msg 管理员消息'
- '--exitif'
- '-msg 这条消息不受 if 影响'
```
相当于
```java
if (player.isOp()) {
    player.sendMessage("管理员消息");
}
player.sendMessage("这套消息不受 if 影响");
```

`--exitif` 终止最近的 `--if` 块. 如果不加 `--exitif`，后续所有命令都在该 `--if` 内部执行

### 嵌套条件

条件支持嵌套，通过栈管理：

```yaml
- '--if player.isOp()'
- '--if player.getLevel() >= 50'
- '-msg 高级管理员'
- '--else'
- '-msg 普通管理员'
- '--exitif'
- '--exitif'
- '-msg 不受任何条件影响'
```
相当于
```java
if (player.isOp()) {
    if (player.getLevel() >= 50) {
        player.sendMessage("高级管理员");
    } else {
        player.sendMessage("普通管理员");
    }
}
player.sendMessage("不受任何条件影响")
```

---

## 完整配置示例

```yaml
window:
  title: '[local]menu_bg.png'
  x: -1
  y: -1
  width: 250
  height: 200
  closable: true

groups:
  header:
    title:
      x: '25'
      y: '10'
      width: '200'
      height: '20'
      type: 'text'
      text:
        - '§6§l服务器菜单'
      scale: 1.5

    player_info:
      x: '25'
      y: '(header.title.y + 30)'
      width: '200'
      height: '30'
      type: 'text'
      text:
        - '§7玩家: §f%player_name%'
        - '§7等级: §f%player_level%  §7血量: §c%player_health%'

  buttons:
    warp_btn:
      x: '25'
      y: '(header.player_info.y + 40)'
      width: '90'
      height: '25'
      assets: '[local]btn_normal.png'
      assets2: '[local]btn_hover.png'
      type: 'button'
      text: '传送大厅'
      event:
        onClick:
          - '-cmd default spawn'
          - '-msg &a已传送到大厅'

    shop_btn:
      x: '(buttons.warp_btn.x + buttons.warp_btn.width + 15)'
      y: '(buttons.warp_btn.y)'
      width: '90'
      height: '25'
      assets: '[local]btn_normal.png'
      assets2: '[local]btn_hover.png'
      type: 'button'
      text: '商店'
      event:
        onClick:
          - '-cmd default shop'

    admin_btn:
      x: '25'
      y: '(buttons.warp_btn.y + buttons.warp_btn.height + 10)'
      width: '200'
      height: '25'
      assets: '[local]btn_admin.png'
      assets2: '[local]btn_admin_hover.png'
      type: 'button'
      text: '管理面板'
      event:
        onClick:
          - '--if player.isOp()'
          - '-create -g admin -r panel --type "text" --x "25" --y "140" --width "200" --height "30" --text "§c管理面板已打开"'
          - '--else'
          - '-msg §c需要管理员权限'
          - '--exitif'

  footer:
    close_btn:
      x: '(250 - 90 - 15)'
      y: '(200 - 25 - 10)'
      width: '90'
      height: '25'
      assets: '[local]btn_close.png'
      assets2: '[local]btn_close_hover.png'
      type: 'button'
      text: '关闭'
      event:
        onClick:
          - '-vis -g buttons -r admin_btn hidden'

    title_bg:
      x: '25'
      y: '10'
      width: '200'
      height: '20'
      type: 'color'
      color: '#336699'
      opacity: 0.5

events:
  admin_panel_event:
    onClick:
      - '-console say %player_name% 打开了管理面板'
```

### HUD通知动画示例

```yaml
no-pointer: true
render-time: animtime  # 动画播完自动关闭HUD

groups:
  main:
    notice_bg:
      x: '100'
      y: '50'
      width: '200'
      height: '30'
      type: 'color'
      color: '#FF5500'
      opacity: 0.8
      animation:
        onOpen:
          - type: slide
            from-x: left
            to-x: target
            duration: 20
            easing: ease-out
          - type: wait
            duration: 60
          - type: slide
            from-x: target
            to-x: right
            duration: 20
            easing: ease-in

    notice_text:
      x: 'main.notice_bg.x + 10px'
      y: 'main.notice_bg.y + 5px'
      width: '180'
      height: '20'
      type: 'text'
      text:
        - '§f§l欢迎来到服务器!'
      scale: 1.0
      animation:
        onOpen:
          - type: slide
            from-x: '10px - main.notice_bg.width'
            to-x: target
            duration: 20
            easing: ease-out
          - type: wait
            duration: 60
          - type: slide
            from-x: target
            to-x: '100vw + 11px'
            duration: 20
            easing: ease-in
```

---

License: `GPL-3.0` | QQ/VX: `AerMini` | Mail: `aermini@163.com`