---
sidebar_position: 2
---

# 页面与区块

演示站的每一页都是同一个框架、填不同的内容：整个站点只有**一个** `DemoPage` 元素类，而不是一页一个类。
九十个页面不需要九十个标签 —— 它们差在内容，不差在外框。

## 页面框架

```mermaid
flowchart TB
  DP["DemoPage<br/>（一个类，所有页面）"] --> HEAD["头部：h1 · 摘要 · 链接行"]
  DP --> BODY["body：vaadin-vertical-layout theme=&quot;spacing&quot;"]
  BODY --> S["sectionBlock"]
  S --> ST["标题 + 提示（提示为空则隐藏该行）"]
  S --> SB["区块 body"]
  SB --> PR["paragraph / bulletList / codeText"]
  SB --> EX["exampleBox → vaadin-card"]
  EX --> CH["row / col / Readout"]
```

```kotlin
val page = newPage()
page.setTitle(current.pageTitle)
page.setSummary(current.summary)
page.addLink(anchor("API 参考", apiUrl))     // 摘要下面的链接行
page.body.append(section.root)              // 页面往里填的 body 槽
```

| 成员 | 含义 |
| --- | --- |
| `body` | 页面追加区块的容器 —— 一个带 `theme="spacing"` 的 `vaadin-vertical-layout` |
| `setTitle` / `setSummary` | 页面的 `h1` 与导语段落 |
| `addLink(node)` | 往横向链接行追加；布局由框架负责 |

`body` 是布局组件而不是裸 `div`，只因为一件事：一页会堆好几个 section 区块，而每个区块自己又是纵向
布局。没有间隙地堆盒子，它们就会贴在一起 —— 卡片的底边直接顶到下一个区块的标题。间隙属于容器，所以
页面不必给自己建的每个 section 都加 margin。

`DemoPage` 是**容器**，不是基类：页面创建它、填 `body`、翻译自己的文案。没有东西继承它。

## 区块

区块覆盖文档页真正会说的话：一段正文、一个标题、一段代码、一组列表项、一个示例框、一个有标题的小节。
`paragraph()` 与 `heading(level)` **故意不收文本参数**——文案是翻译的，所以节点建好之后再由
`Texts.bind` 或 `textContent` 填进去，而不是在构造时把字符串焊死。

```kotlin
fun paragraph(): HTMLElement                                  // 空 <p>，文本随后绑定
fun heading(level: Int): HTMLHeadingElement                   // h1–h4，level 越界夹到这段范围
fun anchor(text: String, href: String, external: Boolean = false): HTMLAnchorElement
fun codeText(text: String): HTMLElement
fun bulletList(items: List<String>): HTMLElement
fun row(vararg children: Node): HorizontalLayoutElement      // vaadin-horizontal-layout，spacing
fun col(vararg children: Node): VerticalLayoutElement        // vaadin-vertical-layout，spacing
fun exampleBox(caption: String? = null, vararg children: Node): CardElement
fun sectionBlock(): SectionBlock                             // 标题 + 提示 + body
class Readout(initial: String = "")                          // 就地更新的文本
```

这些盒子是 Vaadin 组件 —— `vaadin-vertical-layout`、`vaadin-horizontal-layout`、`vaadin-card` 加上它们的
`padding` / `spacing` 变体 —— 不是手搓 CSS：间隙、内边距、卡片表面归组件库管，站点只写排版和来自
`Palette` 的那几个颜色。一个 section 是三个必须待在一起的节点：

```kotlin
val section = sectionBlock()
section.setText(current.sectionTitle, current.sectionHint)   // 提示为空就隐藏整行
val explanation = paragraph().apply { textContent = current.explanation }
section.body.append(explanation, exampleBox(current.caption, chip))
page.body.append(section.root)
```

`Readout` 给「要显示自身状态」的示例用：它就地改文本，不重建节点 —— 这也是整个 kit 遵循的同一条规则。

## 文案，以及什么不翻译

每个页面拥有自己的文本类（`OverviewTexts`、`AttributesTexts` ……），binder 只声明一次；切换语言本身
由 `WithI18n` 提供：

```kotlin
override val i18nBinder: I18nBinder<OverviewTexts> = I18nBinder(
    texts(
        Langs.EN to overviewEnglish,
        Langs.ZH_HANS to overviewChinese,
    ),
)

init {
    i18nBinder { setTitle(it.title); setSummary(it.summary) }
    ...
    HtmlTagName.p { i18nBinder { textContent = it.notes } }
}
```

带文案的节点各自登记「由谁来写」的 block，`applyTranslation` 是 `WithI18n` 的**唯一一份默认实现**，
顺着这些 block 走一遍。页面自己不写 `applyTranslation`，只有存在「没有节点承载的文案」时才覆盖它。

一句话中间夹着内联节点时，就不是一个 `textContent` 了：页面把前后两段文案各自持有成 `Text` 节点、按名字
绑定，`textContent` 因此不必去猜该清掉什么。

```kotlin
private val lead: Text = document.createTextNode("")
private val tail: Text = document.createTextNode("")

private val sentence: HTMLParagraphElement = HtmlTagName.p {
    i18nBinder.bind(lead) { data = it.sentenceLead }
    i18nBinder.bind(tail) { data = it.sentenceTail }
    +lead
    +HtmlTagName.code { textContent = "I18nBinder" }
    +tail
}
```

**什么都不重建**：切换语言只就地改写页面持有的节点，所以滚动位置、用户输入或展开的面板都留着。
来自数据的文本 —— 成员签名、资源路径、代码片段 —— 有意不翻译：那是另一个程序，不是译文。

## 验收页面

演示页就是产品页，所以「能编译」不算验收。要在浏览器里看：shadow 树里的结构、计算样式
（`getComputedStyle`）、`[style]` 节点数量、控制台。dom-kit 的演示用 Playwright 端到端测试做这件事，
并且每页每种主题各截一张图 —— 演示站上的那些图片就是同一次运行产出的。
