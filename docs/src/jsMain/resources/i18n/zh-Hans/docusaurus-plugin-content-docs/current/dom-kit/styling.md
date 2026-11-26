---
sidebar_position: 5
---

# 样式

组件的样式写在组件自己身上，只有三个去处——而三者之间怎么选，不是口味问题：

| 位置 | 放什么 | 怎么写 |
| --- | --- | --- |
| 节点自己 | 一条普通声明能表达的全部 | `node.inlineStyle.apply { display = Display.flex; padding = Padding(1.5.rem) }` |
| 组件类自己的一份 sheet | 内联表达不了的：`:hover`、`:focus-visible`、`::before`、`@media`、`@supports`、`@keyframes` | 类的 `companion object` 里一份 `CSSStyleSheet`，由 shadow root adopt |
| 多个组件共享的一份 sheet | 重置、主题 token、父容器统一施加给子组件的布局 | 同样的机制，一份 sheet 被多个元素类 adopt |

```mermaid
flowchart LR
  L1["1 · 内联样式<br/>node.inlineStyle"] -->|"写不了 :hover、::before、@media"| L2["2 · 组件类自己的 sheet<br/>companion object，由它的 shadow root adopt"]
  L2 -->|"两个以上组件必须一起变"| L3["3 · 共享 sheet<br/>重置 · 主题 token · 父容器布局"]
  L1 --> EL["渲染出来的元素"]
  L2 --> EL
  L3 --> EL
```


## 类型化的内联样式

`HTMLElement.style` 来自 lib.dom，每个属性都是普通 `String`。`inlineStyle` 是同一个
`CSSStyleDeclaration` 的另一种视图——kotlin-csstype 的 `Properties`——于是元素自己的盒子、配色与排印
都能用真实类型写，不必手拼字符串：

```kotlin
card.inlineStyle.apply {
    display = Display.flex
    padding = Padding(1.5.rem)
    borderRadius = 1.rem
    color = Color("var(--ktjs-accent, #1f6feb)")   // 最后手段：类型表达不了的字符串
}
```

取值来自 `web.cssom` / csstype：`Display.flex`、`1.5.rem`、`Padding(top, horizontal, bottom)`、
`BoxShadow(…)`、`rgb(…)`、`NamedColor.white`（命名色**就是** `Color`，不必写 `"#fff"`）、
`var(hook, fallback)`、`clamp(…)`。这只是同一个对象上的更丰富接口，样式仍然是元素上的普通内联样式。

## Shadow root

```kotlin
fun HTMLElement.attachShadowRoot(mode: ShadowRootMode = ShadowRootMode.open): ShadowRoot

fun HTMLElement.attachStyledShadow(
    vararg styles: CSSStyleSheet,
    mode: ShadowRootMode = ShadowRootMode.open,
): ShadowRoot
```

`attachShadowRoot` 挂上 root；`attachStyledShadow` 做同一件事，并顺手 adopt 给定的 sheet——只要有 CSS 规则
的组件，要的都是后者：

```kotlin
class Card : CustomElementAdapter() {
    private val shadow = attachStyledShadow(HOME_RESET, SHEET)

    companion object {
        private val cardClass = ClassName("card")

        private val SHEET: CSSStyleSheet = cssSheet {
            cardClass { Pseudos.hover { borderColor = `var`(accentHook, `var`(primaryColorHook)) } }
        }
    }
}
```

**每个类一份 sheet，放在该类的 `companion object` 里。** 规则是静态的，所以解析一次、一份 `CSSStyleSheet`
对象服务所有实例——就是 Lit 的 `static styles`，只是放在 Kotlin 存类静态成员的地方。绝不要每个实例建一个
`<style>` 节点：一个四百个单元格的页面会背上四百份同样的文本，并付四百次解析成本。adopt 是一种**共享**
机制，上表那两个层级都用它。

### 以文件形式发布的样式表

来自别人的样式表 —— 一个库把 `theme.css` 和 JS 一起发布 —— 不是拿来复制的文本，而是拿来链接的：

```kotlin
shadow.linkSheets("themes/classic/theme.css")   // 每棵树一个 link，其余交给浏览器
document.installSheets("lumo.css")              // 文档层：token、@font-face、@property
shadow.rehostLinkedSheet("themes/classic/")     // 页面已经链过、按片段找不到完整 URL 的表
```

浏览器按 link 的 href 解析表内所有 `url(…)`、跟随它的 `@import`，并让链同一份文件的所有树共用
一份底层 sheet。反过来把规则文本复制进 `new CSSStyleSheet().replaceSync(…)`，会丢掉这个 base URL、
丢掉所有 `@import`（规范在构造 sheet 里直接忽略）、并把 `url(…)` 留给手写重写 —— 这三件事平台已经
替你做完了。

`installSheets` 是主题里 `:root` 块能生效的前提：自定义属性继承穿过 shadow 边界，所以在文档根上
声明的 token 在它下面的每棵树里都能解析。shadow 树没法替页面注册属性，`@property` 写在 shadow
树的 sheet 里根本不注册 —— 这些都属于文档层。

`rehostLinkedSheet` 针对的是"页面已经加载过、但 URL 组件拼不出来（被哈希或被挂到别的路径）"的表：
按 href 片段找到它，把绝对 href 链进这棵树，并返回那个 link。每棵树一次，不是每次渲染一次。

## 为什么默认 shadow

shadow root 让页面样式表进不来、组件的规则出不去。主题变化从另一侧穿过来，靠的是可继承的自定义属性
——那是唯一会继承的一类值：

```css
:root {
  --ktjs-accent: #1f6feb;
  --ktjs-card-bg: var(--ifm-background-surface-color);
}
```

边界带来两条规矩：

- **属性声明在外面**，即 `:root` / `[data-theme]` 上。组件内部不要写自己的 `[data-theme]` 选择器，也不要
  依赖宿主 class：这些东西都穿不过边界。
- **只有可继承属性穿得过去。** `box-sizing` 不是继承属性，所以 shadow 树里必须重新声明自己的重置；
  `:host { display: block }` 要写在 sheet 里，理由和「`display` 不能写在构造函数里」一样（在那里写属性会抛
  异常）。

只有在组件确实必须复用宿主 CSS 规则时才退回 light DOM，并且要在评审里说明——前缀与自定义属性才是让
light DOM 样式不碍事的凭据。

## 怎么搭这份 sheet

规则本身写成类型化对象，而不是 CSS 文本——这是[类型化样式表](./css-sheet.md)那一页的内容。
