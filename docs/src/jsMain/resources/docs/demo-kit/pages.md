---
sidebar_position: 2
---

# Pages and blocks

Every page of a demo site is the same frame filled with different content: **one** `DemoPage` element
class for the whole site, not one class per page. Ninety pages do not need ninety tags — they differ in
content, not in chrome.

## The page frame

```mermaid
flowchart TB
  DP["DemoPage<br/>(one class, every page)"] --> HEAD["header: h1 · summary · links row"]
  DP --> BODY["body: vaadin-vertical-layout theme=&quot;spacing&quot;"]
  BODY --> S["sectionBlock"]
  S --> ST["title + hint (hint empty → line hidden)"]
  S --> SB["section body"]
  SB --> PR["paragraph / bulletList / codeText"]
  SB --> EX["exampleBox → vaadin-card"]
  EX --> CH["row / col / Readout"]
```

```kotlin
val page = newPage()
page.setTitle(current.pageTitle)
page.setSummary(current.summary)
page.addLink(anchor("API reference", apiUrl))     // the links row under the summary
page.body.append(section.root)                    // the body slot the page fills
```

| Member | Meaning |
| --- | --- |
| `body` | the block pages append sections to — a `vaadin-vertical-layout` with `theme="spacing"` |
| `setTitle` / `setSummary` | the `h1` and the lead paragraph of the page |
| `addLink(node)` | appends to the horizontal links row; the frame owns its layout |

`body` is a layout component, not a plain `div`, for one reason: a page stacks several section blocks,
each of which is itself a vertical layout. Boxes that stack without a gap end up touching — a card's
bottom edge against the next section's title. The gap belongs to the container, so a page does not put a
margin on every section it creates.

`DemoPage` is a **container**, not a base class: a page creates it, fills `body` and translates its own
strings. Nothing extends it.

## Blocks

The blocks cover what a documentation page actually says: a paragraph of prose, a heading, a code
fragment, a bullet list, an example box, and a titled section. `paragraph()` and `heading(level)` take
no text on purpose — the copy is the translation's, so it is bound into the node afterwards (a
`Texts.bind`, or `textContent` on the node you just got), never baked in at construction.

```kotlin
fun paragraph(): HTMLElement                                  // an empty <p>, text bound in afterwards
fun heading(level: Int): HTMLHeadingElement                   // h1–h4, level clamped to that range
fun anchor(text: String, href: String, external: Boolean = false): HTMLAnchorElement
fun codeText(text: String): HTMLElement
fun bulletList(items: List<String>): HTMLElement
fun row(vararg children: Node): HorizontalLayoutElement      // vaadin-horizontal-layout, spacing
fun col(vararg children: Node): VerticalLayoutElement        // vaadin-vertical-layout, spacing
fun exampleBox(caption: String? = null, vararg children: Node): CardElement
fun sectionBlock(): SectionBlock                             // title + hint + body
class Readout(initial: String = "")                          // text updated in place
```

The boxes are Vaadin components — `vaadin-vertical-layout`, `vaadin-horizontal-layout`, `vaadin-card`
with their `padding` / `spacing` variants — not hand-rolled CSS: gaps, padding and the card surface are
the component library's business, and the site styles only typography and the few colours that come from
`Palette`. A section is three nodes that belong together:

```kotlin
val section = sectionBlock()
section.setText(current.sectionTitle, current.sectionHint)   // empty hint hides the line
val explanation = paragraph().apply { textContent = current.explanation }
section.body.append(explanation, exampleBox(current.caption, chip))
page.body.append(section.root)
```

`Readout` is for examples that show their own state: it updates the text in place instead of rebuilding
the node, which is the same rule the whole kit follows.

## Text, and what is not translated

A page owns a text class of its own (`OverviewTexts`, `AttributesTexts`, …) and declares one table for it;
the table is what the nodes bind to, and the switch reaches it without any per-component call. There is
no per-component object in between — the copy is the only thing a page hands its nodes:

```kotlin
private val overviewTexts: Translations<OverviewTexts> = Translations(
    Langs.EN to overviewEnglish,
    Langs.ZH_HANS to overviewChinese,
)

init {
    overviewTexts { setTitle(it.title); setSummary(it.summary) }
    ...
    HtmlTagName.p { overviewTexts { textContent = it.notes } }
}
```

Every node that carries copy registers the block that writes it — and the block runs **once right there**,
with the language already in force, so a node is never built empty and nothing waits for a first switch.
The registrations are **page-wide**, and so is the language: `LanguageState.set(lang)` is the whole switch —
it rewrites every registration once, nesting included — so nobody keeps a list of "the components I
remember", and no page is visited by name. A page built after a switch is correct at binding time, which
is why the layout has nothing to do per page.

A sentence that an inline node splits is not one `textContent`: each text piece is its own node,
created and bound in one call, so `textContent` never has to decide what to drop.

```kotlin
private val sentence: HTMLParagraphElement = HtmlTagName.p {
    +overviewTexts.createTextNode { data = it.sentenceLead }
    +HtmlTagName.code { textContent = "Translations" }
    +overviewTexts.createTextNode { data = it.sentenceTail }
}
```

**Nothing is rebuilt.** A language switch rewrites the nodes the page holds, so scroll position and
whatever the user typed or opened survive. Text derived from data — a member
signature, a resource path, a code snippet — is deliberately not translated: it would be a different
program, not a translation.

## Verifying a page

A demo page is a product page, so "it compiles" is not acceptance. Check it in a browser: the
structure inside the shadow trees, the computed styles (`getComputedStyle`), the number of `[style]`
nodes, and the console. The dom-kit demo does this with Playwright end-to-end tests that also capture a
screenshot per page per theme — the same run that produces the images on the demo site.
