package dev.infinityf4p.tiebapure.core.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RegexBlocklistTest {
    @Test
    fun `matches regex keyword entries formatted with slashes`() {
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
    fun `falls back safely when regex pattern is invalid`() {
        val snapshot = TiebaBlocklistSnapshot.from(
            listOf(
                BlocklistEntry(BlocklistEntryKind.Keyword, "/[unclosed/"),
            ),
        )
        assertTrue(snapshot.containsKeyword("包含 /[unclosed/ 原文"))
        assertFalse(snapshot.containsKeyword("正常内容"))
    }

    @Test
    fun `preserves uppercase regex classes such as backslash D and S`() {
        val snapshot = TiebaBlocklistSnapshot.from(
            listOf(
                BlocklistEntry(BlocklistEntryKind.Keyword, "/^\D+$/"),
            ),
        )
        assertTrue(snapshot.containsKeyword("纯文字无数字"))
        assertFalse(snapshot.containsKeyword("123456"))
    }
}
