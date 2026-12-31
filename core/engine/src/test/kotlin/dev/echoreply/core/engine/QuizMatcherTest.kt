package dev.echoreply.core.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class QuizMatcherTest {

    // ---------- normalize ----------

    @Test
    fun normalize_convertsFullWidthToHalfWidth() {
        assertEquals("abc123", QuizMatcher.normalize("ＡＢＣ１２３"))
    }

    @Test
    fun normalize_stripsWhitespace() {
        assertEquals("你好世界", QuizMatcher.normalize(" 你 好\t世界\n"))
        assertEquals("全角空格", QuizMatcher.normalize("　全角空格　"))
    }

    @Test
    fun normalize_stripsPunctuation() {
        assertEquals(
            "你好世界helloworld",
            QuizMatcher.normalize("你好，世界！Hello, world?!"),
        )
        assertEquals(
            "静夜思的作者是谁",
            QuizMatcher.normalize("《静夜思》的作者是谁？"),
        )
    }

    @Test
    fun normalize_lowercasesLetters() {
        assertEquals("helloworld", QuizMatcher.normalize("HeLLo WoRLd"))
        assertEquals("abc", QuizMatcher.normalize("ＡbＣ"))
    }

    // ---------- match ----------

    @Test
    fun match_exactQuestion() {
        val target = QuizItem("中国的首都是哪里？", "北京", listOf("中国", "首都"))
        val decoy = QuizItem("中国的国土面积约多少", "约 960 万平方公里", listOf("中国"))
        val bank = listOf(decoy, target)

        val hit = QuizMatcher.match("中国的首都是哪里", bank)

        assertEquals(target, hit)
    }

    @Test
    fun match_questionContainedInInput() {
        val target = QuizItem("光在真空中的传播速度约为多少", "约 3×10^8 m/s")
        val decoy = QuizItem("声音在空气中的传播速度约为多少", "约 340 m/s")
        val bank = listOf(decoy, target)

        val hit = QuizMatcher.match("第 3 题：光在真空中的传播速度约为多少呢？", bank)

        assertEquals(target, hit)
    }

    @Test
    fun match_bankQuestionContainsInput() {
        val target = QuizItem("请简述光在真空中的传播速度约为多少及其影响因素", "约 3×10^8 m/s")
        val decoy = QuizItem("请简述声音在空气中的传播速度约为多少及其影响因素", "约 340 m/s")

        val hit = QuizMatcher.match("光在真空中的传播速度约为多少", listOf(decoy, target))

        assertEquals(target, hit)
    }

    @Test
    fun match_shortQuestionDoesNotMatchByContainment() {
        // 题目不足 4 个字符：不做包含匹配
        assertNull(QuizMatcher.match("xxabcxx", listOf(QuizItem("abc", "A"))))
        // 输入不足 4 个字符：不做包含匹配
        assertNull(QuizMatcher.match("abc", listOf(QuizItem("abcdefgh", "B"))))
    }

    @Test
    fun match_keywordsAddScoreAndBeatEarlierItem() {
        val keywordItem = QuizItem("无关题目甲", "叶绿体", listOf("光合作用", "叶绿体"))
        val other = QuizItem("无关题目乙", "线粒体", listOf("呼吸作用"))

        val hit = QuizMatcher.match("植物细胞中光合作用发生在哪个结构？叶绿体", listOf(other, keywordItem))

        assertEquals(keywordItem, hit)
    }

    @Test
    fun match_keywordScoreIsCappedAtForty() {
        val fourKeywords = QuizItem("占位题目一", "A", listOf("苹果", "香蕉", "橘子", "葡萄"))
        val fiveKeywords = QuizItem("占位题目二", "B", listOf("苹果", "香蕉", "橘子", "葡萄", "西瓜"))
        val question = "苹果香蕉橘子葡萄西瓜"

        // 四个关键词 = 40 分；五个关键词也封顶 40 分 → 同分取靠前
        assertEquals(fourKeywords, QuizMatcher.match(question, listOf(fourKeywords, fiveKeywords)))
        assertEquals(fiveKeywords, QuizMatcher.match(question, listOf(fiveKeywords, fourKeywords)))
    }

    @Test
    fun match_fewerKeywordsLoseToMoreKeywords() {
        val threeKeywords = QuizItem("占位题目一", "A", listOf("苹果", "香蕉", "橘子"))
        val fourKeywords = QuizItem("占位题目二", "B", listOf("苹果", "香蕉", "橘子", "葡萄"))

        val hit = QuizMatcher.match("苹果香蕉橘子葡萄西瓜", listOf(threeKeywords, fourKeywords))

        assertEquals(fourKeywords, hit)
    }

    @Test
    fun match_blankKeywordsAreIgnored() {
        val item = QuizItem("占位题目", "A", listOf("", "   ", "，。", "苹果"))

        // 只有「苹果」一个有效关键词 → 10 分；空关键词不加分也不报错
        assertEquals(item, QuizMatcher.match("苹果香蕉橘子", listOf(item)))
    }

    @Test
    fun match_longTextOnlyHitsKeywords() {
        val keywordItem = QuizItem("光合作用的场所是哪里", "叶绿体", listOf("光合作用", "叶绿体"))
        val longText = "阅读下面材料：绿色植物在光照条件下进行光合作用，把二氧化碳和水合成有机物并释放氧气，" +
            "这一过程主要发生在叶绿体中。请结合材料回答后面的问题。"

        // 长文本既不含题库题目、题库题目也不含长文本 → 只能靠关键词命中
        assertEquals(keywordItem, QuizMatcher.match(longText, listOf(keywordItem)))

        // 对照：另一道题被长文本完整包含（60 分），应压过只靠关键词的 20 分
        val contained = QuizItem("绿色植物在光照条件下进行光合作用", "把二氧化碳和水合成有机物并释放氧气")
        assertEquals(contained, QuizMatcher.match(longText, listOf(keywordItem, contained)))
    }

    @Test
    fun match_noMatchReturnsNull() {
        val bank = listOf(
            QuizItem("中国的首都是哪里", "北京", listOf("首都")),
            QuizItem("水的沸点是多少", "100 摄氏度", listOf("沸点")),
        )

        assertNull(QuizMatcher.match("今天天气怎么样", bank))
    }

    @Test
    fun match_blankQuestionReturnsNull() {
        val bank = listOf(QuizItem("中国的首都是哪里", "北京", listOf("首都")))

        assertNull(QuizMatcher.match("", bank))
        assertNull(QuizMatcher.match("   \t\n", bank))
        // 只有标点，归一化后为空
        assertNull(QuizMatcher.match("？？？……！", bank))
    }

    @Test
    fun match_emptyBankReturnsNull() {
        assertNull(QuizMatcher.match("中国的首都是哪里", emptyList()))
    }

    @Test
    fun match_tieKeepsEarlierItem() {
        val first = QuizItem("第一题", "答案甲", listOf("关键词"))
        val second = QuizItem("第二题", "答案乙", listOf("关键词"))

        val hit = QuizMatcher.match("这里只出现了关键词", listOf(first, second))

        assertEquals(first, hit)
    }

    @Test
    fun match_duplicateQuestionKeepsEarlierItem() {
        val first = QuizItem("同一道题", "答案甲")
        val second = QuizItem("同一道题", "答案乙")

        assertEquals(first, QuizMatcher.match("同一道题", listOf(first, second)))
        assertEquals(second, QuizMatcher.match("同一道题", listOf(second, first)))
    }

    @Test
    fun match_resultIsAlwaysFromBank() {
        val target = QuizItem("一年有多少个月", "12 个月")
        val bank = listOf(QuizItem("一年有多少天", "365 天"), target)

        val hit = QuizMatcher.match("请问一年有多少个月？", bank)

        assertTrue(hit === target)
        assertEquals("12 个月", hit.answer)
    }
}
