package dev.infinityf4p.tiebapure.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class RegexBlocklistTest {
    @Test
    fun matchesRegexKeywordEntriesFormattedWithSlashes() {
        val snapshot = TiebaBlocklistSnapshot.from(
            listOf(
                BlocklistEntry(BlocklistEntryKind.Keyword, "/广告|代练|vx\\d+/"),
                BlocklistEntry(BlocklistEntryKind.Keyword, "普通词"),
            ),
        )
        assertTrue(snapshot.containsKeyword("专业代练上分"))
        assertTrue(snapshot.containsKeyword("加我VX12345"))
        assertTrue(snapshot.containsKeyword("包含普通词的内容"))
        assertFalse(snapshot.containsKeyword("正常讨论帖"))
    }

    @Test
    fun fallsBackSafelyWhenRegexPatternIsInvalid() {
        val snapshot = TiebaBlocklistSnapshot.from(
            listOf(
                BlocklistEntry(BlocklistEntryKind.Keyword, "/[unclosed/"),
            ),
        )
        assertTrue(snapshot.containsKeyword("包含 /[unclosed/ 原文"))
        assertFalse(snapshot.containsKeyword("正常内容"))
    }

    @Test
    fun preservesUppercaseRegexClassesSuchAsBackslashDAndS() {
        val snapshot = TiebaBlocklistSnapshot.from(
            listOf(
                BlocklistEntry(BlocklistEntryKind.Keyword, "/^\\D+$/"),
            ),
        )
        assertTrue(snapshot.containsKeyword("纯文字无数字"))
        assertFalse(snapshot.containsKeyword("123456"))
    }

    @Test
    fun regexKeywordIdentityPreservesCaseWhilePlainKeywordRemainsCaseInsensitive() {
        val digits = BlocklistEntry(BlocklistEntryKind.Keyword, "/\\d+/")
        val nonDigits = BlocklistEntry(BlocklistEntryKind.Keyword, "/\\D+/")
        assertNotEquals(digits.identity, nonDigits.identity)

        val lowerPlain = BlocklistEntry(BlocklistEntryKind.Keyword, "spam")
        val upperPlain = BlocklistEntry(BlocklistEntryKind.Keyword, " SPAM ")
        assertEquals(lowerPlain.identity, upperPlain.identity)

        // 保留既有小写正则的 identity 兼容格式，避免升级后无法删除已有规则
        val legacyLowerRegex = BlocklistEntry(BlocklistEntryKind.Keyword, "/广告|代练/")
        assertEquals("keyword:name:/广告|代练/", legacyLowerRegex.identity)
    }

    @Test
    fun blocklistLimitSupportsUpToOneThousandEntriesPerKind() {
        assertEquals(1000, BlocklistPolicy.maximumEntriesPerKind)
    }

    @Test
    fun warmUpPrecompilesRegexKeywordsWithoutChangingMatchSemantics() {
        val snapshot = TiebaBlocklistSnapshot.from(
            listOf(
                BlocklistEntry(BlocklistEntryKind.Keyword, "/代练|vx\\d+/"),
                BlocklistEntry(BlocklistEntryKind.Keyword, "/[invalid/"),
                BlocklistEntry(BlocklistEntryKind.Keyword, "推广"),
            ),
        ).warmUp()

        assertTrue(snapshot.containsKeyword("加VX9988"))
        assertTrue(snapshot.containsKeyword("含 /[invalid/ 文本"))
        assertTrue(snapshot.containsKeyword("这是一条推广内容"))
        assertFalse(snapshot.containsKeyword("干净正常的帖子"))
    }

    @Test
    fun guardsAgainstRegexStackOverflowWithoutBreakingOtherRules() {
        val snapshot = TiebaBlocklistSnapshot.from(
            listOf(
                // JVM Regex 引擎对分组交替重复会在超长文本上触发线性深度递归 StackOverflowError
                BlocklistEntry(BlocklistEntryKind.Keyword, "/(a|b)+c/"),
                BlocklistEntry(BlocklistEntryKind.Keyword, "/广告\\d+/"),
            ),
        ).warmUp()

        val longText = "a".repeat(20_000)
        assertFalse(snapshot.containsKeyword(longText))
        assertTrue(snapshot.containsKeyword("${longText}广告99"))
    }
}
