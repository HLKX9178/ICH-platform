# Gemini 前端提示词（复制即用）

> 这是**唯一需要粘给 Gemini** 的文件。为什么这么拆、哪些素材该弃用，见 `计划与方案/前端效果参考-使用说明.md`。
> 发送顺序：**§0 建皮肤 → §1 总指令 → 每做一个组件发 §2 对应一条 → 每次交付后发 §3 自检**。
> 同时把这几样交给它：`计划与方案/前端设计规范-复古深色.md`、`docs/api/`（8 份接口文档 + `openapi.yaml`）、`参考资料/前端效果参考/` 下对应那一个 txt。

---

## 0. 先建皮肤（第一条消息）

```text
先不写页面。按 计划与方案/前端设计规范-复古深色.md 建立全局样式层，只产出三个文件：

1. src/styles/tokens.css —— 原样落地规范 §1–§3 的 CSS 变量（颜色、字体、间距、圆角）、
   §5 的动效变量（--dur-*、--ease-*）；变量名保持 --ich-* 前缀不变。
2. src/styles/base.css —— reset、html/body 底色与字体、容器宽度、H1–H3 与正文层级、
   链接与焦点环（2px --ich-gold, focus-visible）、滚动条配色。
3. src/styles/element-override.scss —— 覆盖 html.dark 下的 Element Plus 变量（规范 §7 已给完整片段），
   并在 main.ts 里给 <html> 加 dark 类。

之后再做一个"样式预览页"（仅开发环境可见，如 /_style），把色板、字号层级、按钮四种态、
卡片、输入框、标签、分页、空态各排一行，用来核对。

硬性要求：页面里的颜色、字号、间距、圆角、时长一律引用变量；
禁止任何文件出现十六进制色值（tokens.css 除外）；禁止用 :deep() 逐页改 Element Plus。

做完把三个文件 + 预览页截图发我，我确认配色后再进入页面。
```

---

## 1. 总指令（第二条消息，单独发）

```text
你在为一个非遗主题的课程项目写前端，技术栈固定为 Vue 3 + TypeScript + Vite + Element Plus + ECharts，
不允许更换框架，不允许引入 React。

接口契约在 docs/api/：8 份接口文档 + openapi.yaml。字段、路径、错误码以文档为准，不要自己编。
视觉规范在 计划与方案/前端设计规范-复古深色.md，已经落成 tokens.css，所有样式引用变量，不要自己发明色值。
后端已全部完成并实测通过（117 个测试、119 条接口路径），接口是稳定的，不需要你兜底假数据。

我会陆续给你一些"效果参考"，它们都来自 React 生态（React Bits 组件或整页 3D 提示词）。
你的任务不是"集成这些组件"，而是"把这些视觉效果在 Vue 里重做一遍"。硬性要求：

1. 只输出 .vue 单文件组件（<script setup lang="ts"> + <style scoped>），禁止任何 JSX / React API；
2. 状态与生命周期按这个对应关系翻译：useState→ref/reactive、useEffect→onMounted/watch
   （清理写 onUnmounted）、props→defineProps + withDefaults、DOM ref→template ref；
3. CSS 尽量原样保留，只做作用域隔离，类名不改（方便与参考稿对照）；
4. 动画优先 CSS transition / @keyframes / Web Animations API；framer-motion 的 spring 用
   cubic-bezier 近似；确实不够再说，不要擅自加依赖；
5. 图标一律用 @element-plus/icons-vue；禁止 @hugeicons/*（React 包）；
6. 颜色不要硬编码参考稿里的色值（如 #0C0C0C、#b39dff），改用项目设计变量；
7. 每个组件都必须有 prefers-reduced-motion 分支、键盘可达（Tab/Enter/Esc）、aria-label；
8. 移动端 ≤820px 要有降级方案（横向改纵向、动效减弱、字号与点击区适配）；
9. 禁止使用 picsum.photos 之类外链图片，图片来源只用后端返回的字段或本地占位；
10. 不要新增依赖。若确需（gsap / motion-v），先说明用途、体积、以及不用它时的替代方案，等我确认。

交付每个组件时说明四件事：对应哪个页面、保留了哪些效果、砍掉了哪些、为什么砍。

现在先不要写代码。先回我两样东西：
（1）你对上面 10 条约束的理解，逐条一句话；
（2）你打算怎么拆分页面与组件（只要清单，不要实现）。
```

---

## 2. 追加指令（一次只发一条，做完一个再发下一个）

### 2.1 AI 思考动画 · `<AiThinking>`

```text
做 <AiThinking> 组件，参考 参考资料/前端效果参考/AI对话思考动画.txt（React Bits 的 LatticeLoader）。

用途：AI 对话页在发出问题后、后端 SSE 还没吐出第一个 delta 之前的等待态；拍图识别的 loading 也复用它。

保留：
- 3×3 round 点阵 + orbit 波形，step 90ms，idle 格透明度 0.15；
- 右侧文案与实时计时（"思考中 · 3.2s"）；
- 三态：working（波运行 + 计时）/ done（冻结成对勾，显示总耗时）/ error（叉，红）。

改造：
- 原组件的 3/4 网格、多种 pattern 只留 3×3 orbit，其余删掉，别把配置项全搬过来；
- 计时用 performance.now()，不要在 setInterval 里累加，避免切后台后时间漂移；
- 状态由父组件传入，组件内部不自己判"何时算完成"。

注意：
- 这个组件出现的位置是"等 AI"，别做入场动画，直接显示；
- 收到首个 delta 后要立刻切 done，不能等回答结束才切。
```

### 2.2 分类树 · `<CategoryTree>`

```text
做 <CategoryTree> 组件，参考 参考资料/前端效果参考/分类框效果.txt（React Bits 的 BranchedMenu）。

用途：项目列表页左侧的十大门类筛选树。数据来自 GET /public/categories（返回树形结构，见 接口文档-heritage.md）。

保留：
- SVG 分支连线 + 展开时的描边动画（drawDuration 400ms，foldDuration 300ms）；
- 选中项高亮（accentColor），父节点折叠/展开的状态记忆。

改造：
- 原稿只演示了两级，我们的分类可能有二到三级：缩进和分支线必须按层级累计计算，不要写死 indent/trunk；
- 图标换 @element-plus/icons-vue，没有合适图标就用纯文字节点；
- 选中后向上 emit 一个 categoryId，由页面去调 /public/projects?categoryId=，组件不发请求。

注意：
- 分类数可能 10 个门类 × 若干子类，首屏默认只展开第一层，其余折叠；
- 键盘要能走：上下移动、Enter 选中、左右折叠展开；
- 窄屏（≤820px）时这个树改为抽屉/折叠面板，不要横向溢出。
```

### 2.3 图墙 · `<AccordionGallery>`

```text
做 <AccordionGallery> 组件，参考 参考资料/前端效果参考/Accordion Gallery.txt。

用途：项目详情页的图墙、作品详情页的图集、传承人主页的"最近作品"横排。

保留：
- 悬停展开（expandRatio 0.52）、折叠态灰度、展开态彩色；
- 轻微 3D 倾斜（tilt 8deg），展开后回正；
- caption（标题条 + 文字）渐进显现，stagger 0.06s。

改造（重点）：
- 原文依赖 gsap，这里**不要用 gsap**：用 CSS transition + transform 实现，纵向压缩用 scaleY
  或 flex-basis 过渡，倾斜用 transform: perspective() rotateY()；
- 图片地址来自后端字段（项目的 images / 作品的 images），不要用示例里的 picsum 图；
- 图片必须 lazy 加载，并给容器固定宽高比（如 3:4）防止 CLS。

注意：
- hover 与 click 都要能展开（触屏没有 hover）；
- 焦点态要有可见 ring，键盘 Tab 到某一格按 Enter 也能展开；
- ≤820px 改为纵向堆叠或横向滚动，不做展开动画；
- 图片加载失败要有占位底色，不要显示破图图标。
```

### 2.4 AI 输入框 · `<AiPromptBar>`

```text
做 <AiPromptBar> 组件，参考 参考资料/前端效果参考/提示词输入框（按需留下需要的效果）.txt。

用途：AI 对话页底部输入框；拍图识非遗页的追问框也复用它。

保留：
- 自适应高度（最多 5 行后内部滚动）；
- 发送按钮的箭头↔停止方块形变（含 squash 0.12、tilt 8deg、pressScale 0.96）；
- 附件 chips：只接受图片，最多 3 张，读成 data URL 放进请求的 images 字段；
- Enter 发送、Shift+Enter 换行。

砍掉（后端没有对应能力，做了就是假交互）：
- 模型选择器、effort 强度滑杆、@ 引用菜单、/ 命令菜单、语音按钮 —— 全部去掉。

注意（这条很重要）：
- 请求头不要设置 Accept: text/event-stream。服务端返回值本身就会输出 SSE；
  一旦把 Accept 钉死，参数校验失败时拿不到 JSON 错误体，会变成 406（见 接口文档-ai.md §3.1）；
- 流式用 fetch POST + ReadableStream 读，不用 EventSource（它带不了 Authorization 和 body）；
- 生成中按钮变"停止"，点击要真的中断请求（AbortController），不是只改 UI；
- 输入为空且无附件时发送键置灰，不要发空请求。
```

### 2.5 收藏 · `<FavoriteHeart>`

```text
做 <FavoriteHeart> 组件，参考 参考资料/前端效果参考/点赞效果.txt（React Bits 的 PulseHeart）。

语义改造：这是"收藏"，不是"点赞"。我们没有点赞功能，不要出现点赞数、点赞列表。

行为：
- 初始态必须来自 GET /api/favorites/state?businessType=&businessId=（见 接口文档-interaction.md），
  不要用 localStorage 或本地布尔值猜；
- 点击收藏 → POST /api/favorites；已收藏再点 → 取消（走对应 delete 接口）；
- 心形脉冲动画只在"收藏成功"那一次播放；取消收藏不播，避免误以为又收藏了；
- 请求进行中禁用点击，防连点重复提交（后端会返 40905 已存在）；
- 未登录点击 → 401 后跳登录，登录回来要回到原页面并恢复当前对象。

注意：商品只支持收藏、不支持评论，别顺手加评论入口。
```

---

## 3. 收尾自检（每交一个组件发一次，可选但很有效）

```text
按下面 8 条自检你刚交付的组件，逐条回答"通过 / 不通过 + 原因"，不通过的直接改：

1. 有没有出现 .jsx、React.、useState、@hugeicons、three 这些字样？
2. 有没有新增依赖？对照白名单（CSS 动画、IntersectionObserver、Web Animations、
   @element-plus/icons-vue 允许；gsap、motion-v 需我确认；react/hugeicons/three 禁止）。
3. prefers-reduced-motion 分支在哪里？关闭动效后状态反馈还在吗？
4. aria-label、键盘 Tab/Enter/Esc 是否都能走通？
5. 375px 宽下会不会溢出、遮挡、按钮点不到？
6. 图片是否全部来自接口字段或本地占位？有没有残留 picsum.photos？
7. 组件里有没有自己发请求？应该由页面负责取数、组件只接收 props + emit。
8. 有没有硬编码参考稿的颜色值？设计变量在哪里？
```
