package io.github.shijianjs.ktjs.dom.demo.page.elements

import io.github.shijianjs.ktjs.dom.element.invoke
import io.github.shijianjs.ktjs.dom.element.unaryPlus
import io.github.shijianjs.ktjs.dom.i18n.I18nBinder
import io.github.shijianjs.ktjs.dom.i18n.Langs
import io.github.shijianjs.ktjs.demo.page.DemoPage
import web.dom.TagName
import web.dom.Text
import web.dom.document
import io.github.shijianjs.ktjs.dom.i18n.Translations
import io.github.shijianjs.ktjs.dom.i18n.invoke
import io.github.shijianjs.ktjs.demo.page.ExampleBox
import io.github.shijianjs.ktjs.demo.page.Row
import io.github.shijianjs.ktjs.demo.page.SectionBlock
import io.github.shijianjs.ktjs.demo.page.ink
import io.github.shijianjs.ktjs.dom.i18n.texts
import io.github.shijianjs.ktjs.vaadin.VaadinTagName
import io.github.shijianjs.ktjs.vaadin.themablemixin.addTheme
import io.github.shijianjs.ktjs.vaadin.button.ButtonVariants
import web.dom.clickEvent
import web.cssom.ClassName
import web.events.addHandler
import web.html.HTMLElement
import web.html.HTMLParagraphElement
import web.html.HtmlTagName

/**
 * `TagName<T>` decides the element type, so a created node needs no cast and no `querySelector`, and a
 * growing list appends instead of rebuilding.
 *
 * The page shows the three spellings: `HtmlTagName.a { … }` for a node whose parent is decided later,
 * `+HtmlTagName.li { … }` for a child created inside the element being built, and the growing list,
 * where `appendChild` is the honest call because the entry is created outside its parent's block.
 */
internal class ElementsPage : DemoPage() {

    override val i18nBinder: I18nBinder<ElementsTexts> = I18nBinder(elementsTexts)

    private val list: HTMLElement = HtmlTagName.ul()

    /**
     * A sentence that carries an inline node — the case `textContent` cannot express and a "replace the
     * text children" helper only pretends to.
     *
     * The copy is **two named [Text] nodes the page owns** ([noteLead], [noteTail]), and the quoted
     * type name between them is an element node ([noteCode]). Each of the three is a `Node`, so each is
     * appended with the same `+` and each registers its own write — the tree the constructor builds is
     * the tree the reader sees (text, code, text), and a language switch rewrites the two text pieces
     * where they are. A helper that rewrote "the node's own text children" would have to decide which
     * text node it means, whether there is one or three, and on which side of the code they sit — that
     * decision belongs to the page, not to the binder.
     */
    private val noteLead: Text = document.createTextNode("")

    /** The quoted type name; [TYPED_NODE_TYPE] is an API token, so it is not translated. */
    private val noteCode: HTMLElement = HtmlTagName.code { ink() }

    private val noteTail: Text = document.createTextNode("")

    /** The paragraph above, built once; the binder writes its two [Text] nodes on every switch. */
    private val typedNote: HTMLParagraphElement = HtmlTagName.p {
        i18nBinder.bind(noteLead) { data = it.typedNoteLead }
        i18nBinder.bind(noteTail) { data = it.typedNoteTail }
        noteCode.textContent = TYPED_NODE_TYPE
        +noteLead
        +noteCode
        +noteTail
    }

    private var entries = 0

    init {
        i18nBinder {
            setTitle(it.title)
            setSummary(it.summary)
        }
        val typed = SectionBlock.NAME {
            show()
            i18nBinder { setText(it.typedHeading, it.typedHint) }
        }
        typed.body.append(
            ExampleBox.NAME { add(HtmlTagName.p { i18nBinder { textContent = it.typedExample } }) },
            ExampleBox.NAME {
                add(
                    HtmlTagName.h3 { i18nBinder { textContent = it.typedNode } },
                    typedNote,
                    Row.NAME { add(HtmlTagName.code { ink(); textContent = "HtmlTagName.a { href = … }" }) },
                )
            },
        )

        val collection = SectionBlock.NAME {
            show()
            i18nBinder { setText(it.collectionHeading, it.collectionHint) }
        }

        val addButton = VaadinTagName.button {
            i18nBinder { textContent = it.addLabel }
        }.addTheme(ButtonVariants.primary)
        addButton.clickEvent.addHandler { appendEntry() }

        collection.body.append(
            ExampleBox.NAME {
                add(
                    addButton,
                    list,
                    HtmlTagName.p { i18nBinder { textContent = it.collectionNote } },
                )
            },
        )

        val subtree = SectionBlock.NAME {
            show()
            i18nBinder { setText(it.subtreeHeading, it.subtreeHint) }
        }

        val built = HtmlTagName.article {
            classList.add(SUBTREE)
            +HtmlTagName.h3 { textContent = "article > h3" }
            +HtmlTagName.p { i18nBinder { textContent = it.subtreeNote } }
            +HtmlTagName.ul {
                SUBTREE_LINES.forEach { line -> +HtmlTagName.li { +HtmlTagName.code { ink(); textContent = line } } }
            }
        }

        subtree.body.append(
            ExampleBox.NAME {
                add(
                    built,
                    Row.NAME { add(HtmlTagName.code { ink(); i18nBinder { textContent = it.subtreeCode } }) },
                )
            },
        )

        body.append(typed.root, collection.root, subtree.root)
    }

    private fun appendEntry() {
        entries += 1
        list.append(HtmlTagName.li { textContent = "entry $entries" })
    }

    companion object : ElementsPageDefaultReference() {

        private val elementsEnglish: ElementsTexts = ElementsTexts(
            title = "Element creation",
            summary = "Every HTML tag has a typed constant in kotlin-browser; dom-kit's createElement carries that " +
                "type through to the created node.",
            typedHeading = "The tag decides the type",
            typedHint = "Every node in this example was built from a typed tag — not one string tag name in sight.",
            typedExample = "HtmlTagName.h2 / HtmlTagName.p / HtmlTagName.a / HtmlTagName.code",
            typedNode = "Created with a typed tag",
            typedNoteLead = "No cast and no querySelector: the created node already is an ",
            typedNoteTail = " — the tag decided the type, not the call site.",
            collectionHeading = "Updating a collection in place",
            collectionHint = "Adding an entry appends one item; nothing is cleared and the page is not rebuilt.",
            addLabel = "Add entry",
            collectionNote = "The list keeps its own nodes: a new entry is one more li, the rest are untouched.",
            subtreeHeading = "One expression, one subtree",
            subtreeHint = "The operator creates the child and appends it to the element being built; its value is " +
                "the child, so the same call works when the builder needs the node later.",
            subtreeCode = "+HtmlTagName.li { textContent = line }",
            subtreeNote = "The tree below is one expression: article, heading, paragraph, list — and every list " +
                "item again built with the same operator.",
        )
        private val elementsChinese: ElementsTexts = ElementsTexts(
            title = "元素创建",
            summary = "kotlin-browser 给每个 HTML 标签都提供了类型化常量，dom-kit 的 createElement 把这个类型一直带到创建结果。",
            typedHeading = "标签决定类型",
            typedHint = "下面每个节点都是从类型化标签建出来的，一个字符串标签都没有。",
            typedExample = "HtmlTagName.h2 / HtmlTagName.p / HtmlTagName.a / HtmlTagName.code",
            typedNode = "用类型化标签建出来的节点",
            typedNoteLead = "不需要强转，也不需要 querySelector：建出来的就是 ",
            typedNoteTail = "，类型由标签决定，不由调用点决定。",
            collectionHeading = "就地更新集合",
            collectionHint = "新增条目只 append 一项，不清空，也不重建页面。",
            addLabel = "新增一条",
            collectionNote = "列表自己持有节点：新增一条只是多一个 li，其余节点不动。",
            subtreeHeading = "一个表达式，一棵子树",
            subtreeHint = "这个运算符建出子节点并挂进正在构建的元素，表达式的值就是子节点，所以构建者需要留住它时" +
                "也是同一个写法。",
            subtreeCode = "+HtmlTagName.li { textContent = line }",
            subtreeNote = "下面这棵树就是一个表达式：article、标题、段落、列表，列表的每一项同样用这个运算符建。",
        )
        private val elementsTexts: Translations<ElementsTexts> = texts(
            Langs.EN to elementsEnglish,
            Langs.ZH_HANS to elementsChinese,
        )
        private val SUBTREE: ClassName = ClassName("elements__subtree")
        /** The type name quoted inside the sentence; a token of the API, so it is not translated. */
        private const val TYPED_NODE_TYPE: String = "HTMLParagraphElement"
        /** The lines the built subtree shows, and the code the page quotes next to it. */
        private val SUBTREE_LINES: List<String> = listOf(
            "+HtmlTagName.h3 { textContent = \"…\" }",
            "+HtmlTagName.p { i18nBinder { textContent = it.subtreeNote } }",
            "+HtmlTagName.ul { lines.forEach { +HtmlTagName.li { +HtmlTagName.code { ink(); textContent = it } } } }",
        )
    }
}
