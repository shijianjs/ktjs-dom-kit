package io.github.shijianjs.ktjs.dom.css.dsl

import io.github.shijianjs.ktjs.dom.css.cssText
import web.cssom.ClassName
import web.cssom.FillRule
import web.cssom.Round
import web.cssom.constants.round
import web.cssom.evenodd
import web.cssom.pct
import web.cssom.px
import kotlin.test.Test
import kotlin.test.assertEquals
import web.cssom.round

/**
 * What the shape factories add on top of cssom's generated ones, and what the sheet then carries.
 */
class ShapesTest {

    private val cardClass = ClassName("card")

    @Test
    fun rectCarriesItsFourSides() {
        val text = cssText {
            cardClass { clipPath = rect(10.px, 20.px, 30.px, 40.px) }
        }

        assertEquals(".card{clip-path:rect(10px 20px 30px 40px);}", text)
    }

    @Test
    fun rectCanRoundItsCorners() {
        val text = cssText {
            cardClass { clipPath = rect(10.px, 20.px, 30.px, 40.px, round, 5.px) }
        }

        assertEquals(".card{clip-path:rect(10px 20px 30px 40px round 5px);}", text)
    }

    @Test
    fun xywhCarriesItsOriginAndSize() {
        val text = cssText {
            cardClass { clipPath = xywh(10.px, 20.px, 100.px, 50.px) }
        }

        assertEquals(".card{clip-path:xywh(10px 20px 100px 50px);}", text)
    }

    @Test
    fun polygonKeepsEachVertexPaired() {
        val text = cssText {
            cardClass { clipPath = polygon(0.px to 0.px, 100.pct to 0.px, 100.pct to 100.pct) }
        }

        assertEquals(".card{clip-path:polygon(0px 0px,100% 0px,100% 100%);}", text)
    }

    @Test
    fun polygonCanTakeAFillRule() {
        val text = cssText {
            cardClass { clipPath = polygon(FillRule.evenodd, 0.px to 0.px, 100.px to 0.px, 50.px to 100.px) }
        }

        assertEquals(".card{clip-path:polygon(evenodd,0px 0px,100px 0px,50px 100px);}", text)
    }
}
