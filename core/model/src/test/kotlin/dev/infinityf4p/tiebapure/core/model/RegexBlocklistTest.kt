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
}
