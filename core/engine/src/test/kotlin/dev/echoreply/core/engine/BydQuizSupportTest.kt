package dev.echoreply.core.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BydQuizSupportTest {

    private val ventilationOptions = listOf(
        QuizOption("A", "先通风再作业"),
        QuizOption("B", "直接进入"),
        QuizOption("C", "先作业后通风"),
        QuizOption("D", "无所谓"),
    )

    private val extinguisherOptions = listOf(
        QuizOption("A", "正常"),
        QuizOption("B", "偏高"),
        QuizOption("C", "偏低"),
        QuizOption("D", "无压力"),
    )

    // ---------- pick：隐藏域优先 ----------

    @Test
    fun pick_prefersHiddenLetterOverEverything() {
        val options = listOf(
            QuizOption("A", "正常"),
            QuizOption("B", "偏高"),
            QuizOption("C", "偏低"),
            QuizOption("D", "无压力"),
        )
        // 题干命中「压力表 → 偏低」规则，但隐藏域明确给的是 A，隐藏域优先
        val picked = BydQuizSupport.pick(
            question = "灭火器压力表指针指在红色区域表示压力（）。",
            options = options,
            hiddenAnswer = "A",
        )
        assertEquals("A", picked)
    }

    @Test
    fun pick_hiddenLetterIgnoresCaseAndTrailingPunctuation() {
        assertEquals("C", BydQuizSupport.pick("题干", extinguisherOptions, hiddenAnswer = "c."))
        assertEquals("B", BydQuizSupport.pick("题干", ventilationOptions, hiddenAnswer = " B "))
    }

    @Test
    fun pick_hiddenAnswerCanBeFullOptionText() {
        val picked = BydQuizSupport.pick(
            question = "无关题干",
            options = ventilationOptions,
            hiddenAnswer = "先通风再作业",
        )
        assertEquals("A", picked)
    }

    @Test
    fun pick_blankHiddenFallsBackToRules() {
        val picked = BydQuizSupport.pick(
            question = "受限空间作业前应当怎么做？",
            options = ventilationOptions,
            hiddenAnswer = "   ",
        )
        assertEquals("A", picked)
    }

    // ---------- pick：关键词规则兜底 ----------

    @Test
    fun pick_ruleMatchesQuestionAndOptionKeyword() {
        val picked = BydQuizSupport.pick(
            question = "灭火器压力表指针指在红色区域表示压力（）。",
            options = extinguisherOptions,
        )
        assertEquals("C", picked)
    }

    @Test
    fun pick_ruleNeedsQuestionKeyword() {
        // 选项里虽然有「通风」，但题干没命中任何规则 → 不瞎猜
        assertNull(BydQuizSupport.pick("今天午饭吃什么？", ventilationOptions))
    }

    @Test
    fun pick_returnsNullWhenNothingMatches() {
        val options = listOf(QuizOption("A", "苹果"), QuizOption("B", "香蕉"))
        assertNull(BydQuizSupport.pick("今天天气怎么样", options))
        assertNull(BydQuizSupport.pick("", options))
    }

    @Test
    fun pick_emptyOptionsReturnsNull() {
        assertNull(BydQuizSupport.pick("受限空间作业前应当怎么做？", emptyList(), hiddenAnswer = "A"))
    }

    @Test
    fun pickByHidden_blankReturnsNull() {
        assertNull(BydQuizSupport.pickByHidden(null, extinguisherOptions))
        assertNull(BydQuizSupport.pickByHidden("", extinguisherOptions))
        assertNull(BydQuizSupport.pickByHidden("？？", extinguisherOptions))
    }

    // ---------- 控分 ----------

    @Test
    fun wrongCount_fullRateIsZero() {
        assertEquals(0, BydQuizSupport.wrongCount(10, 100))
        assertEquals(0, BydQuizSupport.wrongCount(10, 120))
    }

    @Test
    fun wrongCount_scalesWithTargetRate() {
        assertEquals(1, BydQuizSupport.wrongCount(10, 90))
        assertEquals(2, BydQuizSupport.wrongCount(10, 80))
        assertEquals(5, BydQuizSupport.wrongCount(10, 50))
        // 低于 50 按 50 处理
        assertEquals(5, BydQuizSupport.wrongCount(10, 10))
    }

    @Test
    fun wrongCount_roundsAndHandlesEdgeTotals() {
        assertEquals(0, BydQuizSupport.wrongCount(0, 80))
        assertEquals(0, BydQuizSupport.wrongCount(-3, 80))
        // 3 题 × 20% = 0.6 → 四舍五入 1
        assertEquals(1, BydQuizSupport.wrongCount(3, 80))
        // 1 题 × 50% = 0.5 → 四舍五入 1，且不超过总题数
        assertEquals(1, BydQuizSupport.wrongCount(1, 50))
        // 1 题 × 1% = 0.01 → 四舍五入 0
        assertEquals(0, BydQuizSupport.wrongCount(1, 99))
    }
}
